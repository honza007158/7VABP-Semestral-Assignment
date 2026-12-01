package honzacode.semester_assignment.shared.web;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PageableUtilsTest {

    @Test
    void preservesValidPageSizeAndSort() {
        Sort sort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("name"));
        Pageable result = PageableUtils.limitPageSize(PageRequest.of(3, 25, sort));

        assertEquals(3, result.getPageNumber());
        assertEquals(25, result.getPageSize());
        assertEquals(sort, result.getSort());
    }

    @Test
    void clampsNegativePageAndNonPositiveSizeToSupportedMinimum() {
        Pageable invalidPageable = mock(Pageable.class);
        when(invalidPageable.getPageNumber()).thenReturn(-4);
        when(invalidPageable.getPageSize()).thenReturn(0);
        when(invalidPageable.getSort()).thenReturn(Sort.by("name"));

        Pageable result = PageableUtils.limitPageSize(invalidPageable);

        assertEquals(0, result.getPageNumber());
        assertEquals(1, result.getPageSize());
        assertEquals(Sort.by("name"), result.getSort());
    }

    @Test
    void capsOversizedPageAndPreservesPositivePage() {
        Pageable oversizedPageable = mock(Pageable.class);
        when(oversizedPageable.getPageNumber()).thenReturn(2);
        when(oversizedPageable.getPageSize()).thenReturn(500);
        when(oversizedPageable.getSort()).thenReturn(Sort.unsorted());

        Pageable result = PageableUtils.limitPageSize(oversizedPageable);

        assertEquals(2, result.getPageNumber());
        assertEquals(100, result.getPageSize());
        assertEquals(Sort.unsorted(), result.getSort());
    }
}
