package honzacode.semester_assignment.shared.filter;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FilterTokenizerTest {

    private final FilterTokenizer tokenizer = new FilterTokenizer();

    @Test
    void recognizesEveryTokenKindAndRecordsSourcePositions() {
        List<FilterToken> tokens = tokenizer.tokenize("field eq 12.5 true 'word' (other), AND or");

        assertEquals(List.of(
                FilterToken.Type.IDENTIFIER,
                FilterToken.Type.OPERATOR,
                FilterToken.Type.NUMBER,
                FilterToken.Type.BOOLEAN,
                FilterToken.Type.STRING,
                FilterToken.Type.LEFT_PAREN,
                FilterToken.Type.IDENTIFIER,
                FilterToken.Type.RIGHT_PAREN,
                FilterToken.Type.COMMA,
                FilterToken.Type.AND,
                FilterToken.Type.OR,
                FilterToken.Type.END
        ), tokens.stream().map(FilterToken::type).toList());
        assertEquals(List.of(0, 6, 9, 14, 19, 26, 27, 32, 33, 35, 39, 41),
                tokens.stream().map(FilterToken::position).toList());
        assertEquals("12.5", tokens.get(2).value());
        assertEquals("true", tokens.get(3).value());
        assertEquals("eq", tokens.get(1).value());
    }

    @Test
    void decodesEscapedQuotesAndBackslashesInsideStrings() {
        List<FilterToken> tokens = tokenizer.tokenize("name eq 'Bob\\'s\\\\shop'");

        assertEquals(FilterToken.Type.STRING, tokens.get(2).type());
        assertEquals("Bob's\\shop", tokens.get(2).value());
    }

    @Test
    void decodesDoubledQuotesAndContinuesWithFollowingTokens() {
        List<FilterToken> tokens = tokenizer.tokenize("name eq 'Bob''s shop' AND active eq true");

        assertEquals(FilterToken.Type.STRING, tokens.get(2).type());
        assertEquals("Bob's shop", tokens.get(2).value());
        assertEquals(FilterToken.Type.AND, tokens.get(3).type());
        assertEquals(FilterToken.Type.BOOLEAN, tokens.get(6).type());
    }

    @Test
    void reportsUnterminatedStringsAtTheOpeningQuote() {
        InvalidFilterException exception = assertThrows(
                InvalidFilterException.class,
                () -> tokenizer.tokenize("name eq 'unfinished"));

        assertEquals(8, exception.getPosition());
    }

    @Test
    void reportsIncompleteStringEscapesAtTheEscapeCharacter() {
        InvalidFilterException exception = assertThrows(
                InvalidFilterException.class,
                () -> tokenizer.tokenize("name eq 'unfinished\\"));

        assertEquals(19, exception.getPosition());
    }

    @Test
    void treatsMalformedDecimalShapesAsIdentifiersRatherThanNumbers() {
        List<FilterToken> tokens = tokenizer.tokenize("1.2.3");

        assertEquals(FilterToken.Type.IDENTIFIER, tokens.get(0).type());
    }

    @Test
    void acceptsNestedFieldIdentifiersAndNegativeDecimalAndExponentNumbers() {
        List<FilterToken> tokens = tokenizer.tokenize("order.customer.name -12.50 1.25e+3");

        assertEquals(FilterToken.Type.IDENTIFIER, tokens.get(0).type());
        assertEquals("order.customer.name", tokens.get(0).value());
        assertEquals(FilterToken.Type.NUMBER, tokens.get(1).type());
        assertEquals("-12.50", tokens.get(1).value());
        assertEquals(FilterToken.Type.NUMBER, tokens.get(2).type());
        assertEquals("1.25e+3", tokens.get(2).value());
    }

    @Test
    void acceptsOffsetIsoDateTimesAsBarewordValues() {
        List<FilterToken> tokens = tokenizer.tokenize("createdAt eq 2026-01-03T10:15:30+01:00");

        assertEquals(FilterToken.Type.IDENTIFIER, tokens.get(2).type());
        assertEquals("2026-01-03T10:15:30+01:00", tokens.get(2).value());
    }

    @Test
    void rejectsMalformedExponentAtTheUnsupportedSign() {
        InvalidFilterException exception = assertThrows(
                InvalidFilterException.class,
                () -> tokenizer.tokenize("1e+"));

        assertEquals(2, exception.getPosition());
    }

    @Test
    void rejectsUnsupportedPunctuationAtItsSourcePosition() {
        InvalidFilterException exception = assertThrows(
                InvalidFilterException.class,
                () -> tokenizer.tokenize("field eq 'value';"));

        assertEquals(16, exception.getPosition());
    }
}
