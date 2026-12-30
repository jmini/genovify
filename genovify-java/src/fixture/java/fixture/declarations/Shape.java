package fixture.declarations;

import static java.lang.Math.PI;

import java.util.function.DoubleSupplier;

public sealed interface Shape extends DoubleSupplier permits Shape.Circle, Shape.Square, Shape.Empty {

    double EPSILON = 0.001;

    double area();

    default boolean isSmall() {
        return area() < EPSILON;
    }

    static Shape unit() {
        return new Circle(1);
    }

    @Override
    default double getAsDouble() {
        return area();
    }

    /**
     * A circle.
     */
    record Circle(double radius) implements Shape {

        public Circle {
            if (radius < 0) {
                throw new IllegalArgumentException("Negative radius: " + radius);
            }
        }

        @Override
        public double area() {
            return PI * radius * radius;
        }
    }

    non-sealed class Square implements Shape {

        protected double side;

        @Override
        public double area() {
            return side * side;
        }
    }

    enum Empty implements Shape {

        EMPTY;

        @Override
        public double area() {
            return 0;
        }
    }
}
