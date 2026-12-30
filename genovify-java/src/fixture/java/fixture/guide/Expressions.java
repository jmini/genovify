package fixture.guide;

import static java.util.stream.Collectors.toList;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

import fixture.model.Account;

public class Expressions {

    public static List<String> expressions(List<Account> accounts) {
        List<String> ids = accounts.stream()
                .map(Account::id)
                .filter(id -> !id.isEmpty())
                .map(id -> {
                    String trimmed = id.trim();
                    return trimmed + "!";
                })
                .collect(toList());
        ids.sort(new Comparator<String>() {

            @Override
            public int compare(String a, String b) {
                return b.compareTo(a);
            }
        });
        String quoted = "C:\\temp \"x\"";
        long big = 10000000000L;
        TimeUnit unit = TimeUnit.DAYS;
        int[] primes = { 2, 3, 5 };
        String query = """
                SELECT *
                FROM account
                """;
        List<String> units = List.of(
                "day",
                "hour");
        List<String> upperCase = units.stream()
                .map(String::toUpperCase)
                .toList();
        // Free text, for what the DSL does not have
        ids.removeIf(
                String::isBlank);
        return ids;
    }
}
