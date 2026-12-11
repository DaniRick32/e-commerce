package com.ecommerce.server.api;

import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BrandApiTest extends ApiIntegrationTestSupport {

    @Test
    void createReturnsCreatedBrand() throws Exception {
        mockMvc
                .perform(post("/api/brands")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Acme",
                                  "countryOfMade": "Japan",
                                  "rating": 4.5,
                                  "description": "Consumer electronics"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Acme"))
                .andExpect(jsonPath("$.countryOfMade").value("Japan"))
                .andExpect(jsonPath("$.rating").value(4.5))
                .andExpect(jsonPath("$.description").value("Consumer electronics"));
    }

    @Test
    void listAndGetReturnBrands() throws Exception {
        long brandId = createBrand("Acme", "Japan", "4.5");

        mockMvc
                .perform(get("/api/brands")
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value((int) brandId))
                .andExpect(jsonPath("$[0].name").value("Acme"));

        mockMvc
                .perform(get("/api/brands/{id}", brandId)
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) brandId))
                .andExpect(jsonPath("$.name").value("Acme"))
                .andExpect(jsonPath("$.countryOfMade").value("Japan"))
                .andExpect(jsonPath("$.rating").value(4.5));
    }

    @Test
    void patchUpdatesOnlyProvidedFields() throws Exception {
        long brandId = createBrand("Acme", "Japan", "4.5");

        mockMvc
                .perform(patch("/api/brands/{id}", brandId)
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rating": 4.8,
                                  "description": "Updated description"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) brandId))
                .andExpect(jsonPath("$.name").value("Acme"))
                .andExpect(jsonPath("$.countryOfMade").value("Japan"))
                .andExpect(jsonPath("$.rating").value(4.8))
                .andExpect(jsonPath("$.description").value("Updated description"));
    }

    @Test
    void deleteRemovesBrand() throws Exception {
        long brandId = createBrand("Acme", "Japan", "4.5");

        mockMvc
                .perform(delete("/api/brands/{id}", brandId)
                        .header("Authorization", authorization()))
                .andExpect(status().isNoContent());

        mockMvc
                .perform(get("/api/brands/{id}", brandId)
                        .header("Authorization", authorization()))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteRejectsBrandAssignedToProducts() throws Exception {
        long brandId = createBrand("Acme", "Japan", "4.5");
        createProduct("Alpha Phone", "A phone", "100.00", 10, null, brandId);

        mockMvc
                .perform(delete("/api/brands/{id}", brandId)
                        .header("Authorization", authorization()))
                .andExpect(status().isConflict());
    }

    @Test
    void duplicateNameIsRejected() throws Exception {
        createBrand("Acme", "Japan", "4.5");

        mockMvc
                .perform(post("/api/brands")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "ACME"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidRatingIsRejected() throws Exception {
        mockMvc
                .perform(post("/api/brands")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Acme",
                                  "rating": 5.5
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void brandProductsReturnsOnlyThatBrandsProducts() throws Exception {
        long acmeId = createBrand("Acme", "Japan", "4.5");
        long globexId = createBrand("Globex", "USA", "4.0");

        createProduct("Zulu Phone", "High end", "900.00", 5, null, acmeId);
        createProduct("Alpha Phone", "Entry level", "100.00", 20, null, acmeId);
        createProduct("Globex Tablet", "A tablet", "500.00", 8, null, globexId);

        mockMvc
                .perform(get("/api/brands/{id}/products", acmeId)
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Alpha Phone"))
                .andExpect(jsonPath("$[0].brandName").value("Acme"))
                .andExpect(jsonPath("$[1].name").value("Zulu Phone"));
    }

    @Test
    void missingBrandReturnsNotFound() throws Exception {
        mockMvc
                .perform(get("/api/brands/{id}", 999_999)
                        .header("Authorization", authorization()))
                .andExpect(status().isNotFound());

        mockMvc
                .perform(get("/api/brands/{id}/products", 999_999)
                        .header("Authorization", authorization()))
                .andExpect(status().isNotFound());
    }
}
