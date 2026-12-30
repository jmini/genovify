package fr.jmini.genovify.kotlin

import fr.jmini.genovify.core.INDENT
import fr.jmini.genovify.core.chain
import fr.jmini.genovify.testing.GeneratedFiles
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalStateException
import org.junit.jupiter.api.Test
import java.nio.file.Path

private val STRING = type("kotlin.String")
private val LIST = type("kotlin.collections.List")

class KotlinFileTest {
    // tag::kotlin[]

    @Test
    fun accounts() =
        GeneratedFiles.assertUpToDate(
            Path.of("src/fixture/kotlin"),
            kotlinFile("fixture", "Accounts") {
                val account =
                    class_("Account", modifiers = "data") {
                        kdoc("An account.")
                        constructorVal("id", STRING)
                        constructorVal("tags", LIST.of(STRING), default = "emptyList()")
                    }
                val service =
                    interface_("AccountService", modifiers = "fun") {
                        function_("read", returns = account.nullable) { parameter("id", STRING) }
                    }
                function_("load", returns = account, receiver = service) {
                    val id = parameter("id", STRING)
                    body {
                        val found = val_("account", "read($id)")
                        if_("$found == null") { throw_("java.util.NoSuchElementException", id) }
                        return_(found)
                    }
                }
                // end::kotlin[]
                val none = object_("Limits") { val_("MAX", "kotlin.Int", 3, modifiers = "const") }
                function_("describe", returns = STRING) {
                    val accounts = parameter("accounts", LIST.of(account), default = "emptyList()")
                    body {
                        val count = var_("count", 0)
                        val outer = label("outer")
                        for_("account", accounts, label = outer) { item ->
                            for_("tag", "$item.tags") { tag ->
                                if_("$tag.isEmpty()") { continue_(outer) }
                                if_("$count >= $none.MAX") { break_(outer) }
                            }
                            code("$count++")
                        }
                        val ids = chain(accounts, "map(${lambdaOf("it") { "$it.id" }})", "joinToString()", indent = INDENT)
                        return_(
                            whenOf(count) {
                                caseOf(0, 1, value = literal("few \$"))
                                case_("in 2..3") {
                                    val time = val_("time", "${type("java.time.Duration")}.ofDays(1)", type = "java.time.Duration")
                                    code("$time.toString()")
                                }
                                elseOf(ids)
                            },
                        )
                    }
                }
                function_("conflict", returns = "other.Account?") { bodyOf { "null" } }
            },
        )

    @Test
    fun cache() =
        GeneratedFiles.assertUpToDate(
            Path.of("src/fixture/kotlin"),
            kotlinFile("fixture", "Cache") {
                // tag::kotlin-generics[]
                class_("Cache") {
                    kdoc("Keeps the values.")
                    annotation("kotlin.Suppress", literal("unused"), literal("MemberVisibilityCanBePrivate"))
                    val k = typeParameter("K", "kotlin.Any")
                    val v = typeParameter("V", modifiers = "out")
                    val load = constructorVal("load", "($k) -> $v", modifiers = "private")
                    val errors = val_("errors", value = "mutableListOf<${type("kotlin.String")}>()") { annotation("get:kotlin.jvm.JvmName", literal("errors")) }
                    function_("find", returns = v.nullable) {
                        annotation("kotlin.jvm.Synchronized")
                        val key = parameter("key", k)
                        body {
                            try_ { return_("$load($key)") }
                                .catch_("e", "java.io.IOException") { e -> code("$errors += $e.toString()") }
                                .catch_("e", "kotlin.IllegalStateException") { e -> throw_("java.lang.IllegalArgumentException", e) }
                                .finally_ { if_("$errors.size > 1") { code("$errors.removeFirst()") } }
                            return_("null")
                        }
                    }
                }
                // end::kotlin-generics[]
                function_("second", returns = "T", receiver = LIST.of("T"), modifiers = "inline") {
                    typeParameter("T", "kotlin.Any", modifiers = "reified")
                    parameter("ignored", STRING, default = literal("")) { annotation("kotlin.Suppress", literal("UNUSED_PARAMETER")) }
                    bodyOf { "this[1]" }
                }
                function_("single") {
                    val a = parameter("a", STRING) { annotation("kotlin.Suppress") }
                    bodyOf { a }
                }
                function_("plain") {
                    val a = parameter("a", STRING) { annotation("kotlin.Suppress") }
                    parameter("b", STRING)
                    bodyOf { a }
                }
                class_("Named") {
                    constructorVal("first", STRING) { annotation("field:kotlin.jvm.Transient") }
                    constructorVal("second", STRING)
                }
            },
        )

    @Test
    fun incompleteTry() {
        assertThatIllegalStateException()
            .isThrownBy { kotlinFile("p", "A") { function_("a") { body { try_ { } } } } }
            .withMessage("try_ needs a catch_ or a finally_")
    }

    @Test
    fun imports() {
        val file =
            kotlinFile("p", "A") {
                function_("a") { bodyOf { "${function("kotlin.math.max")}(1, ${type("a.List")}(), ${type("kotlin.collections.List")}, ${type("b.C")}, ${type("d.C")})" } }
            }
        assertThat(file.content).isEqualTo("package p\n\nimport b.C\nimport kotlin.math.max\n\nfun a() = max(1, a.List(), List, C, d.C)\n")
    }
}
