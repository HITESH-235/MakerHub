package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:makerhubunexpected;DB_CLOSE_DELAY=-1")
class UnexpectedErrorTest {
    @Autowired MockMvc mvc;
    @MockitoBean ProductService products;

    @Test
    void unexpectedExceptionReturnsSafeError() throws Exception {
        when(products.findAll(0, 10)).thenThrow(new IllegalStateException("private implementation detail"));
        mvc.perform(get("/api/listings"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/listings"))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.errors.size()").value(0))
                .andExpect(jsonPath("$.message", not(containsString("private"))));
    }
}
