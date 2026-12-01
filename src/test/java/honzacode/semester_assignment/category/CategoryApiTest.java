package honzacode.semester_assignment.category;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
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

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Beans","description":"Coffee beans","parentId":%d}
                                """.formatted(parentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentId").value(parentId))
                .andExpect(jsonPath("$.parentName").value("Coffee"));

        mockMvc.perform(get("/api/v1/categories").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.size").value(1));

        mockMvc.perform(get("/api/v1/categories").param("size", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void validatesCategoryNamesAndProtectsHierarchy() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"   ","description":null,"parentId":null}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());

        long rootId = createCategory("Root", null);
        long childId = createCategory("Child", rootId);

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" root ","description":null,"parentId":null}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/v1/categories/" + rootId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Root","description":null,"parentId":%d}
                                """.formatted(childId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/v1/categories/" + rootId))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/categories/" + childId))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/categories/" + rootId))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/categories/" + rootId))
                .andExpect(status().isNotFound());
    }

    private long createCategory(String name, Long parentId) throws Exception {
        String request = """
                {"name":"%s","description":null,"parentId":%s}
                """.formatted(name, parentId == null ? "null" : parentId);
        MvcResult result = mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }
}
