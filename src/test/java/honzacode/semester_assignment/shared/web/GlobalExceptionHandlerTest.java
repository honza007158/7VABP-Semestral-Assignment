package honzacode.semester_assignment.shared.web;

import honzacode.semester_assignment.shared.exception.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void notFoundExceptionReturnsProblemDetailWithRequestPath() {
        HttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/categories/42");

        ProblemDetail problem = handler.handleNotFound(
                new NotFoundException("Category 42 was not found."),
                request
        );

        assertEquals(HttpStatus.NOT_FOUND.value(), problem.getStatus());
        assertEquals("Category 42 was not found.", problem.getDetail());
        assertEquals("/api/v1/categories/42", problem.getInstance().toString());
    }
}
