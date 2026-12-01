package honzacode.semester_assignment.shared.filter;

import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class FilterTokenizer {

    private static final Pattern NUMBER = Pattern.compile(
            "-?(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][+-]?\\d+)?");

    public List<FilterToken> tokenize(String input) {
        List<FilterToken> tokens = new ArrayList<>();
        int position = 0;
        while (position < input.length()) {
            char current = input.charAt(position);
            if (Character.isWhitespace(current)) {
                position++;
            } else if (current == '(') {
                tokens.add(new FilterToken(FilterToken.Type.LEFT_PAREN, "(", position++));
            } else if (current == ')') {
                tokens.add(new FilterToken(FilterToken.Type.RIGHT_PAREN, ")", position++));
            } else if (current == ',') {
                tokens.add(new FilterToken(FilterToken.Type.COMMA, ",", position++));
            } else if (current == '\'') {
                TokenizedString string = readString(input, position);
                tokens.add(new FilterToken(FilterToken.Type.STRING, string.value(), position));
                position = string.nextPosition();
            } else {
                int start = position;
                while (position < input.length()
                        && !Character.isWhitespace(input.charAt(position))
                        && input.charAt(position) != '('
                        && input.charAt(position) != ')'
                        && input.charAt(position) != ',') {
                    position++;
                }
                String value = input.substring(start, position);
                validateCharacters(value, start);
                tokens.add(classify(value, start));
            }
        }
        tokens.add(new FilterToken(FilterToken.Type.END, "", input.length()));
        return List.copyOf(tokens);
    }

    private void validateCharacters(String value, int position) {
        if (NUMBER.matcher(value).matches() || isOffsetDateTime(value)) {
            return;
        }
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (!Character.isLetterOrDigit(current)
                    && current != '_'
                    && current != '-'
                    && current != '.') {
                throw new InvalidFilterException(
                        "Unsupported character '" + current + "'", position + index);
            }
        }
    }

    private boolean isOffsetDateTime(String value) {
        try {
            OffsetDateTime.parse(value);
            return true;
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    private TokenizedString readString(String input, int quotePosition) {
        StringBuilder value = new StringBuilder();
        int position = quotePosition + 1;
        while (position < input.length()) {
            char current = input.charAt(position);
            if (current == '\\') {
                if (position + 1 >= input.length()) {
                    throw new InvalidFilterException("A string escape is incomplete", position);
                }
                value.append(input.charAt(position + 1));
                position += 2;
            } else if (current == '\'') {
                if (position + 1 < input.length() && input.charAt(position + 1) == '\'') {
                    value.append('\'');
                    position += 2;
                } else {
                    return new TokenizedString(value.toString(), position + 1);
                }
            } else {
                value.append(current);
                position++;
            }
        }
        throw new InvalidFilterException("Unterminated string literal", quotePosition);
    }

    private FilterToken classify(String value, int position) {
        String lowerCase = value.toLowerCase(Locale.ROOT);
        return switch (lowerCase) {
            case "and" -> new FilterToken(FilterToken.Type.AND, value, position);
            case "or" -> new FilterToken(FilterToken.Type.OR, value, position);
            case "true", "false" -> new FilterToken(FilterToken.Type.BOOLEAN, lowerCase, position);
            default -> {
                FilterOperator operator = FilterOperator.fromCode(lowerCase);
                if (operator != null) {
                    yield new FilterToken(FilterToken.Type.OPERATOR, lowerCase, position);
                }
                FilterToken.Type type = NUMBER.matcher(value).matches()
                        ? FilterToken.Type.NUMBER
                        : FilterToken.Type.IDENTIFIER;
                yield new FilterToken(type, value, position);
            }
        };
    }

    private record TokenizedString(String value, int nextPosition) {
    }
}
