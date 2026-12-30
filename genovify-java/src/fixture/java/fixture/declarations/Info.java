package fixture.declarations;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

@Retention(RUNTIME)
@Target({ TYPE, PARAMETER, METHOD, FIELD })
public @interface Info {

    String NONE = "";

    @interface Link {

        String value();
    }

    /**
     * The name.
     */
    String name();

    String description() default NONE;

    Link[] links() default {};
}
