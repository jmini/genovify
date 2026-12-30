package example;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Generated from currencies.csv, do not edit.
 */
public enum Currency {

    CHF("Swiss Franc", 2),
    EUR("Euro", 2),
    JPY("Japanese Yen", 0);

    private final String label;

    private final int digits;

    Currency(String label, int digits) {
        this.label = label;
        this.digits = digits;
    }

    public String getLabel() {
        return label;
    }

    public String format(BigDecimal amount) {
        if (amount == null) {
            return "";
        }
        BigDecimal rounded = amount.setScale(digits, RoundingMode.HALF_UP);
        return rounded + " " + name();
    }
}
