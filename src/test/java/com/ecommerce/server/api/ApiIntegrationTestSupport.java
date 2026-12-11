package com.ecommerce.server.api;

import com.ecommerce.server.TestcontainersConfiguration;
import com.ecommerce.server.entity.Category;
import com.ecommerce.server.repository.BrandRepository;
import com.ecommerce.server.repository.CategoryRepository;
import com.ecommerce.server.repository.ProductRepository;
import com.ecommerce.server.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.BeforeEach;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared setup for endpoint tests. Every test starts with an empty database
 * (except for the authenticated owner user) and a valid bearer token.
 */
@SpringBootTest(properties = {
        "app.cache.product-search.enabled=false",
        "server.error.include-message=always",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
abstract class ApiIntegrationTestSupport {

    private static final String OWNER_EMAIL = "owner@example.com";
    private static final String OWNER_PASSWORD = "secret123";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected ProductRepository productRepository;

    @Autowired
    protected BrandRepository brandRepository;

    @Autowired
    protected CategoryRepository categoryRepository;

    protected String token;

    @BeforeEach
    void resetDatabaseAndAuthenticate() throws Exception {
        productRepository.deleteAll();
        brandRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();

        token = registerUser(OWNER_EMAIL);
    }

    protected String authorization() {
        return "Bearer " + token;
    }

    protected String registerUser(String email) throws Exception {
        return registerUser(email, OWNER_PASSWORD);
    }

    protected String registerUser(String email, String password) throws Exception {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("email", email);
        request.put("password", password);

        MvcResult result = mockMvc
                .perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isCreated())
                .andReturn();

        return JsonPath.read(body(result), "$.token");
    }

    protected Category createCategory(String name) {
        return categoryRepository.save(new Category(name));
    }

    protected long createBrand(
            String name,
            String countryOfMade,
            String rating
    ) throws Exception {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("name", name);
        request.put("countryOfMade", countryOfMade);
        request.put("rating", rating == null ? null : new BigDecimal(rating));
        request.put("description", "Created by " + name);

        MvcResult result = mockMvc
                .perform(post("/api/brands")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isCreated())
                .andReturn();

        return id(result);
    }

    protected long createProduct(
            String name,
            String description,
            String price,
            Integer stock,
            Long categoryId,
            Long brandId
    ) throws Exception {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("name", name);
        request.put("description", description);
        request.put("price", new BigDecimal(price));
        request.put("stock", stock);
        request.put("categoryId", categoryId);
        request.put("brandId", brandId);

        MvcResult result = mockMvc
                .perform(post("/api/products")
                        .header("Authorization", authorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isCreated())
                .andReturn();

        return id(result);
    }

    protected String json(Object value) {
        return JSON.writeValueAsString(value);
    }

    protected String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    protected long id(MvcResult result) throws Exception {
        Number id = JsonPath.read(body(result), "$.id");
        return id.longValue();
    }
}
