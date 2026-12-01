package honzacode.semester_assignment.order;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FixedDiscountStrategyTest {

    private final FixedDiscountStrategy strategy = new FixedDiscountStrategy();

    @ParameterizedTest
    @CsvSource({
            "10.00, 0.00, 0.00",
            "10.00, 2.50, 2.50",
            "10.00, 10.00, 10.00",
            "10.00, 12.00, 10.00"
    })
    void capsFixedDiscountAtUnitPriceWithStableScale(
            String unitPriceText,
            String discountText,
            String expectedText) {
        BigDecimal unitPrice = new BigDecimal(unitPriceText);
        BigDecimal discount = new BigDecimal(discountText);

        BigDecimal actual = strategy.calculate(unitPrice, discount);

        assertEquals(new BigDecimal(expectedText), actual);
        assertTrue(actual.compareTo(unitPrice) <= 0);
    }

    @ParameterizedTest
    @CsvSource({
            "0.00, 5.00, 0.00",
            "10.00, 5.00, 5.00",
            "10.00, 100.00, 10.00",
            "10.00, 125.00, 10.00"
    })
    void returnsNoMoreThanTheUnitPriceAtZeroOrdinaryBoundaryAndOverPriceInputs(
            String unitPriceText,
            String discountText,
            String expectedText) {
        BigDecimal unitPrice = new BigDecimal(unitPriceText);
        BigDecimal actual = strategy.calculate(unitPrice, new BigDecimal(discountText));

        assertEquals(new BigDecimal(expectedText), actual);
        assertTrue(actual.compareTo(unitPrice) <= 0);
    }

    @ParameterizedTest
    @CsvSource({
            "10.000, 2.5, 2.50",
            "10.0, 10.000, 10.00",
            "10.000, 12.000, 10.00",
            "10.000, 0.000, 0.00"
    })
    void normalizesEquivalentMoneyValuesToExactlyTwoDecimalPlaces(
            String unitPriceText,
            String discountText,
            String expectedText) {
        BigDecimal actual = strategy.calculate(
                new BigDecimal(unitPriceText),
                new BigDecimal(discountText));

        assertEquals(new BigDecimal(expectedText), actual);
        assertEquals(2, actual.scale());
    }

    @Test
    void rejectsSubCentResultsInsteadOfRoundingThem() {
        assertThrows(ArithmeticException.class, () -> strategy.calculate(
                new BigDecimal("10.00"),
                new BigDecimal("0.001")));
    }
}
