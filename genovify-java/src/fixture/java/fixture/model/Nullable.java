package fixture.model;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

/** Only allowed on a type, as the one of JSpecify. */
@Target(ElementType.TYPE_USE)
public @interface Nullable {
}
