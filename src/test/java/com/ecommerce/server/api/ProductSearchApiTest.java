package com.ecommerce.server.api;

import com.ecommerce.server.entity.Category;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductSearchApiTest extends ApiIntegrationTestSupport {

    private long phonesCategoryId;
    private long laptopsCategoryId;
    private long acmeBrandId;
    private long globexBrandId;

    @BeforeEach
    void seedCatalogue() throws Exception {
        Category phones = createCategory("Phones");
        Category laptops = createCategory("Laptops");
        phonesCategoryId = phones.getId();
        laptopsCategoryId = laptops.getId();

        acmeBrandId = createBrand("Acme", "Japan", "4.5");
        globexBrandId = createBrand("Globex", "USA", "4.0");

        createProduct("Alpha Phone", "Small acme phone", "100.00", 10,
                phonesCategoryId, acmeBrandId);
        createProduct("Beta Laptop", "Powerful laptop", "1200.00", 5,
                laptopsCategoryId, globexBrandId);
        createProduct("Gamma Phone", "Budget phone", "300.00", 20,
                phonesCategoryId, globexBrandId);
        createProduct("Acme Case", "Protective case", "20.00", 100,
                phonesCategoryId, acmeBrandId);
    }

    @Test
    void searchWithoutFiltersReturnsAllProductsOrderedByName() throws Exception {
        mockMvc
                .perform(get("/api/products/search")
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].name").value("Acme Case"))
                .andExpect(jsonPath("$[1].name").value("Alpha Phone"))
                .andExpect(jsonPath("$[2].name").value("Beta Laptop"))
                .andExpect(jsonPath("$[3].name").value("Gamma Phone"));
    }

    @Test
    void searchByQueryMatchesNameAndDescriptionCaseInsensitively() throws Exception {
        mockMvc
                .perform(get("/api/products/search")
                        .param("q", "PHONE")
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Alpha Phone"))
                .andExpect(jsonPath("$[1].name").value("Gamma Phone"));

        mockMvc
                .perform(get("/api/products/search")
                        .param("q", "budget")
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Gamma Phone"));
    }

    @Test
    void searchByCategory() throws Exception {
        mockMvc
                .perform(get("/api/products/search")
                        .param("categoryId", String.valueOf(phonesCategoryId))
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].name").value("Acme Case"))
                .andExpect(jsonPath("$[1].name").value("Alpha Phone"))
                .andExpect(jsonPath("$[2].name").value("Gamma Phone"));

        mockMvc
                .perform(get("/api/products/search")
                        .param("categoryId", String.valueOf(laptopsCategoryId))
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Beta Laptop"));
    }

    @Test
    void searchByBrand() throws Exception {
        mockMvc
                .perform(get("/api/products/search")
                        .param("brandId", String.valueOf(acmeBrandId))
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Acme Case"))
                .andExpect(jsonPath("$[1].name").value("Alpha Phone"))
                .andExpect(jsonPath("$[0].brandName").value("Acme"));

        mockMvc
                .perform(get("/api/products/search")
                        .param("brandId", String.valueOf(globexBrandId))
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Beta Laptop"))
                .andExpect(jsonPath("$[1].name").value("Gamma Phone"));
    }

    @Test
    void searchByPriceRange() throws Exception {
        mockMvc
                .perform(get("/api/products/search")
                        .param("minPrice", "100.00")
                        .param("maxPrice", "500.00")
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Alpha Phone"))
                .andExpect(jsonPath("$[1].name").value("Gamma Phone"));
    }

    @Test
    void searchCombinesTextCategoryBrandAndPriceFilters() throws Exception {
        mockMvc
                .perform(get("/api/products/search")
                        .param("q", "phone")
                        .param("categoryId", String.valueOf(phonesCategoryId))
                        .param("brandId", String.valueOf(globexBrandId))
                        .param("minPrice", "250.00")
                        .param("maxPrice", "350.00")
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Gamma Phone"))
                .andExpect(jsonPath("$[0].categoryName").value("Phones"))
                .andExpect(jsonPath("$[0].brandName").value("Globex"));
    }

    @Test
    void searchReturnsEmptyArrayWhenNothingMatches() throws Exception {
        mockMvc
                .perform(get("/api/products/search")
                        .param("q", "tablet")
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void searchRejectsInvalidPriceFilters() throws Exception {
        mockMvc
                .perform(get("/api/products/search")
                        .param("minPrice", "500.00")
                        .param("maxPrice", "100.00")
                        .header("Authorization", authorization()))
                .andExpect(status().isBadRequest());

        mockMvc
                .perform(get("/api/products/search")
                        .param("minPrice", "-1.00")
                        .header("Authorization", authorization()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchRequiresAuthentication() throws Exception {
        mockMvc
                .perform(get("/api/products/search"))
                .andExpect(status().isUnauthorized());
    }
}
