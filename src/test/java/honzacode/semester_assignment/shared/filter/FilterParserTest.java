package honzacode.semester_assignment.shared.filter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FilterParserTest {

    private final FilterParser parser = new FilterParser(new FilterTokenizer());

    @Test
    void parsesAndBeforeOrAndPreservesParentheses() {
        FilterNode node = parser.parse("price gt 100 OR tags cv 'sale' AND name ct 'shirt'");

        OrNode root = assertInstanceOf(OrNode.class, node);
        assertInstanceOf(ComparisonNode.class, root.left());
        AndNode right = assertInstanceOf(AndNode.class, root.right());
        assertInstanceOf(ComparisonNode.class, right.left());
        assertInstanceOf(ComparisonNode.class, right.right());

        FilterNode grouped = parser.parse("(price gt 100 OR tags cv 'sale') AND name ct 'shirt'");
        AndNode groupedRoot = assertInstanceOf(AndNode.class, grouped);
        assertInstanceOf(OrNode.class, groupedRoot.left());
    }

    @Test
    void parsesInListsAndEscapedQuotedStrings() {
        ComparisonNode values = assertInstanceOf(ComparisonNode.class, parser.parse("status in (NEW,PAID)"));
        assertEquals(2, values.values().size());

        ComparisonNode quoted = assertInstanceOf(
                ComparisonNode.class,
                parser.parse("name eq 'Bob\\'s store'"));
        assertEquals("Bob's store", quoted.values().get(0).value());
    }

    @Test
    void reportsEmptyListsUnterminatedStringsAndUnexpectedTokensWithPositions() {
        InvalidFilterException emptyList = assertThrows(
                InvalidFilterException.class,
                () -> parser.parse("status in ()"));
        assertEquals(11, emptyList.getPosition());

        assertThrows(InvalidFilterException.class, () -> parser.parse("name eq 'unfinished"));
        assertThrows(InvalidFilterException.class, () -> parser.parse("name eq 'sale' OR 1=1"));
    }

    @Test
    void acceptsIsoDatesAndNegativeDecimalValuesAsDistinctValueTypes() {
        AndNode node = assertInstanceOf(
                AndNode.class,
                parser.parse("price ge -12.50 AND startDate le 2026-01-03"));
        ComparisonNode number = assertInstanceOf(ComparisonNode.class, node.left());
        ComparisonNode date = assertInstanceOf(ComparisonNode.class, node.right());
        assertEquals(FilterValue.Kind.NUMBER, number.values().get(0).kind());
        assertEquals(FilterValue.Kind.BAREWORD, date.values().get(0).kind());
    }

    @Test
    void recognizesEverySupportedComparisonOperator() {
        for (String operator : new String[]{"eq", "ne", "gt", "ge", "lt", "le", "ct", "sw", "cv"}) {
            assertInstanceOf(ComparisonNode.class, parser.parse("field " + operator + " 'value'"));
        }
        assertInstanceOf(ComparisonNode.class, parser.parse("field in ('one','two')"));
    }

    @Test
    void reportsEmptyInputAtTheStart() {
        InvalidFilterException empty = assertThrows(InvalidFilterException.class, () -> parser.parse(""));
        InvalidFilterException whitespace = assertThrows(InvalidFilterException.class, () -> parser.parse("   "));

        assertEquals(0, empty.getPosition());
        assertEquals(0, whitespace.getPosition());
    }

    @Test
    void reportsMissingComparisonOperatorAndValueAtTheExpectedToken() {
        InvalidFilterException missingOperator = assertThrows(
                InvalidFilterException.class,
                () -> parser.parse("name 'value'"));
        InvalidFilterException missingValue = assertThrows(
                InvalidFilterException.class,
                () -> parser.parse("name eq "));

        assertEquals(5, missingOperator.getPosition());
        assertEquals(8, missingValue.getPosition());
    }

    @Test
    void reportsMissingAndExtraParenthesesAtTheirSourcePositions() {
        InvalidFilterException missingClose = assertThrows(
                InvalidFilterException.class,
                () -> parser.parse("status in (A,B"));
        InvalidFilterException extraClose = assertThrows(
                InvalidFilterException.class,
                () -> parser.parse("(name eq 'x'))"));

        assertEquals(14, missingClose.getPosition());
        assertEquals(13, extraClose.getPosition());
    }

    @Test
    void rejectsTrailingTokensAtTheirPosition() {
        InvalidFilterException exception = assertThrows(
                InvalidFilterException.class,
                () -> parser.parse("name eq 'x' extra"));

        assertEquals(12, exception.getPosition());
    }

    @Test
    void reportsMalformedAndEmptyInListsAtTheUnexpectedToken() {
        InvalidFilterException empty = assertThrows(
                InvalidFilterException.class,
                () -> parser.parse("status in ()"));
        InvalidFilterException trailingComma = assertThrows(
                InvalidFilterException.class,
                () -> parser.parse("status in (A,)"));
        InvalidFilterException missingComma = assertThrows(
                InvalidFilterException.class,
                () -> parser.parse("status in (A B)"));

        assertEquals(11, empty.getPosition());
        assertEquals(13, trailingComma.getPosition());
        assertEquals(13, missingComma.getPosition());
    }

    @Test
    void parsesKeywordsWithoutCaseSensitivity() {
        AndNode node = assertInstanceOf(
                AndNode.class,
                parser.parse("NAME EQ TRUE aNd status IN (NEW,PAID)"));

        ComparisonNode booleanComparison = assertInstanceOf(ComparisonNode.class, node.left());
        ComparisonNode listComparison = assertInstanceOf(ComparisonNode.class, node.right());
        assertEquals("NAME", booleanComparison.field());
        assertEquals(FilterValue.Kind.BOOLEAN, booleanComparison.values().get(0).kind());
        assertEquals("status", listComparison.field());
        assertEquals(2, listComparison.values().size());
    }

    @Test
    void rejectsInjectionLookingInputAtItsUnsupportedCharacter() {
        InvalidFilterException exception = assertThrows(
                InvalidFilterException.class,
                () -> parser.parse("name eq 'sale' OR 1=1"));

        assertEquals(19, exception.getPosition());
    }
}
