package example

import fr.jmini.genovify.testing.GeneratedFiles
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path

class GenerateCurrencyTest {
    @Test
    fun currency() {
        val rows = Files.readAllLines(Path.of("currencies.csv")).drop(1).map { it.split(",") }
        GeneratedFiles.assertUpToDate(Path.of("src/main/java"), currencyFile(rows))
    }
}
