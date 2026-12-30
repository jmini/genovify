package fixture

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path

/** Compiles the generated files, with the option `strict`. */
class GeneratedCodeTest {
    private val folder = Path.of("src/fixture/typescript")

    private val files =
        Files.walk(folder).use { stream ->
            stream.filter { it.toString().endsWith(".ts") }.toList().associate { "/" + folder.relativize(it).joinToString("/") to Files.readString(it) }
        }

    @Test
    fun compiles() {
        assertThat(files).isNotEmpty()
        TypeScriptCompiler().use { assertThat(it.check(files)).isEmpty() }
    }

    /** Otherwise a compiler which checks nothing would not be noticed. */
    @Test
    fun errorsAreFound() {
        val path = "/account/account-service.ts"
        val withoutImport =
            files
                .getValue(path)
                .lines()
                .filterNot { it.startsWith("import ") }
                .joinToString("\n")
        TypeScriptCompiler().use {
            assertThat(it.check(files + (path to withoutImport))).isNotEmpty().allSatisfy { error -> assertThat(error).startsWith("$path:").endsWith("Cannot find name 'Account'.") }
            assertThat(it.check(mapOf("/a.ts" to "const a: number = 'a';"))).containsExactly("/a.ts:1 Type 'string' is not assignable to type 'number'.")
            assertThat(it.check(mapOf("/a.ts" to "const a = ;"))).containsExactly("/a.ts:1 Expression expected.")
        }
    }
}
