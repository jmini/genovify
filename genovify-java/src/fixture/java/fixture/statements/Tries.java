package fixture.statements;

import java.io.Closeable;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

public class Tries {

    public static final List<String> LOG = new ArrayList<>();

    public static void resources(boolean fail, Closeable given) throws IOException {
        try (given;
                Closeable first = () -> LOG.add("first");
                Closeable second = () -> first.close()) {
            if (fail) {
                throw new UncheckedIOException(new IOException("failed"));
            }
            LOG.add("body");
        } catch (final UncheckedIOException | IllegalStateException e) {
            LOG.add(e.getMessage());
        } catch (RuntimeException e) {
            throw e;
        } finally {
            LOG.add("finally");
        }
        try (Closeable only = () -> LOG.add("only")) {
        }
    }

    public static int others(Object lock, Object value) {
        assert lock != null;
        assert lock != null : "No lock";
        synchronized (lock) {
            LOG.add("locked");
        }
        if (value instanceof String text) {
            return text.length();
        } else if (value == null) {
            return -1;
        }
        if (!(value instanceof Number number)) {
            return 0;
        }
        return number.intValue();
    }

    public static String localTypes() {
        enum Level {

            LOW;
        }
        interface Named {

            String name();
        }
        record Item(String name, Level level) implements Named {
        }
        class Holder {

            private Item content = new Item("local", Level.LOW);

            Item content() {
                return content;
            }
        }
        return new Holder().content().name();
    }
}
