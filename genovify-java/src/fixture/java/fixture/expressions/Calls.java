package fixture.expressions;

import java.util.List;

public class Calls {

    public static List<String> lines() {
        List<String> empty = List.of();
        return empty.isEmpty() ? List.of(
                "a",
                String.join(
                        "-",
                        "b",
                        "c")) : empty;
    }
}
