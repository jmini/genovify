package fixture.guide;

public interface Named {

    String name();

    default String displayName() {
        return name().toUpperCase();
    }

    record Anonymous(String name) implements Named {
    }

    static Named unknown() {
        return new Anonymous("?");
    }
}
