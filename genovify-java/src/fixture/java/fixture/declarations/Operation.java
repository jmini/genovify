package fixture.declarations;

import java.util.function.IntBinaryOperator;

public enum Operation implements IntBinaryOperator {

    PLUS('+') {

        @Override
        public int applyAsInt(int left, int right) {
            return left + right;
        }
    },

    MINUS('-') {

        @Override
        public int applyAsInt(int left, int right) {
            return left - right;
        }
    },

    /**
     * Returns the first operand.
     */
    @Deprecated
    FIRST('1') {

        public int applyAsInt(int left, int right) {
            return left;
        }
    };

    private final char symbol;

    Operation(char symbol) {
        this.symbol = symbol;
    }

    public static Operation last() {
        return MINUS;
    }

    public char symbol() {
        return symbol;
    }
}
