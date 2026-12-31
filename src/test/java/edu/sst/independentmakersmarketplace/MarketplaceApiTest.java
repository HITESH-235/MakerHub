package edu.sst.independentmakersmarketplace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:makerhubtest;DB_CLOSE_DELAY=-1")
class MarketplaceApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired SellerProfileRepository profiles;
    @Autowired ProductRepository products;

    @BeforeEach
    void clearDatabase() {
        products.deleteAll();
        profiles.deleteAll();
    }

    @Test
    void clayStudioWalkthroughCoversAllThirteenRoutes() throws Exception {
        long sellerId = createSeller("clay@example.test");
        long productId = createProduct(sellerId);

        mvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(sellerId));
        mvc.perform(get("/api/profiles/{id}", sellerId)).andExpect(status().isOk()).andExpect(jsonPath("$.shopName").value("Clay Studio"));
        mvc.perform(get("/api/profiles/search").param("tag", "CeRaMiCs")).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(sellerId));
        mvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(productId));
        mvc.perform(get("/api/listings/{id}", productId)).andExpect(status().isOk()).andExpect(jsonPath("$.ownerId").value(sellerId));
        mvc.perform(get("/api/listings/search").param("tag", "DRINKWARE")).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(productId));
        mvc.perform(get("/api/listings/by-owner/{id}", sellerId)).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(productId));

        mvc.perform(put("/api/profiles/{id}", sellerId).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"shopName":"New Clay Studio","email":"clay@example.test","description":"Makes ceramic kitchenware","tags":["ceramics"]}
                        """)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(sellerId));
        mvc.perform(patch("/api/profiles/{id}", sellerId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"shopName\":\"Clay Studio\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"));
        mvc.perform(put("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Glazed tea mug\",\"description\":\"Handmade blue stoneware mug\",\"tags\":[\"drinkware\"],\"ownerId\":" + sellerId + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(productId));
        mvc.perform(patch("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Tea mug\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"));
    }

    @Test
    void exactDistinctTagSearchAndEmptyResults() throws Exception {
        createSeller("clay@example.test", "[\"ceramics\",\"CERAMICS\"]");
        mvc.perform(get("/api/profiles/search").param("tag", "ceramics"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1));
        mvc.perform(get("/api/profiles/search").param("tag", "ceram"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(0));
        mvc.perform(get("/api/listings/search").param("tag", "missing"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void missingRecordsAndOwnersReturnNotFound() throws Exception {
        mvc.perform(get("/api/profiles/9999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/9999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/by-owner/9999")).andExpect(status().isNotFound());
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Tea mug\",\"description\":\"Handmade tea mug\",\"tags\":[],\"ownerId\":9999}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailIsCaseInsensitiveAndOwnEmailCanBeRetained() throws Exception {
        long firstId = createSeller("clay@example.test");
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                .content(sellerJson("CLAY@example.test", "[]"))).andExpect(status().isConflict());
        long secondId = createSeller("other@example.test");
        mvc.perform(put("/api/profiles/{id}", firstId).contentType(MediaType.APPLICATION_JSON)
                .content(sellerJson("CLAY@example.test", "[]"))).andExpect(status().isOk());
        mvc.perform(patch("/api/profiles/{id}", secondId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"CLAY@example.test\"}"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/profiles/{id}", secondId)).andExpect(jsonPath("$.email").value("other@example.test"));
    }

    @Test
    void invalidRequestsDoNotChangeStoredRecords() throws Exception {
        long sellerId = createSeller("clay@example.test");
        long productId = createProduct(sellerId);
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                .content(sellerJson("bad-email", "[]"))).andExpect(status().isBadRequest());
        mvc.perform(put("/api/profiles/{id}", sellerId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"shopName\":\"Updated\",\"email\":\"bad\",\"description\":\"Valid description\",\"tags\":[]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/profiles/{id}", sellerId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"shopName\":null}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Updated\",\"description\":\"Valid description\",\"tags\":[],\"ownerId\":9999}"))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":null}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/{id}", sellerId)).andExpect(jsonPath("$.shopName").value("Clay Studio"));
        mvc.perform(get("/api/listings/{id}", productId)).andExpect(jsonPath("$.name").value("Glazed tea mug"));
    }

    @Test
    void patchCanClearTagsAndEmptyPatchIsNoOp() throws Exception {
        long sellerId = createSeller("clay@example.test");
        long productId = createProduct(sellerId);
        mvc.perform(patch("/api/profiles/{id}", sellerId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"tags\":[]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tags.length()").value(0));
        mvc.perform(patch("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"tags\":[]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tags.length()").value(0));
        mvc.perform(patch("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Glazed tea mug"));
    }

    @Test
    void ownerLookupFiltersProductsAndEmptyOwnerReturnsArray() throws Exception {
        long firstId = createSeller("clay@example.test");
        long secondId = createSeller("other@example.test");
        createProduct(firstId);
        mvc.perform(get("/api/listings/by-owner/{id}", firstId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1));
        mvc.perform(get("/api/listings/by-owner/{id}", secondId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void productSearchIsExactAndDistinct() throws Exception {
        long ownerId = createSeller("clay@example.test");
        long productId = createProduct(ownerId);
        mvc.perform(patch("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"tags\":[\"drinkware\",\"DRINKWARE\"]}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/listings/search").param("tag", "drinkware"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1));
        mvc.perform(get("/api/listings/search").param("tag", "drink"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void invalidParametersAndMalformedBodiesReturnBadRequest() throws Exception {
        mvc.perform(get("/api/profiles/0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/by-owner/-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/search").param("tag", " ")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"x\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                .content("{broken json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ownerCanBeChangedWithPatch() throws Exception {
        long firstId = createSeller("clay@example.test");
        long secondId = createSeller("other@example.test");
        long productId = createProduct(firstId);
        mvc.perform(patch("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"ownerId\":" + secondId + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ownerId").value(secondId));
        mvc.perform(get("/api/listings/by-owner/{id}", firstId)).andExpect(jsonPath("$.content.length()").value(0));
        mvc.perform(get("/api/listings/by-owner/{id}", secondId)).andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void databaseEnforcesEmailUniquenessAndPersistsTags() throws Exception {
        long sellerId = createSeller("clay@example.test");
        mvc.perform(get("/api/profiles/{id}", sellerId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tags[0]").value("ceramics"));
        SellerProfile duplicate = new SellerProfile();
        duplicate.setShopName("Another shop");
        duplicate.setEmail("CLAY@example.test");
        duplicate.setDescription("Another ceramic shop");
        duplicate.setTags(List.of());
        assertThatThrownBy(() -> profiles.saveAndFlush(duplicate)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private long createSeller(String email) throws Exception {
        return createSeller(email, "[\"ceramics\"]");
    }

    private long createSeller(String email, String tags) throws Exception {
        MvcResult result = mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                .content(sellerJson(email, tags))).andExpect(status().isCreated()).andReturn();
        return id(result);
    }

    private long createProduct(long ownerId) throws Exception {
        MvcResult result = mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Glazed tea mug\",\"description\":\"Handmade blue stoneware mug\",\"tags\":[\"drinkware\"],\"ownerId\":" + ownerId + "}"))
                .andExpect(status().isCreated()).andReturn();
        return id(result);
    }

    private String sellerJson(String email, String tags) {
        return "{\"shopName\":\"Clay Studio\",\"email\":\"" + email + "\",\"description\":\"Makes ceramic kitchenware\",\"tags\":" + tags + "}";
    }

    private long id(MvcResult result) throws Exception {
        JsonNode body = json.readTree(result.getResponse().getContentAsString());
        return body.get("id").asLong();
    }
}
