package edu.sst.independentmakersmarketplace;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:makerhubtest;DB_CLOSE_DELAY=-1")
class Lab03ValidationTest {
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
    void sellerCreateValidatesMissingNullBlankAndTrimmedLengths() throws Exception {
        String[] invalid = {
                "{}",
                seller("null", "\"clay@example.test\"", "\"Makes ceramic kitchenware\"", "[]"),
                seller("\"  \"", "\"clay@example.test\"", "\"Makes ceramic kitchenware\"", "[]"),
                seller("\" a \"", "\"clay@example.test\"", "\"Makes ceramic kitchenware\"", "[]"),
                seller("\"" + "x".repeat(101) + "\"", "\"clay@example.test\"", "\"Makes ceramic kitchenware\"", "[]"),
                seller("\"Clay Studio\"", "\"invalid\"", "\"Makes ceramic kitchenware\"", "[]"),
                seller("\"Clay Studio\"", "\"" + "a".repeat(250) + "@b.test\"", "\"Makes ceramic kitchenware\"", "[]"),
                seller("\"Clay Studio\"", "\"clay@example.test\"", "\" four \"", "[]"),
                seller("\"Clay Studio\"", "\"clay@example.test\"", "\"" + "x".repeat(1001) + "\"", "[]"),
                seller("\"Clay Studio\"", "\"clay@example.test\"", "\"Makes ceramic kitchenware\"", "null")
        };
        for (String body : invalid) {
            mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.errors").isMap());
        }
        mvc.perform(get("/api/profiles")).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void nestedTagsAndProductOwnerAreValidated() throws Exception {
        long ownerId = createSeller();
        String[] badTags = {"null", "[null]", "[\"   \"]", "[\"" + "x".repeat(41) + "\"]",
                "[\"x\",\"x\",\"x\",\"x\",\"x\",\"x\",\"x\",\"x\",\"x\",\"x\",\"x\"]"};
        for (String tags : badTags) {
            mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                    .content(product("\"Tea mug\"", "\"Handmade tea mug\"", tags, Long.toString(ownerId))))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isNotEmpty());
        }
        for (String owner : new String[] {"null", "0", "-1"}) {
            mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                    .content(product("\"Tea mug\"", "\"Handmade tea mug\"", "[]", owner)))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.ownerId").exists());
        }
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                .content(product("\"Tea mug\"", "\"Handmade tea mug\"", "[]", "999999")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.errors").isMap());
    }

    @Test
    void validBoundaryValuesAreTrimmedBeforeValidation() throws Exception {
        String tenTags = "[" + ("\"" + "x".repeat(40) + "\",").repeat(9) + "\"" + "x".repeat(40) + "\"]";
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                .content(seller("\" " + "x".repeat(100) + " \"", "\" clay@example.test \"",
                        "\" " + "x".repeat(1000) + " \"", tenTags)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shopName").value("x".repeat(100)))
                .andExpect(jsonPath("$.description").value("x".repeat(1000)))
                .andExpect(jsonPath("$.tags.length()").value(10));
    }

    @Test
    void putRequiresFullValidReplacement() throws Exception {
        long ownerId = createSeller();
        mvc.perform(put("/api/profiles/{id}", ownerId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"shopName\":\"Updated\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists());
        mvc.perform(get("/api/profiles/{id}", ownerId)).andExpect(jsonPath("$.shopName").value("Clay Studio"));
        long productId = createProduct(ownerId);
        mvc.perform(put("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"New mug\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.ownerId").exists());
        mvc.perform(get("/api/listings/{id}", productId)).andExpect(jsonPath("$.name").value("Tea mug"));
    }

    @Test
    void patchDistinguishesOmittedNullEmptyAndInvalidFields() throws Exception {
        long ownerId = createSeller();
        long productId = createProduct(ownerId);
        mvc.perform(patch("/api/profiles/{id}", ownerId).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("clay@example.test"));
        mvc.perform(patch("/api/profiles/{id}", ownerId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"shopName\":\"Changed\",\"description\":null}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.description").exists());
        mvc.perform(get("/api/profiles/{id}", ownerId)).andExpect(jsonPath("$.shopName").value("Clay Studio"));
        mvc.perform(patch("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Changed\",\"ownerId\":999999}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/{id}", productId)).andExpect(jsonPath("$.name").value("Tea mug"))
                .andExpect(jsonPath("$.ownerId").value(ownerId));
        mvc.perform(patch("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"tags\":[]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tags.length()").value(0));
        mvc.perform(get("/api/listings/{id}", productId)).andExpect(jsonPath("$.tags.length()").value(0));
    }

    @Test
    void malformedTypesAndParametersReturnStructuredErrors() throws Exception {
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                .content(seller("123", "\"clay@example.test\"", "\"Valid description\"", "[]")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("{bad json"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.path").value("/api/profiles"));
        mvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.tag").exists());
        mvc.perform(get("/api/profiles/x"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.id").exists());
        mvc.perform(get("/api/profiles").param("page", "x"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.page").exists());
        mvc.perform(get("/api/listings").param("size", "0"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.size").exists());
    }

    @Test
    void frameworkStatusesAndMissingResourcesArePreserved() throws Exception {
        mvc.perform(put("/api/profiles")).andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
        mvc.perform(post("/api/profiles").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.status").value(415));
        mvc.perform(get("/api/profiles/99999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors").isMap());
        mvc.perform(get("/api/listings/99999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors").isMap());
    }

    @Test
    void productNamesDescriptionsAndTagsHonorTrimmedBounds() throws Exception {
        long ownerId = createSeller();
        String[] invalid = {
                product("\" x \"", "\"Handmade tea mug\"", "[]", Long.toString(ownerId)),
                product("\"" + "x".repeat(101) + "\"", "\"Handmade tea mug\"", "[]", Long.toString(ownerId)),
                product("\"Tea mug\"", "\" four \"", "[]", Long.toString(ownerId)),
                product("\"Tea mug\"", "\"" + "x".repeat(1001) + "\"", "[]", Long.toString(ownerId)),
                product("\"Tea mug\"", "\"Handmade tea mug\"", "[\"" + "x".repeat(41) + "\"]", Long.toString(ownerId))
        };
        for (String body : invalid) {
            mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isNotEmpty());
        }
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                .content(product("\" Tea mug \"", "\"" + "x".repeat(1000) + "\"",
                        "[\" " + "x".repeat(40) + " \" ]", Long.toString(ownerId))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Tea mug"))
                .andExpect(jsonPath("$.tags[0]").value("x".repeat(40)));
    }

    @Test
    void invalidPatchValuesLeaveExistingFieldsUntouched() throws Exception {
        long ownerId = createSeller();
        long productId = createProduct(ownerId);
        mvc.perform(patch("/api/profiles/{id}", ownerId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"shopName\":\"New Shop\",\"tags\":[null]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors['tags[0]']").exists());
        mvc.perform(patch("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"New name\",\"tags\":null}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.tags").exists());
        mvc.perform(patch("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Changed description\",\"ownerId\":0}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.ownerId").exists());
        mvc.perform(get("/api/profiles/{id}", ownerId)).andExpect(jsonPath("$.shopName").value("Clay Studio"));
        mvc.perform(get("/api/listings/{id}", productId)).andExpect(jsonPath("$.name").value("Tea mug"))
                .andExpect(jsonPath("$.description").value("Handmade tea mug"));
    }

    private long createSeller() throws Exception {
        MvcResult result = mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                .content(seller("\"Clay Studio\"", "\"clay@example.test\"",
                        "\"Makes ceramic kitchenware\"", "[\"ceramics\"]")))
                .andExpect(status().isCreated()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createProduct(long ownerId) throws Exception {
        MvcResult result = mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                .content(product("\"Tea mug\"", "\"Handmade tea mug\"", "[\"drinkware\"]", Long.toString(ownerId))))
                .andExpect(status().isCreated()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private String seller(String name, String email, String description, String tags) {
        return "{\"shopName\":" + name + ",\"email\":" + email + ",\"description\":" + description + ",\"tags\":" + tags + "}";
    }

    private String product(String name, String description, String tags, String ownerId) {
        return "{\"name\":" + name + ",\"description\":" + description + ",\"tags\":" + tags + ",\"ownerId\":" + ownerId + "}";
    }
}
