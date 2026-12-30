package fixture.guide;

import java.util.function.Function;

/**
 * Contains a value.
 */
public final class Box<T extends Comparable<T>> implements Comparable<Box<T>> {

    private final T value;

    public Box(T value) {
        this.value = value;
    }

    @Override
    public int compareTo(Box<T> other) {
        return value.compareTo(other.value);
    }

    public static <A extends Comparable<A>, B extends Comparable<B>> Box<B> map(Box<A> box, Function<A, B> function) {
        return new Box<>(function.apply(box.value));
    }
}
