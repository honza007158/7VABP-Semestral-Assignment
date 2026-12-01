package honzacode.semester_assignment.shared.filter;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class FilterService {

    private final FilterParser parser;
    private final SpecificationBuilder specificationBuilder;

    public FilterService(FilterParser parser, SpecificationBuilder specificationBuilder) {
        this.parser = parser;
        this.specificationBuilder = specificationBuilder;
    }

    public <T> Specification<T> specification(String expression, FieldRegistry<T> registry) {
        if (expression == null || expression.isBlank()) {
            return null;
        }
        return specificationBuilder.build(parser.parse(expression), registry);
    }
}
