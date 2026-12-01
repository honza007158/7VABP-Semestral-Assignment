package honzacode.semester_assignment.order;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PercentDiscountStrategyTest {

    private final PercentDiscountStrategy strategy = new PercentDiscountStrategy();

    @ParameterizedTest
    @CsvSource({
            "10.00, 0, 0.00",
            "12.34, 15, 1.85",
            "10.05, 12.5, 1.26",
            "10.00, 100, 10.00",
            "10.00, 150, 10.00",
            "0.00, 100, 0.00"
    })
    void appliesAcceptedPercentagesWithHalfUpRoundingAndCapsAtUnitPrice(
            String unitPriceText,
            String percentageText,
            String expectedText) {
        BigDecimal unitPrice = new BigDecimal(unitPriceText);
        BigDecimal actual = strategy.calculate(unitPrice, new BigDecimal(percentageText));

        assertEquals(new BigDecimal(expectedText), actual);
        assertEquals(2, actual.scale());
        assertTrue(actual.compareTo(unitPrice) <= 0);
    }

    @ParameterizedTest
    @CsvSource({
            "1.00, 12.5, 0.13",
            "2.00, 12.5, 0.25",
            "8.00, 12.5, 1.00"
    })
    void roundsHalfCentResultsUpDeterministically(
            String unitPriceText,
            String percentageText,
            String expectedText) {
        assertEquals(
                new BigDecimal(expectedText),
                strategy.calculate(new BigDecimal(unitPriceText), new BigDecimal(percentageText)));
    }
}
