package honzacode.semester_assignment.shared.filter;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class SpecificationBuilder {

    public <T> Specification<T> build(FilterNode node, FieldRegistry<T> registry) {
        return (root, query, criteriaBuilder) -> toPredicate(node, registry, root, criteriaBuilder);
    }

    private <T> Predicate toPredicate(
            FilterNode node,
            FieldRegistry<T> registry,
            Root<T> root,
            CriteriaBuilder criteriaBuilder) {
        if (node instanceof AndNode andNode) {
            return criteriaBuilder.and(
                    toPredicate(andNode.left(), registry, root, criteriaBuilder),
                    toPredicate(andNode.right(), registry, root, criteriaBuilder));
        }
        if (node instanceof OrNode orNode) {
            return criteriaBuilder.or(
                    toPredicate(orNode.left(), registry, root, criteriaBuilder),
                    toPredicate(orNode.right(), registry, root, criteriaBuilder));
        }
        ComparisonNode comparison = (ComparisonNode) node;
        FilterField field = registry.require(comparison.field(), comparison.position());
        if (!field.operators().contains(comparison.operator())) {
            throw new InvalidFilterException(
                    "Operator '" + comparison.operator().name().toLowerCase(Locale.ROOT)
                            + "' is not allowed for field '" + comparison.field() + "'",
                    comparison.position());
        }

        Path<?> path = resolvePath(root, field.entityPath());
        if (comparison.operator() == FilterOperator.CV) {
            Object value = convert(comparison.values().get(0), field.valueType());
            if (value instanceof String text) {
                value = text.toLowerCase(Locale.ROOT);
            }
            return isMember(criteriaBuilder, path, value);
        }
        if (comparison.operator() == FilterOperator.IN) {
            List<?> values = comparison.values().stream()
                    .map(value -> convert(value, field.valueType()))
                    .toList();
            if (field.valueType() == String.class) {
                Expression<String> lowerPath = criteriaBuilder.lower(path.as(String.class));
                Set<String> normalized = values.stream()
                        .map(value -> ((String) value).toLowerCase(Locale.ROOT))
                        .collect(Collectors.toSet());
                return lowerPath.in(normalized);
            }
            return path.in(values);
        }

        Object value = convert(comparison.values().get(0), field.valueType());
        if (field.valueType() == String.class) {
            return textPredicate(criteriaBuilder, path, (String) value, comparison.operator());
        }
        return scalarPredicate(criteriaBuilder, path, value, field.valueType(), comparison.operator());
    }

    private Path<?> resolvePath(Root<?> root, String entityPath) {
        Path<?> path = root;
        for (String segment : entityPath.split("\\.")) {
            path = path.get(segment);
        }
        return path;
    }

    private Predicate textPredicate(
            CriteriaBuilder criteriaBuilder,
            Path<?> path,
            String value,
            FilterOperator operator) {
        Expression<String> lowerPath = criteriaBuilder.lower(path.as(String.class));
        String lowerValue = value.toLowerCase(Locale.ROOT);
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(lowerPath, lowerValue);
            case NE -> criteriaBuilder.notEqual(lowerPath, lowerValue);
            case CT -> criteriaBuilder.like(lowerPath, "%" + escapeLikeValue(lowerValue) + "%", '\\');
            case SW -> criteriaBuilder.like(lowerPath, escapeLikeValue(lowerValue) + "%", '\\');
            default -> throw new IllegalStateException("Unsupported text operator: " + operator);
        };
    }

    private Predicate scalarPredicate(
            CriteriaBuilder criteriaBuilder,
            Path<?> path,
            Object value,
            Class<?> valueType,
            FilterOperator operator) {
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(path, value);
            case NE -> criteriaBuilder.notEqual(path, value);
            case GT, GE, LT, LE -> orderedPredicate(criteriaBuilder, path, value, valueType, operator);
            default -> throw new IllegalStateException("Unsupported scalar operator: " + operator);
        };
    }

    private Predicate orderedPredicate(
            CriteriaBuilder criteriaBuilder,
            Path<?> path,
            Object value,
            Class<?> valueType,
            FilterOperator operator) {
        if (valueType == BigDecimal.class) {
            return orderedPredicate(criteriaBuilder, path.as(BigDecimal.class), (BigDecimal) value, operator);
        }
        if (valueType == Integer.class || valueType == int.class) {
            return orderedPredicate(criteriaBuilder, path.as(Integer.class), (Integer) value, operator);
        }
        if (valueType == Long.class || valueType == long.class) {
            return orderedPredicate(criteriaBuilder, path.as(Long.class), (Long) value, operator);
        }
        if (valueType == LocalDate.class) {
            return orderedPredicate(criteriaBuilder, path.as(LocalDate.class), (LocalDate) value, operator);
        }
        if (valueType == Instant.class) {
            return orderedPredicate(criteriaBuilder, path.as(Instant.class), (Instant) value, operator);
        }
        throw new IllegalStateException("No ordering implementation for filter field type: " + valueType);
    }

    private <T extends Comparable<? super T>> Predicate orderedPredicate(
            CriteriaBuilder criteriaBuilder,
            Expression<T> path,
            T value,
            FilterOperator operator) {
        return switch (operator) {
            case GT -> criteriaBuilder.greaterThan(path, value);
            case GE -> criteriaBuilder.greaterThanOrEqualTo(path, value);
            case LT -> criteriaBuilder.lessThan(path, value);
            case LE -> criteriaBuilder.lessThanOrEqualTo(path, value);
            default -> throw new IllegalStateException("Unsupported ordering operator: " + operator);
        };
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private Predicate isMember(CriteriaBuilder criteriaBuilder, Path<?> path, Object value) {
        return criteriaBuilder.isMember(value, (Expression) path);
    }

    private String escapeLikeValue(String value) {
        return value.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private Object convert(FilterValue value, Class<?> targetType) {
        try {
            if (targetType == String.class) {
                if (value.kind() != FilterValue.Kind.STRING && value.kind() != FilterValue.Kind.BAREWORD) {
                    throw invalidValue(value, targetType);
                }
                return value.value();
            }
            if (targetType == BigDecimal.class) {
                requireKind(value, FilterValue.Kind.NUMBER, targetType);
                return new BigDecimal(value.value());
            }
            if (targetType == Integer.class || targetType == int.class) {
                requireKind(value, FilterValue.Kind.NUMBER, targetType);
                return new BigDecimal(value.value()).intValueExact();
            }
            if (targetType == Long.class || targetType == long.class) {
                requireKind(value, FilterValue.Kind.NUMBER, targetType);
                return new BigDecimal(value.value()).longValueExact();
            }
            if (targetType == Boolean.class || targetType == boolean.class) {
                requireKind(value, FilterValue.Kind.BOOLEAN, targetType);
                return Boolean.valueOf(value.value());
            }
            if (targetType == LocalDate.class) {
                requireDateKind(value, targetType);
                return LocalDate.parse(value.value());
            }
            if (targetType == Instant.class) {
                requireDateKind(value, targetType);
                return Instant.parse(value.value());
            }
            if (targetType.isEnum()) {
                if (value.kind() != FilterValue.Kind.BAREWORD && value.kind() != FilterValue.Kind.STRING) {
                    throw invalidValue(value, targetType);
                }
                String expected = value.value().toUpperCase(Locale.ROOT);
                for (Object constant : targetType.getEnumConstants()) {
                    if (((Enum<?>) constant).name().equals(expected)) {
                        return constant;
                    }
                }
                throw invalidValue(value, targetType);
            }
        } catch (NumberFormatException | ArithmeticException | DateTimeParseException exception) {
            throw invalidValue(value, targetType);
        }
        throw new InvalidFilterException("Unsupported filter field type '" + targetType.getSimpleName() + "'",
                value.position());
    }

    private void requireKind(FilterValue value, FilterValue.Kind expected, Class<?> targetType) {
        if (value.kind() != expected) {
            throw invalidValue(value, targetType);
        }
    }

    private void requireDateKind(FilterValue value, Class<?> targetType) {
        if (value.kind() != FilterValue.Kind.STRING && value.kind() != FilterValue.Kind.BAREWORD) {
            throw invalidValue(value, targetType);
        }
    }

    private InvalidFilterException invalidValue(FilterValue value, Class<?> targetType) {
        return new InvalidFilterException(
                "Value '" + value.value() + "' is invalid for type '" + targetType.getSimpleName() + "'",
                value.position());
    }
}
