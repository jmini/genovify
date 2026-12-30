package fr.jmini.genovify.typescript

import fr.jmini.genovify.core.chain
import fr.jmini.genovify.testing.GeneratedFiles
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalStateException
import org.junit.jupiter.api.Test
import java.nio.file.Path

/** The expected files are compiled by the `fixtureTest` task. */
class TypeScriptFileTest {
    @Test
    fun accounts() =
        GeneratedFiles.assertFolderUpToDate(
            Path.of("src/fixture/typescript"),
            "account",
            listOf(
                // tag::typescript[]
                typeScriptFile("account/model/account.ts") {
                    val tag = type_("Tag", "'new' | 'old'")
                    interface_("Account") {
                        property("id", "string")
                        property("tags", "$tag[]", optional = true)
                    }
                },
                typeScriptFile("account/account-service.ts") {
                    val account = symbol("/account/model/account", "Account")
                    class_("AccountService") {
                        val accounts = field("accounts", "Map<string, $account>", value = "new Map()", modifiers = "private readonly")
                        method("load", returns = account) {
                            val id = parameter("id", "string")
                            body {
                                val found = const_("account", "this.$accounts.get($id)")
                                if_("$found === undefined") { throw_("Error", "${literal("Not found: ")} + $id") }
                                return_(found)
                            }
                        }
                    }
                    // end::typescript[]
                    interface_("Listener") { method("changed") { parameter("account", account) } }
                    val limit = const_("LIMIT", 2, type = "number")
                    function_("describe", returns = "string") {
                        val accounts = parameter("accounts", "$account[]")
                        body {
                            val count = let_("count", 0)
                            val outer = label("outer")
                            forOf("account", accounts, label = outer) { account ->
                                forOf("tag", "$account.tags ?? []") { tag ->
                                    if_("$tag === ${literal("old")}") { continue_(outer) }
                                }
                                code("$count++;")
                            }
                            if_("$count > $limit") { return_(literal("it's \"many\"")) } else_ {
                                return_(chain(accounts, "filter(${arrow("account") { return_("$it.tags !== undefined") }})", "map(${arrowOf("account") { "$it.id" }})", "join()"))
                            }
                        }
                    }
                },
            ),
        )

    @Test
    fun cache() =
        GeneratedFiles.assertFolderUpToDate(
            Path.of("src/fixture/typescript"),
            "cache",
            listOf(
                // tag::typescript-generics[]
                typeScriptFile("cache/cache.ts") {
                    val source = interface_("Source") { method("load", returns = "Promise<${typeParameter("T")}>") { parameter("key", "string") } }
                    val sized = interface_("Sized") { property("size", "number") }
                    interface_("Clearable", extends = listOf(sized)) { method("clear") }
                    val cacheError = class_("CacheError", extends = "Error") { }
                    class_("Cache", extends = "Map<string, T>") {
                        val t = typeParameter("T", extends = "object")
                        val requested = field("requested", "string[]", value = "[]")
                        constructor {
                            parameter("source", "$source<$t>", modifiers = "private readonly")
                            body { code("super();") }
                        }
                        method("find", returns = "Promise<$t>", modifiers = "async") {
                            val key = parameter("key", "string")
                            body {
                                try_ {
                                    val value = const_("value", "this.get($key) ?? (await this.source.load($key))")
                                    code("this.set($key, $value);")
                                    return_(value)
                                }.catch_("error") { error ->
                                    throw_(cacheError, "String($error)")
                                }.finally_ { code("this.$requested.push($key);") }
                            }
                        }
                    }
                    // end::typescript-generics[]
                    function_("first", returns = "Promise<T | undefined>", modifiers = "export async") {
                        val t = typeParameter("T")
                        val items = parameter("items", "Promise<$t[]>")
                        body { return_("(await $items)[0]") }
                    }
                },
            ),
        )

    /** The type parameter would hide the import. */
    @Test
    fun importWithTheNameOfATypeParameter() {
        val file = typeScriptFile("a.ts") { interface_("A") { property("x", "${typeParameter("T")} | ${symbol("/b", "T")}") } }
        assertThat(file.content).isEqualTo("import { T as T2 } from './b';\n\nexport interface A<T> {\n    x: T | T2;\n}\n")
    }

    @Test
    fun tryStatement() {
        fun file(content: TypeScriptBlock.() -> Unit) = typeScriptFile("a.ts") { function_("a") { body(content) } }
        assertThatIllegalStateException().isThrownBy { file { try_ { } } }.withMessage("try_ needs a catch_ or a finally_")
        assertThatIllegalStateException().isThrownBy { file { try_ { }.catch_("a") { }.catch_("b") { } } }.withMessage("This try statement already has a catch")
    }

    @Test
    fun imports() {
        val file =
            typeScriptFile("a/b/file.ts") {
                const_("x", listOf(symbol("rxjs", "of"), symbol("/a/b/other", "of"), symbol("/a/c/d", "E"), symbol("/z", "x"), symbol("rxjs", "map"), symbol("/a/b/file", "x")).joinToString(prefix = "[", postfix = "]"))
            }
        assertThat(file.content).isEqualTo(
            """
            import { map, of } from 'rxjs';
            import { of as of2 } from './other';
            import { E } from '../c/d';
            import { x as x2 } from '../../z';

            export const x = [of, of2, E, x2, map, x];
            """.trimIndent() + "\n",
        )
    }
}
