package honzacode.semester_assignment.shared.filter;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class FilterParserPropertiesTest {

    private final FilterParser parser = new FilterParser(new FilterTokenizer());

    @Property(tries = 200)
    void roundTripsEscapedQuotedValues(@ForAll("filterStrings") String value) {
        FilterNode node = parser.parse("name eq " + quote(value));

        ComparisonNode comparison = assertInstanceOf(ComparisonNode.class, node);
        assertEquals("name", comparison.field());
        assertEquals(FilterValue.Kind.STRING, comparison.values().get(0).kind());
        assertEquals(value, comparison.values().get(0).value());
    }

    @Provide
    Arbitrary<String> filterStrings() {
        return Arbitraries.of("a", "Z", " ", "%", "_", "\\", "'", "\"", "0", "-")
                .list()
                .ofMinSize(0)
                .ofMaxSize(40)
                .map(FilterParserPropertiesTest::join);
    }

    private static String quote(String value) {
        return "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'";
    }

    private static String join(List<String> parts) {
        return String.join("", parts);
    }
}
