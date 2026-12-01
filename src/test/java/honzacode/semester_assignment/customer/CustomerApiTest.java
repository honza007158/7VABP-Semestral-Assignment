package honzacode.semester_assignment.customer;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CustomerApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsReadsUpdatesAndDeletesCustomer() throws Exception {
        long customerId = createCustomer("""
                {"firstName":"Ada","lastName":"Lovelace","email":"ADA@EXAMPLE.COM"}
                """);

        perform(get("/api/v1/customers/" + customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ada@example.com"))
                .andExpect(jsonPath("$.loyaltyPoints").value(0))
                .andExpect(jsonPath("$.registeredAt").isNotEmpty());

        perform(put("/api/v1/customers/" + customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Augusta","lastName":"Lovelace","email":"ada@example.com"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Augusta"));

        perform(delete("/api/v1/customers/" + customerId))
                .andExpect(status().isNoContent());
        perform(get("/api/v1/customers/" + customerId))
                .andExpect(status().isNotFound());
    }

    @Test
    void validatesCustomerEmailAndEnforcesUniquenessAndPageLimit() throws Exception {
        perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Grace","lastName":"Hopper","email":"not-an-email"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        createCustomer("""
                {"firstName":"Grace","lastName":"Hopper","email":"grace@example.com"}
                """);

        perform(get("/api/v1/customers")
                        .param("filter", "lastName sw 'hop' AND loyaltyPoints ge 0"
                                + " AND registeredAt le '2099-12-31T23:59:59Z'"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].lastName").value("Hopper"));

        perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Other","lastName":"Person","email":"GRACE@example.com"}
                                """))
                .andExpect(status().isConflict());

        perform(get("/api/v1/customers").param("size", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    private long createCustomer(String request) throws Exception {
        MvcResult result = perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")));
    }
}
