package com.ecommerce.server.api;

import com.ecommerce.server.entity.Category;

import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductApiTest extends ApiIntegrationTestSupport {

    @Test
    void createReturnsProductWithBrandAndCategoryDetails() throws Exception {
        Category category = createCategory("Electronics");
        long brandId = createBrand("Acme", "Japan", "4.5");

        mockMvc
                .perform(post("/api/products")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Wireless Mouse",
                                  "description": "Ergonomic mouse",
                                  "price": 24.99,
                                  "stock": 50,
                                  "categoryId": %d,
                                  "brandId": %d
                                }
                                """.formatted(category.getId(), brandId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Wireless Mouse"))
                .andExpect(jsonPath("$.description").value("Ergonomic mouse"))
                .andExpect(jsonPath("$.price").value(24.99))
                .andExpect(jsonPath("$.stock").value(50))
                .andExpect(jsonPath("$.categoryId").value(category.getId().intValue()))
                .andExpect(jsonPath("$.categoryName").value("Electronics"))
                .andExpect(jsonPath("$.brandId").value((int) brandId))
                .andExpect(jsonPath("$.brandName").value("Acme"))
                .andExpect(jsonPath("$.brandCountryOfMade").value("Japan"))
                .andExpect(jsonPath("$.brandRating").value(4.5))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    void createAllowsMissingBrandAndCategory() throws Exception {
        mockMvc
                .perform(post("/api/products")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Standalone Product",
                                  "price": 9.99
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stock").value(0))
                .andExpect(jsonPath("$.categoryId").value(nullValue()))
                .andExpect(jsonPath("$.categoryName").value(nullValue()))
                .andExpect(jsonPath("$.brandId").value(nullValue()))
                .andExpect(jsonPath("$.brandName").value(nullValue()));
    }

    @Test
    void listReturnsAllProducts() throws Exception {
        createProduct("Alpha", "First", "10.00", 1, null, null);
        createProduct("Beta", "Second", "20.00", 2, null, null);

        mockMvc
                .perform(get("/api/products")
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void duplicateNameIsRejected() throws Exception {
        createProduct("Wireless Mouse", "First", "10.00", 1, null, null);

        mockMvc
                .perform(post("/api/products")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "WIRELESS MOUSE",
                                  "price": 15.00
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidProductPayloadIsRejected() throws Exception {
        mockMvc
                .perform(post("/api/products")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "price": -1.00,
                                  "stock": -5
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc
                .perform(post("/api/products")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "No Price"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createRejectsUnknownBrandAndCategory() throws Exception {
        mockMvc
                .perform(post("/api/products")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Orphan Product",
                                  "price": 10.00,
                                  "brandId": 999999
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc
                .perform(post("/api/products")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Orphan Product",
                                  "price": 10.00,
                                  "categoryId": 999999
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void patchUpdatesOnlyProvidedFields() throws Exception {
        Category firstCategory = createCategory("Electronics");
        Category secondCategory = createCategory("Office");
        long brandId = createBrand("Acme", "Japan", "4.5");

        long productId = createProduct(
                "Wireless Mouse",
                "Ergonomic mouse",
                "24.99",
                50,
                firstCategory.getId(),
                brandId
        );

        mockMvc
                .perform(patch("/api/products/{id}", productId)
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "price": 19.99,
                                  "stock": 25
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) productId))
                .andExpect(jsonPath("$.name").value("Wireless Mouse"))
                .andExpect(jsonPath("$.description").value("Ergonomic mouse"))
                .andExpect(jsonPath("$.price").value(19.99))
                .andExpect(jsonPath("$.stock").value(25))
                .andExpect(jsonPath("$.categoryName").value("Electronics"))
                .andExpect(jsonPath("$.brandName").value("Acme"));

        mockMvc
                .perform(patch("/api/products/{id}", productId)
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Wireless Mouse Pro",
                                  "description": "Updated",
                                  "categoryId": %d
                                }
                                """.formatted(secondCategory.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Wireless Mouse Pro"))
                .andExpect(jsonPath("$.description").value("Updated"))
                .andExpect(jsonPath("$.categoryName").value("Office"))
                .andExpect(jsonPath("$.brandName").value("Acme"));
    }

    @Test
    void patchRejectsBlankNameAndDuplicateName() throws Exception {
        long firstId = createProduct("First", null, "10.00", 1, null, null);
        createProduct("Second", null, "20.00", 1, null, null);

        mockMvc
                .perform(patch("/api/products/{id}", firstId)
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc
                .perform(patch("/api/products/{id}", firstId)
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "SECOND"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void patchAndDeleteRejectMissingProduct() throws Exception {
        mockMvc
                .perform(patch("/api/products/{id}", 999_999)
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "price": 10.00
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc
                .perform(delete("/api/products/{id}", 999_999)
                        .header("Authorization", authorization()))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteRemovesProduct() throws Exception {
        long productId = createProduct("Ephemeral", null, "10.00", 1, null, null);

        mockMvc
                .perform(delete("/api/products/{id}", productId)
                        .header("Authorization", authorization()))
                .andExpect(status().isNoContent());

        mockMvc
                .perform(get("/api/products")
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void createRequiresAuthentication() throws Exception {
        mockMvc
                .perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Unauthorized",
                                  "price": 10.00
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }
}
