package fr.jmini.genovify.java

import fr.jmini.genovify.core.chain
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.junit.jupiter.api.Test

/** The expressions which declare a name or open a block, and the literals. */
class ExpressionsTest {
    private val pkg = "fixture.expressions"

    @Test
    fun lambdas() {
        assertUpToDate(
            javaClass(pkg, "Lambdas") {
                val optional = type("java.util.Optional")
                method("tags", returns = LIST.of(STRING), modifiers = PUBLIC + STATIC) {
                    val accounts = parameter("accounts", "java.util.Collection<? extends $ACCOUNT>")
                    val ignored = parameter("ignored", "java.util.Set<$STRING>")
                    body {
                        return_(
                            chain(
                                accounts,
                                "stream()",
                                "flatMap(${lambdaOf("account") { "$it.tags().stream()" }})",
                                "filter(${lambdaOf("tag") { "!$ignored.contains($it)" }})",
                                "map(${lambda("tag") { tag ->
                                    val line = localVar("line", STRING, "${literal("#")} + $tag")
                                    return_("$line.trim()")
                                }})",
                                "sorted(${type("java.util.Comparator")}.<${type(STRING)}>naturalOrder().reversed())",
                                "map(${type(STRING)}::toUpperCase)",
                                "collect(${staticImport("java.util.stream.Collectors.toList")}())",
                            ),
                        )
                    }
                }
                method("all", returns = STRING, modifiers = PUBLIC + STATIC) {
                    body {
                        val run = localVar("run", "java.lang.Runnable", lambda { })
                        val supplier = localVar("supplier", "java.util.function.Supplier<$STRING>", lambdaOf { literal("a") })
                        val add = localVar("add", "java.util.function.BinaryOperator<$STRING>", lambdaOf("x", "y") { x, y -> "$x + $y" })
                        val nested =
                            localVar(
                                "nested",
                                "java.util.function.BinaryOperator<$STRING>",
                                lambda("x", "y") { x, y ->
                                    return_("$optional.of($x).map(${lambdaOf("z") { "$add.apply($it, $y)" }}).get()")
                                },
                            )
                        val typed =
                            localVar(
                                "typed",
                                "java.util.function.BiFunction<$STRING, java.lang.Integer, $STRING>",
                                typedLambda {
                                    val text = parameter("text", STRING, final = true)
                                    val times = parameter("times", "java.lang.Integer")
                                    body { return_("$text.repeat($times)") }
                                },
                            )
                        val anonymous =
                            localVar(
                                "anonymous",
                                "java.util.Iterator<$STRING>",
                                anonymousClass("java.util.Iterator<$STRING>") {
                                    val done = field("done", "boolean")
                                    method("hasNext", returns = "boolean") {
                                        annotation(OVERRIDE)
                                        body { return_("!$done") }
                                    }
                                    method("next", returns = STRING) {
                                        annotation(OVERRIDE)
                                        body {
                                            code("$done = true;")
                                            return_("$supplier.get()")
                                        }
                                    }
                                },
                            )
                        val instance = localVar("object", "var", anonymousClass(OBJECT) { })
                        code("$run.run();")
                        code("$instance.hashCode();")
                        return_("$nested.apply($anonymous.next(), $typed.apply(${literal("b")}, 3))")
                    }
                }
                // Expressions outside of a block
                field("BY_LENGTH", "java.util.Comparator<$STRING>", lambdaOf("a", "b") { a, b -> "$a.length() - $b.length()" }, modifiers = PUBLIC + STATIC + FINAL)
                enum_("Unit") {
                    val factor = field("factor", "java.util.function.IntUnaryOperator", modifiers = PUBLIC + FINAL)
                    constant("ONE", lambdaOf("n") { it })
                    constant("DOZEN", lambda("n") { n -> return_("$n * 12") })
                    constructor {
                        val value = parameter("factor", "java.util.function.IntUnaryOperator")
                        body { code("this.$factor = $value;") }
                    }
                }
                method("lazy", returns = "java.util.function.IntSupplier", modifiers = PUBLIC + STATIC) {
                    val value = parameter("value", "int")
                    body {
                        tryWith {
                            resource("closed", "java.lang.AutoCloseable", lambda { })
                            body { code("${type("java.lang.Integer")}.hashCode($value);") }
                        }.catch_("e", "java.lang.Exception") { e -> throw_("java.lang.IllegalStateException", e) }
                        return_(
                            switchOf(value) {
                                caseOf(1, value = lambdaOf { value })
                                defaultOf(lambdaOf { switchOf(value) { defaultOf("$value * 2") } })
                            },
                        )
                    }
                }
                // The expressions without name or block are text: nothing is needed in the DSL
                method("text", returns = "int", modifiers = PUBLIC + STATIC) {
                    body {
                        val array = localVar("array", "int[]", "new int[] { 1, 2, 0x1F }")
                        val copy = localVar("copy", OBJECT, "(${type("java.util.function.Supplier<$OBJECT> & java.io.Serializable")}) () -> $array")
                        val sized = localVar("sized", "long[][]", "new long[2][]")
                        code("$array[0] = (int) 3.5e0;")
                        code("$array[1] <<= $sized.length;")
                        code("$sized[1] = new long[] { $array.length };")
                        return_("$copy instanceof ${type("java.io.Serializable")} ? -(~$array[0] + $array[1]) : 0")
                    }
                }
            },
        )
    }

    @Test
    fun literals() {
        assertUpToDate(
            javaClass(pkg, "Literals") {
                fun constant(
                    name: String,
                    type: String,
                    content: String,
                ) = field(name, type, content, modifiers = PUBLIC + STATIC + FINAL)
                constant("STRINGS", "$STRING[]", arrayLines(LiteralValues.TEXTS.map(::literal)))
                constant("TEXT_BLOCKS", "$STRING[]", arrayLines(LiteralValues.TEXTS.map(::textBlock)))
                LiteralValues.OTHERS.forEach { (name, list) -> constant(name, "$OBJECT[]", array(list.map(::literal))) }
                constant("NOTHING", "$OBJECT[]", array(emptyList()))
            },
        )
    }

    @Test
    fun calls() {
        assertUpToDate(
            javaClass(pkg, "Calls") {
                method("lines", returns = LIST.of(STRING), modifiers = PUBLIC + STATIC) {
                    body {
                        val empty = localVar("empty", LIST.of(STRING), "$LIST.of(${argumentLines(emptyList())})")
                        return_("$empty.isEmpty() ? $LIST.of(${argumentLines(listOf(literal("a"), "${type(STRING)}.join(${argumentLines(listOf(literal("-"), literal("b"), literal("c")))})"))}) : $empty")
                    }
                }
            },
        )
    }

    @Test
    fun plainTextInJavadoc() {
        assertThat(javadocText("A List<String> & more, a@b.c")).isEqualTo("A List&lt;String&gt; &amp; more, a@b.c")
        assertThat(javadocText("Ask\n\n  @someone, or {@link X}\n@param")).isEqualTo("Ask\n\n  &#64;someone, or {&#64;link X}\n&#64;param")
    }

    @Test
    fun literalOfATypeHasNoImport() {
        assertThat(literal("Unexpected ${type("java.util.List")}")).isEqualTo("\"Unexpected java.util.List\"")
        assertThatIllegalArgumentException().isThrownBy { literal(listOf(1)) }
    }
}
