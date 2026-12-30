package fixture.statements;

import java.time.DayOfWeek;

public class Switches {

    public record Point(int x, int y) {
    }

    public static String old(int value) {
        String result = "";
        switch (value) {
        case 1: {
            result += "one ";
        }
        case 2:
        case 3: {
            result += "few";
            break;
        }
        default: {
            result = "many";
        }
        }
        return result;
    }

    public static int arrows(DayOfWeek day) {
        switch (day) {
        case SATURDAY, SUNDAY -> {
            return 0;
        }
        default -> {
        }
        }
        return switch (day) {
        case MONDAY, FRIDAY -> 6;
        case TUESDAY -> {
            int hours = 4;
            yield hours * 2;
        }
        default -> 8;
        };
    }

    public static String patterns(Object value) {
        return switch (value) {
        case String text when text.isEmpty() -> {
            yield "empty";
        }
        case String text -> {
            yield text;
        }
        case Point(int x, int y) when x == y -> {
            yield "diagonal " + x;
        }
        case null, default -> "other";
        };
    }
}
