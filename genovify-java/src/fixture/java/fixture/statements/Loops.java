package fixture.statements;

import java.util.ArrayList;
import java.util.List;

public class Loops {

    public static List<Integer> primes(int max) {
        List<Integer> result = new ArrayList<>();
        next: for (int i = 2; i <= max; i++) {
            for (int prime : result) {
                if (i % prime == 0) {
                    continue next;
                }
            }
            result.add(i);
        }
        return result;
    }

    public static int collatz(int start) {
        int steps = 0;
        while (start != 1) {
            start = start % 2 == 0 ? start / 2 : 3 * start + 1;
            steps++;
        }
        return steps;
    }

    public static int others() {
        int count = 0;
        do {
            count++;
        } while (count < 3);
        for (int i = 0, j = 10; i < j; i++, j--) {
            count += j - i;
        }
        while (count++ < 30);
        end: {
            for (;;) {
                if (count > 40) {
                    break end;
                }
                count++;
            }
        }
        {
            int temporary = count;
        }
        {
            final int temporary;
        }
        return count;
    }
}
