package honzacode.semester_assignment.category;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CategoryApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsHierarchicalCategoriesAndReturnsPagedResults() throws Exception {
        long parentId = createCategory("Coffee", null);

        perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Beans","description":"Coffee beans","parentId":%d}
                                """.formatted(parentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentId").value(parentId))
                .andExpect(jsonPath("$.parentName").value("Coffee"));

        perform(get("/api/v1/categories")
                        .param("filter", "name ct 'beans' AND parentId eq " + parentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Beans"));

        perform(get("/api/v1/categories").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.size").value(1));

        perform(get("/api/v1/categories").param("size", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void validatesCategoryNamesAndProtectsHierarchy() throws Exception {
        perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"   ","description":null,"parentId":null}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());

        long rootId = createCategory("Root", null);
        long childId = createCategory("Child", rootId);

        perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" root ","description":null,"parentId":null}
                                """))
                .andExpect(status().isConflict());

        perform(put("/api/v1/categories/" + rootId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Root","description":null,"parentId":%d}
                                """.formatted(childId)))
                .andExpect(status().isBadRequest());

        perform(delete("/api/v1/categories/" + rootId))
                .andExpect(status().isConflict());

        perform(delete("/api/v1/categories/" + childId))
                .andExpect(status().isNoContent());
        perform(delete("/api/v1/categories/" + rootId))
                .andExpect(status().isNoContent());
        perform(get("/api/v1/categories/" + rootId))
                .andExpect(status().isNotFound());
    }

    private long createCategory(String name, Long parentId) throws Exception {
        String request = """
                {"name":"%s","description":null,"parentId":%s}
                """.formatted(name, parentId == null ? "null" : parentId);
        MvcResult result = perform(post("/api/v1/categories")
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
