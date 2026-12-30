package fixture.guide;

public enum Level {

    /**
     * The default.
     */
    LOW(1),

    HIGH(2);

    private final int code;

    Level(int code) {
        this.code = code;
    }

    public int code() {
        return code;
    }
}
