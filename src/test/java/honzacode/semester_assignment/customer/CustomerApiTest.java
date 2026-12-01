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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        perform(get("/api/v1/customers/" + customerId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Customer %d was not found.".formatted(customerId)))
                .andExpect(jsonPath("$.instance").value("/api/v1/customers/" + customerId));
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
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A customer with this email already exists."))
                .andExpect(jsonPath("$.instance").value("/api/v1/customers"));

        perform(get("/api/v1/customers").param("size", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void filtersBeforeSortingAndPagingAndRejectsInvalidLiterals() throws Exception {
        createCustomer("""
                {"firstName":"Ada","lastName":"Lovelace","email":"ada-page@example.com"}
                """);
        createCustomer("""
                {"firstName":"Grace","lastName":"Hopper","email":"grace-page@example.com"}
                """);

        perform(get("/api/v1/customers")
                        .param("filter", "lastName ct 'e'")
                        .param("sort", "lastName,desc")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].lastName").value("Lovelace"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));

        perform(get("/api/v1/customers").param("filter", "firstName eq 'nobody'"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        perform(get("/api/v1/customers").param("filter", "registeredAt ge 'tomorrow'"))
                .andExpect(status().isBadRequest());
        perform(get("/api/v1/customers").param("filter", "loyaltyPoints gt 'many'"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void validatesRequiredFieldsAndCustomerEmailOnUpdate() throws Exception {
        long adaId = createCustomer("""
                {"firstName":"Ada","lastName":"Lovelace","email":"  ADA-UPDATE@EXAMPLE.COM  "}
                """);
        long graceId = createCustomer("""
                {"firstName":"Grace","lastName":"Hopper","email":"grace-update@example.com"}
                """);

        perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":" ","lastName":"","email":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.lastName").exists())
                .andExpect(jsonPath("$.errors.email").exists());
        perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"" + "A".repeat(101)
                                + "\",\"lastName\":\"Lovelace\",\"email\":\"ada-length@example.com\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists());
        perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ada\",\"lastName\":\"Lovelace\",\"email\":\""
                                + "a".repeat(250) + "@example.com\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
        perform(get("/api/v1/customers/" + adaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ada-update@example.com"));

        perform(put("/api/v1/customers/" + adaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Ada","lastName":"Lovelace","email":" ADA-UPDATE@EXAMPLE.COM "}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ada-update@example.com"));

        perform(put("/api/v1/customers/" + adaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Ada","lastName":"Lovelace","email":"GRACE-UPDATE@example.com"}
                                """))
                .andExpect(status().isConflict());
        perform(put("/api/v1/customers/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Unknown","lastName":"Customer","email":"unknown@example.com"}
                                """))
                .andExpect(status().isNotFound());
        perform(get("/api/v1/customers/" + graceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loyaltyPoints").value(0));
    }

    private long createCustomer(String request) throws Exception {
        MvcResult result = perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")));
    }
}
