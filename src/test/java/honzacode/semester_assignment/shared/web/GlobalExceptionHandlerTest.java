package honzacode.semester_assignment.shared.web;

import honzacode.semester_assignment.shared.exception.NotFoundException;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.exception.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;

import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest("GET", "/api/v1/categories/42");
    }

    @Test
    void badRequestConflictAndUnauthorizedExceptionsHaveProblemDetails() {
        assertProblem(handler.handleBadRequest(new BadRequestException("Invalid filter."), request),
                HttpStatus.BAD_REQUEST, "Invalid filter.");
        assertProblem(handler.handleConflict(new ConflictException("Duplicate category."), request),
                HttpStatus.CONFLICT, "Duplicate category.");
        assertProblem(handler.handleUnauthorized(new UnauthorizedException(), request),
                HttpStatus.UNAUTHORIZED, "Invalid email or password.");
    }

    @Test
    void notFoundExceptionReturnsProblemDetailWithRequestPath() {
        ProblemDetail problem = handler.handleNotFound(
                new NotFoundException("Category 42 was not found."),
                request
        );

        assertProblem(problem, HttpStatus.NOT_FOUND, "Category 42 was not found.");
    }

    @Test
    void invalidRequestIncludesSortedFieldValidationErrors() throws Exception {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "name", "must not be blank"));
        bindingResult.addError(new FieldError("request", "email", "must be a valid email"));
        Method method = getClass().getDeclaredMethod("validationTarget", String.class);
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(
                new MethodParameter(method, 0), bindingResult);

        ProblemDetail problem = handler.handleInvalidRequest(exception, request);

        assertProblem(problem, HttpStatus.BAD_REQUEST, "The request is invalid.");
        assertEquals(Map.of("email", "must be a valid email", "name", "must not be blank"),
                problem.getProperties().get("errors"));
    }

    @Test
    void malformedRequestHasBadRequestProblemDetailWithoutFieldErrors() {
        ProblemDetail problem = handler.handleInvalidRequest(
                new HttpMessageNotReadableException("Malformed JSON", new MockHttpInputMessage(new byte[0])),
                request);

        assertProblem(problem, HttpStatus.BAD_REQUEST, "The request is invalid.");
        assertNull(problem.getProperties());
    }

    @Test
    void methodNotAllowedAndForbiddenExceptionsHaveProblemDetails() {
        ProblemDetail methodProblem = handler.handleMethodNotSupported(
                new HttpRequestMethodNotSupportedException("PATCH"), request);
        assertEquals(HttpStatus.METHOD_NOT_ALLOWED.value(), methodProblem.getStatus());
        assertEquals("Method Not Allowed", methodProblem.getTitle());
        assertEquals("/api/v1/categories/42", methodProblem.getInstance().toString());

        ProblemDetail forbidden = handler.handleAccessDenied(
                new AccessDeniedException("internal authorization detail"), request);
        assertProblem(forbidden, HttpStatus.FORBIDDEN,
                "You do not have permission to access this resource.");
    }

    @Test
    void frameworkErrorResponseUsesSafeProblemDetail() {
        ResponseEntity<ProblemDetail> response = handler.handleUnexpected(
                new HttpMediaTypeNotSupportedException("application/xml"), request);

        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, response.getStatusCode());
        ProblemDetail problem = response.getBody();
        assertInstanceOf(ProblemDetail.class, problem);
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(), problem.getStatus());
        assertEquals("Unsupported Media Type", problem.getTitle());
        assertEquals("415 UNSUPPORTED_MEDIA_TYPE", problem.getDetail());
        assertEquals("/api/v1/categories/42", problem.getInstance().toString());
    }

    @Test
    void unexpectedExceptionDoesNotExposeInternalMessage() {
        String secret = "database password leaked";
        ResponseEntity<ProblemDetail> response = handler.handleUnexpected(
                new IllegalStateException(secret), request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        ProblemDetail problem = response.getBody();
        assertInstanceOf(ProblemDetail.class, problem);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), problem.getStatus());
        assertEquals("Internal Server Error", problem.getTitle());
        assertEquals("An unexpected error occurred.", problem.getDetail());
        assertFalse(problem.getDetail().contains(secret));
        assertEquals("/api/v1/categories/42", problem.getInstance().toString());
    }

    private void assertProblem(ProblemDetail problem, HttpStatus status, String detail) {
        assertEquals(status.value(), problem.getStatus());
        assertEquals(status.getReasonPhrase(), problem.getTitle());
        assertEquals(detail, problem.getDetail());
        assertEquals("/api/v1/categories/42", problem.getInstance().toString());
    }

    private void validationTarget(String value) {
    }
}
