/*
 * A license,
 * on two lines.
 */
package fixture.declarations;

import java.io.Closeable;
import java.io.IOException;
import java.io.Serializable;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.RandomAccess;
import java.util.concurrent.TimeoutException;

/**
 * Stores items.
 *
 * @param <T> type of the items *&#47;
 * @see Map
 */
@SuppressWarnings({ "unused", "serial" })
@Info(name = "repository", links = { @Info.Link("a"), @Info.Link("b") })
public abstract class Repository<T extends Comparable<? super T> & Serializable, K> extends AbstractList<T> implements RandomAccess, Closeable {

    private static final List<String> NAMES = new ArrayList<>();

    protected final List<T> items;

    /**
     * Not used.
     */
    @Deprecated
    volatile int size;

    private int[][] matrix = { { 1, 2 }, { 3 } };

    static {
        NAMES.add("first");
    }

    {
        matrix[0][0]++;
    }

    /**
     * Creates a repository.
     */
    @SafeVarargs
    public Repository(T... values) {
        this(List.of(values));
    }

    protected Repository(Collection<? extends T> values) throws IllegalStateException {
        super();
        this.items = List.copyOf(values);
    }

    public abstract <R extends T> Optional<R> find(@Info(name = "key") K key, final Class<R> type) throws IOException, TimeoutException;

    private static native long nativeCall();

    @Override
    public T get(Repository<T, K> this, int index) {
        return items.get(index);
    }

    @Override
    public int size() {
        return items.size();
    }

    @Override
    public String toString() {
        return super.toString();
    }

    @Override
    public synchronized void close() {
    }

    // Free text
    int free() {
        return 1;
    }

    // The end
}
