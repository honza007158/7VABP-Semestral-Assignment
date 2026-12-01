package honzacode.semester_assignment.shared.web;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PageResponseTest {

    @Test
    void fromPageCopiesPaginationMetadataAndContent() {
        Page<String> page = new PageImpl<>(
                List.of("category-a", "category-b"),
                PageRequest.of(1, 2),
                5
        );

        PageResponse<String> response = PageResponse.from(page);

        assertEquals(List.of("category-a", "category-b"), response.content());
        assertEquals(1, response.page());
        assertEquals(2, response.size());
        assertEquals(5, response.totalElements());
        assertEquals(3, response.totalPages());
    }

    @Test
    void representsAnEmptyPageWithZeroTotalPages() {
        PageResponse<String> response = PageResponse.from(new PageImpl<>(
                List.of(),
                PageRequest.of(0, 20),
                0));

        assertEquals(List.of(), response.content());
        assertEquals(0, response.page());
        assertEquals(20, response.size());
        assertEquals(0, response.totalElements());
        assertEquals(0, response.totalPages());
    }

    @Test
    void preservesLastAndOutOfRangePageMetadata() {
        PageResponse<String> lastPage = PageResponse.from(new PageImpl<>(
                List.of("last"),
                PageRequest.of(2, 2),
                5));
        PageResponse<String> outOfRangePage = PageResponse.from(new PageImpl<>(
                List.of(),
                PageRequest.of(3, 2),
                5));

        assertEquals(2, lastPage.page());
        assertEquals(2, lastPage.size());
        assertEquals(5, lastPage.totalElements());
        assertEquals(3, lastPage.totalPages());
        assertEquals(3, outOfRangePage.page());
        assertEquals(2, outOfRangePage.size());
        assertEquals(5, outOfRangePage.totalElements());
        assertEquals(3, outOfRangePage.totalPages());
    }

    @Test
    void copiesMutableSourceContentAndExposesAnImmutableList() {
        List<String> source = new ArrayList<>(List.of("category-a"));
        PageResponse<String> response = new PageResponse<>(source, 0, 10, 1, 1);
        source.add("category-b");

        assertEquals(List.of("category-a"), response.content());
        assertThrows(UnsupportedOperationException.class, () -> response.content().add("category-c"));
    }
}
