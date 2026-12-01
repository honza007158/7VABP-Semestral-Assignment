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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
                .andExpect(header().exists("Location"))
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
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("The request is invalid."))
                .andExpect(jsonPath("$.instance").value("/api/v1/categories"))
                .andExpect(jsonPath("$.errors.name").exists());
        perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + "C".repeat(101) + "\",\"description\":null,\"parentId\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());

        perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("The request is invalid."))
                .andExpect(jsonPath("$.instance").value("/api/v1/categories"));

        perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":null,"parentId":null}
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
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A category with this name already exists."))
                .andExpect(jsonPath("$.instance").value("/api/v1/categories"));

        perform(put("/api/v1/categories/" + rootId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Root","description":null,"parentId":%d}
                                """.formatted(childId)))
                .andExpect(status().isBadRequest());

        perform(delete("/api/v1/categories/" + rootId))
                .andExpect(status().isConflict());

        perform(delete("/api/v1/categories/" + childId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        perform(delete("/api/v1/categories/" + rootId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        perform(get("/api/v1/categories/" + rootId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Category %d was not found.".formatted(rootId)))
                .andExpect(jsonPath("$.instance").value("/api/v1/categories/" + rootId));
        perform(delete("/api/v1/categories/" + rootId))
                .andExpect(status().isNotFound());

        perform(get("/api/v1/categories").param("page", "not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("The request is invalid."))
                .andExpect(jsonPath("$.instance").value("/api/v1/categories"));
        perform(get("/api/v1/categories").param("size", "not-a-number"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsMultiLevelCyclesAndAllowsUnchangedCategoryNames() throws Exception {
        long rootId = createCategory("Root node", null);
        long childId = createCategory("Child node", rootId);
        long grandchildId = createCategory("Grandchild node", childId);

        perform(put("/api/v1/categories/" + rootId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Root node","description":null,"parentId":null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Root node"));

        perform(put("/api/v1/categories/" + rootId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Root node","description":null,"parentId":%d}
                                """.formatted(grandchildId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A category cannot be its own ancestor."));

        perform(put("/api/v1/categories/" + childId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"root NODE","description":null,"parentId":%d}
                                """.formatted(rootId)))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsUnknownAndSelfParentReferences() throws Exception {
        perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Missing parent","description":null,"parentId":999999}
                                """))
                .andExpect(status().isNotFound());

        long categoryId = createCategory("Self parent", null);
        perform(put("/api/v1/categories/" + categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Self parent","description":null,"parentId":%d}
                                """.formatted(categoryId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void filtersBeforeSortingAndPagingAndRejectsInvalidExpressions() throws Exception {
        createCategory("Page item Alpha", null);
        createCategory("Page item Beta", null);

        perform(get("/api/v1/categories")
                        .param("filter", "name ct 'page item'")
                        .param("sort", "name,desc")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Page item Beta"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));

        perform(get("/api/v1/categories").param("filter", "name eq 'not present'"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0));
        perform(get("/api/v1/categories").param("filter", "name ct"))
                .andExpect(status().isBadRequest());
        perform(get("/api/v1/categories").param("filter", "name ct 42"))
                .andExpect(status().isBadRequest());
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
