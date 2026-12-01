package honzacode.semester_assignment.shared.web;

import honzacode.semester_assignment.shared.exception.BadRequestException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class PageableParameterValidationInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod) || !hasPageableParameter(handlerMethod)) {
            return true;
        }

        validateIntegerParameters(request, "page");
        validateIntegerParameters(request, "size");
        return true;
    }

    private boolean hasPageableParameter(HandlerMethod handlerMethod) {
        for (var parameter : handlerMethod.getMethodParameters()) {
            if (Pageable.class.isAssignableFrom(parameter.getParameterType())) {
                return true;
            }
        }
        return false;
    }

    private void validateIntegerParameters(HttpServletRequest request, String parameterName) {
        String[] values = request.getParameterValues(parameterName);
        if (values == null) {
            return;
        }

        for (String value : values) {
            try {
                Integer.parseInt(value);
            } catch (NumberFormatException exception) {
                throw new BadRequestException("The request is invalid.");
            }
        }
    }
}
