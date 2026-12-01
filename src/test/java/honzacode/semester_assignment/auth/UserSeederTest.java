package honzacode.semester_assignment.auth;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:seed-users-tests;DB_CLOSE_DELAY=-1",
        "app.security.seed-users.enabled=true",
        "app.security.seed-users.admin.email=admin.seed@example.com",
        "app.security.seed-users.admin.password=admin-seed-password-1",
        "app.security.seed-users.manager.email=manager.seed@example.com",
        "app.security.seed-users.manager.password=manager-seed-password-1",
        "app.security.seed-users.cashier.email=cashier.seed@example.com",
        "app.security.seed-users.cashier.password=cashier-seed-password-1"
})
@AutoConfigureMockMvc
class UserSeederTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void seedsConfiguredRolesAndEnforcesCategoryPermissions() throws Exception {
        String adminToken = login("admin.seed@example.com", "admin-seed-password-1");
        String managerToken = login("manager.seed@example.com", "manager-seed-password-1");
        String cashierToken = login("cashier.seed@example.com", "cashier-seed-password-1");

        MvcResult createResult = mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Seeded role test","description":null,"parentId":null}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long categoryId = ((Number) JsonPath.read(
                createResult.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Cashier write","description":null,"parentId":null}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/categories/" + categoryId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/categories/" + categoryId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }
}
