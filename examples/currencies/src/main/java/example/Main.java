package example;

import java.math.BigDecimal;

public class Main {

    public static void main(String[] args) {
        BigDecimal amount = new BigDecimal("1234.567");
        for (Currency currency : Currency.values()) {
            System.out.println(currency.getLabel() + ": " + currency.format(amount));
        }
    }
}
