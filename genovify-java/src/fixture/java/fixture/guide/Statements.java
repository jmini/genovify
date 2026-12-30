package fixture.guide;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.util.List;

public class Statements {

    public static int statements(List<Object> values) throws IOException {
        int total = 0;
        if (values == null) {
            return -1;
        } else if (values.size() == 1) {
            total += 1;
        } else if (values.size() == 2) {
            total += 2;
        } else {
            total++;
        }
        if (values.get(0) instanceof String text) {
            total += text.length();
        }
        outer: for (Object value : values) {
            for (int i = 0; i < 10; i++) {
                if (value.equals(i)) {
                    continue outer;
                }
            }
        }
        while (total > 100) {
            total--;
        }
        try (Reader reader = new StringReader("a")) {
            total += reader.read();
        } catch (IOException | IllegalStateException e) {
            throw new RuntimeException(e);
        }
        return switch (total % 3) {
        case 0 -> total;
        case 1 -> {
            int half = total / 2;
            yield half;
        }
        default -> -1;
        };
    }
}
