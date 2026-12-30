package fr.jmini.genovify.java

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Every statement. The generated code is executed by `GeneratedCodeTest`. */
class StatementsTest {
    private val pkg = "fixture.statements"

    @Test
    fun loops() {
        assertUpToDate(
            javaClass(pkg, "Loops") {
                method("primes", returns = LIST.of("java.lang.Integer"), modifiers = PUBLIC + STATIC) {
                    val max = parameter("max", "int")
                    body {
                        val result = localVar("result", LIST.of("java.lang.Integer"), "new ${type("java.util.ArrayList")}<>()")
                        val next = label("next")
                        for_("i", "int", 2, { "$it <= $max" }, { "$it++" }, label = next) { i ->
                            forEach("prime", "int", result) { prime ->
                                if_("$i % $prime == 0") { continue_(next) }
                            }
                            code("$result.add($i);")
                        }
                        return_(result)
                    }
                }
                method("collatz", returns = "int", modifiers = PUBLIC + STATIC) {
                    val start = parameter("start", "int")
                    body {
                        val steps = localVar("steps", "int", 0)
                        while_("$start != 1") {
                            code("$start = $start % 2 == 0 ? $start / 2 : 3 * $start + 1;")
                            code("$steps++;")
                        }
                        return_(steps)
                    }
                }
                method("others", returns = "int", modifiers = PUBLIC + STATIC) {
                    body {
                        val count = localVar("count", "int", 0)
                        doWhile("$count < 3") { code("$count++;") }
                        for_("int i = 0, j = 10; i < j; i++, j--") {
                            val i = binding("i", "int")
                            val j = binding("j", "int")
                            code("$count += $j - $i;")
                        }
                        code("while ($count++ < 30);")
                        val end = label("end")
                        block_(label = end) {
                            for_(";;") {
                                if_("$count > 40") { break_(end) }
                                code("$count++;")
                            }
                        }
                        block_ { localVar("temporary", "int", count) }
                        block_ { localVar("temporary", "int", final = true) }
                        return_(count)
                    }
                }
            },
        )
    }

    @Test
    fun switches() {
        val point = type("$pkg.Switches.Point")
        assertUpToDate(
            javaClass(pkg, "Switches") {
                record_("Point") {
                    component("x", "int")
                    component("y", "int")
                }
                method("old", returns = STRING, modifiers = PUBLIC + STATIC) {
                    val value = parameter("value", "int")
                    body {
                        val result = localVar("result", STRING, literal(""))
                        switch_(value, arrows = false) {
                            case_(1) { code("$result += ${literal("one ")};") }
                            case_(2, 3) {
                                code("$result += ${literal("few")};")
                                break_()
                            }
                            default_ { code("$result = ${literal("many")};") }
                        }
                        return_(result)
                    }
                }
                method("arrows", returns = "int", modifiers = PUBLIC + STATIC) {
                    val day = parameter("day", "java.time.DayOfWeek")
                    body {
                        switch_(day) {
                            case_("SATURDAY", "SUNDAY") { return_(0) }
                            default_ { }
                        }
                        return_(
                            switchOf(day) {
                                caseOf("MONDAY", "FRIDAY", value = 6)
                                case_("TUESDAY") {
                                    val hours = localVar("hours", "int", 4)
                                    yield_("$hours * 2")
                                }
                                defaultOf(8)
                            },
                        )
                    }
                }
                method("patterns", returns = STRING, modifiers = PUBLIC + STATIC) {
                    val value = parameter("value", OBJECT)
                    body {
                        return_(
                            switchOf(value) {
                                caseType(STRING, "text", guard = { "$it.isEmpty()" }) { yield_(literal("empty")) }
                                caseType(STRING, "text") { text -> yield_(text) }
                                casePattern {
                                    val x = binding("x", "int")
                                    val y = binding("y", "int")
                                    pattern = "$point(int $x, int $y)"
                                    guard = "$x == $y"
                                    body { yield_("${literal("diagonal ")} + $x") }
                                }
                                caseOf("null, default", value = literal("other"))
                            },
                        )
                    }
                }
            },
        )
    }

    @Test
    fun tries() {
        assertUpToDate(
            javaClass(pkg, "Tries") {
                val log = field("LOG", LIST.of(STRING), "new ${type("java.util.ArrayList")}<>()", modifiers = PUBLIC + STATIC + FINAL)

                fun log(text: String) = "$log.add(${literal(text)})"

                method("resources", modifiers = PUBLIC + STATIC) {
                    val fail = parameter("fail", "boolean")
                    val given = parameter("given", "java.io.Closeable")
                    throws_("java.io.IOException")
                    body {
                        tryWith {
                            resource(given)
                            val first = resource("first", "java.io.Closeable", lambdaOf { log("first") })
                            resource("second", "java.io.Closeable", lambdaOf { "$first.close()" })
                            body {
                                if_(fail) { throw_("java.io.UncheckedIOException", "new ${type("java.io.IOException")}(${literal("failed")})") }
                                code("${log("body")};")
                            }
                        }.catch_("e", "java.io.UncheckedIOException | java.lang.IllegalStateException", final = true) { e ->
                            code("$log.add($e.getMessage());")
                        }.catch_("e", "java.lang.RuntimeException") { e ->
                            throw_(e)
                        }.finally_ {
                            code("${log("finally")};")
                        }
                        tryWith {
                            resource("only", "java.io.Closeable", lambdaOf { log("only") })
                            body { }
                        }
                    }
                }
                method("others", returns = "int", modifiers = PUBLIC + STATIC) {
                    val lock = parameter("lock", OBJECT)
                    val value = parameter("value", OBJECT)
                    body {
                        assert_("$lock != null")
                        assert_("$lock != null", message = literal("No lock"))
                        synchronized_(lock) { code("${log("locked")};") }
                        ifInstanceOf(value, STRING, "text") { text -> return_("$text.length()") }
                            .elseIf("$value == null") { return_(-1) }
                        val number = binding("number", "java.lang.Number")
                        if_("!($value instanceof ${type("java.lang.Number")} $number)") { return_(0) }
                        return_("$number.intValue()")
                    }
                }
                method("localTypes", returns = STRING, modifiers = PUBLIC + STATIC) {
                    body {
                        val level = enum_("Level") { constant("LOW") }
                        val named = interface_("Named") { method("name", returns = STRING) { } }
                        val item =
                            record_("Item") {
                                component("name", STRING)
                                component("level", level)
                                implements_(named)
                            }
                        val holder =
                            class_("Holder") {
                                val content = field("content", item, value = "new $item(${literal("local")}, $level.LOW)")
                                method("content", returns = item, modifiers = PACKAGE_PRIVATE) { body { return_(content) } }
                            }
                        return_("new $holder().content().name()")
                    }
                }
            },
        )
    }

    @Test
    fun finalVariables() {
        assertThat(
            statements(JavaOptions(finalVariables = true)) {
                val a = localVar("a", "int", 1)
                localVar("b", "int", a, final = false)
                forEach("c", "int", "values()") { }
            },
        ).isEqualTo("final int a = 1;\nint b = a;\nfor (final int c : values()) {\n}")
    }
}
