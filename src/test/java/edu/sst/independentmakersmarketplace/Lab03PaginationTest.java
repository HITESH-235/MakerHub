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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:makerhubtest;DB_CLOSE_DELAY=-1")
class Lab03PaginationTest {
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
    void profilePagesHaveStableOrderAndAccurateMetadata() throws Exception {
        long firstId = createSeller("one@example.test", "[\"ceramics\",\"CERAMICS\"]");
        long secondId = createSeller("two@example.test", "[\"ceramics\"]");
        createSeller("three@example.test", "[\"ceramics\"]");

        mvc.perform(get("/api/profiles"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10)).andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(1)).andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
        mvc.perform(get("/api/profiles").param("page", "1").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(secondId))
                .andExpect(jsonPath("$.page").value(1)).andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(3)).andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false)).andExpect(jsonPath("$.last").value(false));
        mvc.perform(get("/api/profiles").param("page", "8").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(3)).andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false)).andExpect(jsonPath("$.last").value(true));
        mvc.perform(get("/api/profiles/search").param("tag", "CeRaMiCs").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(firstId))
                .andExpect(jsonPath("$.totalElements").value(3)).andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void productPagesSearchAndOwnerFilterBeforePagination() throws Exception {
        long firstOwner = createSeller("one@example.test", "[]");
        long otherOwner = createSeller("two@example.test", "[]");
        long firstProduct = createProduct(firstOwner, "First mug", "[\"drinkware\",\"DRINKWARE\"]");
        long secondProduct = createProduct(otherOwner, "Other mug", "[\"drinkware\"]");
        long thirdProduct = createProduct(firstOwner, "Third mug", "[\"drinkware\"]");

        mvc.perform(get("/api/listings").param("page", "1").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(secondProduct))
                .andExpect(jsonPath("$.totalElements").value(3)).andExpect(jsonPath("$.totalPages").value(3));
        mvc.perform(get("/api/listings/search").param("tag", "DRINKWARE").param("page", "0").param("size", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(firstProduct))
                .andExpect(jsonPath("$.content[1].id").value(secondProduct))
                .andExpect(jsonPath("$.totalElements").value(3)).andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true)).andExpect(jsonPath("$.last").value(false));
        mvc.perform(get("/api/listings/by-owner/{id}", firstOwner).param("page", "1").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(thirdProduct))
                .andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false)).andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void emptyResultsAreFirstAndLastEvenForLaterPage() throws Exception {
        long ownerId = createSeller("one@example.test", "[]");
        String[] routes = {"/api/profiles/search?tag=missing&page=3", "/api/listings?page=3",
                "/api/listings/search?tag=missing&page=3", "/api/listings/by-owner/" + ownerId + "?page=3"};
        for (String route : routes) {
            mvc.perform(get(route)).andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(0))
                    .andExpect(jsonPath("$.page").value(3)).andExpect(jsonPath("$.totalElements").value(0))
                    .andExpect(jsonPath("$.totalPages").value(0)).andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(true));
        }
        mvc.perform(get("/api/listings/by-owner/999999"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void allCollectionRoutesRejectInvalidPageAndSize() throws Exception {
        long ownerId = createSeller("one@example.test", "[]");
        String[] routes = {"/api/profiles", "/api/profiles/search?tag=ceramics", "/api/listings",
                "/api/listings/search?tag=drinkware", "/api/listings/by-owner/" + ownerId};
        for (String route : routes) {
            for (String query : new String[] {"page=-1", "size=0", "size=-1", "size=101", "page=abc", "size=abc"}) {
                mvc.perform(get(route + (route.contains("?") ? "&" : "?") + query))
                        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
            }
        }
        mvc.perform(get("/api/profiles").param("size", "100"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void searchUsesCompleteTrimmedTag() throws Exception {
        createSeller("one@example.test", "[\"ceramics\"]");
        mvc.perform(get("/api/profiles/search").param("tag", "  CeRaMiCs  "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/profiles/search").param("tag", "ceram"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/profiles/search").param("tag", "x".repeat(41)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.tag").exists());
    }

    private long createSeller(String email, String tags) throws Exception {
        MvcResult result = mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                .content("{\"shopName\":\"Clay Studio\",\"email\":\"" + email + "\",\"description\":\"Makes ceramic kitchenware\",\"tags\":" + tags + "}"))
                .andExpect(status().isCreated()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createProduct(long ownerId, String name, String tags) throws Exception {
        MvcResult result = mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"description\":\"Handmade tea mug\",\"tags\":" + tags + ",\"ownerId\":" + ownerId + "}"))
                .andExpect(status().isCreated()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
