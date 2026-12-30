package fixture.declarations;

import java.util.Map;

public record Pair<A, B>(@Deprecated A first, B second) {

    static {
    }

    public Pair(Map.Entry<A, B> both) {
        this(both.getKey(), both.getValue());
    }
}
