package honzacode.semester_assignment.shared.filter;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class FilterParser {

    private final FilterTokenizer tokenizer;

    public FilterParser(FilterTokenizer tokenizer) {
        this.tokenizer = tokenizer;
    }

    public FilterNode parse(String input) {
        if (input == null || input.isBlank()) {
            throw new InvalidFilterException("Filter expression cannot be empty", 0);
        }
        ParserState state = new ParserState(tokenizer.tokenize(input));
        FilterNode node = parseOr(state);
        if (state.current().type() != FilterToken.Type.END) {
            throw new InvalidFilterException("Unexpected token '" + state.current().value() + "'",
                    state.current().position());
        }
        return node;
    }

    private FilterNode parseOr(ParserState state) {
        FilterNode node = parseAnd(state);
        while (state.match(FilterToken.Type.OR)) {
            state.consume();
            node = new OrNode(node, parseAnd(state));
        }
        return node;
    }

    private FilterNode parseAnd(ParserState state) {
        FilterNode node = parsePrimary(state);
        while (state.match(FilterToken.Type.AND)) {
            state.consume();
            node = new AndNode(node, parsePrimary(state));
        }
        return node;
    }

    private FilterNode parsePrimary(ParserState state) {
        if (state.match(FilterToken.Type.LEFT_PAREN)) {
            state.consume();
            FilterNode node = parseOr(state);
            if (!state.match(FilterToken.Type.RIGHT_PAREN)) {
                throw new InvalidFilterException("Expected ')'", state.current().position());
            }
            state.consume();
            return node;
        }
        return parseComparison(state);
    }

    private FilterNode parseComparison(ParserState state) {
        FilterToken field = state.expect(FilterToken.Type.IDENTIFIER, "Expected a field name");
        FilterToken operatorToken = state.expect(FilterToken.Type.OPERATOR, "Expected a comparison operator");
        FilterOperator operator = FilterOperator.fromCode(operatorToken.value());
        List<FilterValue> values = new ArrayList<>();

        if (operator == FilterOperator.IN) {
            state.expect(FilterToken.Type.LEFT_PAREN, "Expected '(' after 'in'");
            if (state.match(FilterToken.Type.RIGHT_PAREN)) {
                throw new InvalidFilterException("An 'in' list cannot be empty", state.current().position());
            }
            values.add(parseValue(state));
            while (state.match(FilterToken.Type.COMMA)) {
                state.consume();
                values.add(parseValue(state));
            }
            state.expect(FilterToken.Type.RIGHT_PAREN, "Expected ')' after the 'in' values");
        } else {
            values.add(parseValue(state));
        }
        return new ComparisonNode(field.value(), operator, values, field.position());
    }

    private FilterValue parseValue(ParserState state) {
        FilterToken token = state.current();
        FilterValue.Kind kind = switch (token.type()) {
            case STRING -> FilterValue.Kind.STRING;
            case NUMBER -> FilterValue.Kind.NUMBER;
            case BOOLEAN -> FilterValue.Kind.BOOLEAN;
            case IDENTIFIER -> FilterValue.Kind.BAREWORD;
            default -> null;
        };
        if (kind == null) {
            throw new InvalidFilterException("Expected a filter value", token.position());
        }
        state.consume();
        return new FilterValue(kind, token.value(), token.position());
    }

    private static final class ParserState {

        private final List<FilterToken> tokens;
        private int index;

        private ParserState(List<FilterToken> tokens) {
            this.tokens = tokens;
        }

        private FilterToken current() {
            return tokens.get(index);
        }

        private boolean match(FilterToken.Type type) {
            return current().type() == type;
        }

        private FilterToken consume() {
            return tokens.get(index++);
        }

        private FilterToken expect(FilterToken.Type type, String message) {
            if (!match(type)) {
                throw new InvalidFilterException(message, current().position());
            }
            return consume();
        }
    }
}
