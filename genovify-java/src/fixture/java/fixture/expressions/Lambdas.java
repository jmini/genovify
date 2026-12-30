package fixture.expressions;

import static java.util.stream.Collectors.toList;

import java.io.Serializable;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.BinaryOperator;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

import fixture.model.Account;

public class Lambdas {

    public static List<String> tags(Collection<? extends Account> accounts, Set<String> ignored) {
        return accounts
                .stream()
                .flatMap(account -> account.tags().stream())
                .filter(tag -> !ignored.contains(tag))
                .map(tag -> {
                    String line = "#" + tag;
                    return line.trim();
                })
                .sorted(Comparator.<String>naturalOrder().reversed())
                .map(String::toUpperCase)
                .collect(toList());
    }

    public static String all() {
        Runnable run = () -> {
        };
        Supplier<String> supplier = () -> "a";
        BinaryOperator<String> add = (x, y) -> x + y;
        BinaryOperator<String> nested = (x, y) -> {
            return Optional.of(x).map(z -> add.apply(z, y)).get();
        };
        BiFunction<String, Integer, String> typed = (final String text, Integer times) -> {
            return text.repeat(times);
        };
        Iterator<String> anonymous = new Iterator<String>() {

            private boolean done;

            @Override
            public boolean hasNext() {
                return !done;
            }

            @Override
            public String next() {
                done = true;
                return supplier.get();
            }
        };
        var object = new Object() {
        };
        run.run();
        object.hashCode();
        return nested.apply(anonymous.next(), typed.apply("b", 3));
    }

    public static final Comparator<String> BY_LENGTH = (a, b) -> a.length() - b.length();

    public enum Unit {

        ONE(n -> n),

        DOZEN(n -> {
            return n * 12;
        });

        public final IntUnaryOperator factor;

        Unit(IntUnaryOperator factor) {
            this.factor = factor;
        }
    }

    public static IntSupplier lazy(int value) {
        try (AutoCloseable closed = () -> {
        }) {
            Integer.hashCode(value);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return switch (value) {
        case 1 -> () -> value;
        default -> () -> switch (value) {
        default -> value * 2;
        };
        };
    }

    public static int text() {
        int[] array = new int[] { 1, 2, 0x1F };
        Object copy = (Supplier<Object> & Serializable) () -> array;
        long[][] sized = new long[2][];
        array[0] = (int) 3.5e0;
        array[1] <<= sized.length;
        sized[1] = new long[] { array.length };
        return copy instanceof Serializable ? -(~array[0] + array[1]) : 0;
    }
}
