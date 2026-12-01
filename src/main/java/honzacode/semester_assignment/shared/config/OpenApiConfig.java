package honzacode.semester_assignment.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI semesterAssignmentOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Retail Store & Promotional Campaign API")
                        .version("v1")
                        .description("""
                                REST API for retail products, customers, promotional campaigns, and orders.
                                List endpoints support pagination and the documented filter DSL.
                                Use the Authorize button with a JWT bearer token for protected endpoints.
                                """))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
