package honzacode.semester_assignment.shared.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class PageableWebConfiguration implements WebMvcConfigurer {

    private final PageableParameterValidationInterceptor pageableParameterValidationInterceptor;

    public PageableWebConfiguration(PageableParameterValidationInterceptor pageableParameterValidationInterceptor) {
        this.pageableParameterValidationInterceptor = pageableParameterValidationInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(pageableParameterValidationInterceptor);
    }
}
