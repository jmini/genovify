package fixture.model;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String id) {
        super("Not found: " + id);
    }
}
