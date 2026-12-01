package honzacode.semester_assignment.shared.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public final class PageableUtils {

    public static final int MAX_PAGE_SIZE = 100;

    private PageableUtils() {
    }

    public static Pageable limitPageSize(Pageable pageable) {
        int size = Math.max(1, Math.min(pageable.getPageSize(), MAX_PAGE_SIZE));
        int page = Math.max(0, pageable.getPageNumber());
        return PageRequest.of(page, size, pageable.getSort());
    }
}
