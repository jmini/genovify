package fr.jmini.genovify.java

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

/** The mistakes in a generator which are detected when it runs. */
class ErrorsTest {
    private fun block(
        message: String,
        content: JavaBlock.() -> Unit,
    ) = type(message) {
        method("m") {
            parameter("a", "int")
            body(content)
        }
    }

    private fun type(
        message: String,
        content: ClassCreator.() -> Unit,
    ): DynamicTest =
        dynamicTest(message) {
            assertThatThrownBy { javaClass("p", "A", content = content) }.hasMessage(message)
        }

    @TestFactory
    fun namesInScope() =
        listOf<JavaBlock.() -> Unit>(
            { localVar("a", "int") },
            { binding("a", "int") },
            { if_("true") { localVar("a", "int") } },
            { if_("true") { } else_ { localVar("a", "int") } },
            { ifInstanceOf("x", "X", "a") { } },
            { for_("a", "int", 0, { "" }, { "" }) { } },
            { forEach("a", "int", "values") { } },
            { code(lambda("a") { }) },
            { code(lambda("x", "a") { _, _ -> }) },
            { code(lambdaOf("a") { it }) },
            { code(typedLambda { parameter("a", "int") }) },
            { try_ { }.catch_("a", "E") { } },
            { tryWith { resource("a", "R", "r()") } },
            { switch_("x") { caseType("X", "a") { } } },
            { switch_("x") { casePattern { binding("a", "int") } } },
            { switch_("x") { default_ { localVar("a", "int") } } },
            { code(anonymousClass("X") { method("m") { parameter("a", "int") } }) },
            { class_("X") { constructor { parameter("a", "int") } } },
        ).mapIndexed { index, content ->
            dynamicTest("$index") {
                assertThatThrownBy {
                    javaClass("p", "A") {
                        method("m") {
                            parameter("a", "int")
                            body(content)
                        }
                    }
                }.hasMessage("Name already in scope: a")
            }
        }

    @TestFactory
    fun blocks() =
        listOf(
            block("try_ needs a catch_ or a finally_") { try_ { } },
            block("This try statement already has a finally") { try_ { }.apply { finally_ { } }.catch_("e", "E") { } },
            block("Code was added since this statement, it can not be continued with: finally") {
                val t = try_ { }
                code("x;")
                t.finally_ { }
            },
            block("tryWith has no resource") { tryWith { body { } } },
            block("tryWith has no body") { tryWith { resource("r", "R", "r()") } },
            block("lambdaOf expects an expression, use lambda for statements: x;") {
                code(
                    lambdaOf {
                        code("x;")
                        ""
                    },
                )
            },
            block("The lambda has no body") { code(typedLambda { }) },
            block("Only a block is possible in a switch without arrows") { switch_("x", arrows = false) { caseOf("1", value = 2) } },
            block("case_ needs a label") { switch_("x") { case_ { } } },
            block("Statement added to a block while a nested block is open, use the functions of the nested block: x.List;") {
                code(anonymousClass("X") { this@block.code("${type("x.List")};") })
            },
            block("The type of x is not known") { code(lambdaOf("x") { it.type }) },
            block("Not a valid Java name: class") { localVar("class", "int") },
        )

    @TestFactory
    fun types() =
        listOf(
            type("Not a valid Java name: a-b") { field("a-b", "int") },
            type("Not a valid Java name: 1a") { method("1a") { body { } } },
            type("Name already in scope: a") {
                field("a", "int")
                field("a", "long")
            },
            type("Name already in scope: a") {
                method("m") {
                    parameter("a", "int")
                    parameter("a", "long")
                }
            },
            type("Type already declared: p.A.B") {
                class_("B")
                interface_("B")
            },
            type("Method m has no body") { method("m") { } },
            type("Method m can not have a body with the modifiers 'abstract'") { method("m", modifiers = ABSTRACT) { body { } } },
            type("Method m has no body") { interface_("I") { method("m", modifiers = DEFAULT) { } } },
            type("Method m can not have a body with the modifiers ''") { interface_("I") { method("m") { body { } } } },
            type("The constructor of A has no body") { constructor { } },
            type("The body must be the last call") {
                method("m") {
                    body { }
                    parameter("a", "int")
                }
            },
            type("The body must be the last call") {
                method("m") {
                    body { }
                    body { }
                }
            },
            type("The receiver must be the first parameter") {
                method("m") {
                    parameter("a", "int")
                    receiver("A")
                }
            },
            type("Class A already extends p.B") {
                extends_("p.B")
                extends_("p.C")
            },
            type("Javadoc already set") {
                javadoc("a")
                javadoc("b")
            },
        )

    @Test
    fun invalidPackage() {
        assertThatThrownBy { javaClass("a.class", "A") { } }.hasMessage("Not a valid package name: a.class")
    }

    @Test
    fun typeOfAVariableNumberOfArguments() {
        val file =
            javaClass("p", "A") {
                method("m") {
                    val values = parameter("values", "a.B...")
                    body { localVar("copy", values.type, values) }
                }
            }
        assertThat(file.content).contains("m(B... values)", "B[] copy = values;")
    }

    @Test
    fun namesOfOtherBlocksAreFree() {
        assertThat(
            statements {
                if_("x") { localVar("b", "int") }
                forEach("b", "int", "y") { }
                val tmp = localVar(uniqueName("b"), "int", 1)
                localVar(uniqueName("b"), "int", tmp)
                code(lambda("_") { } + ";")
                code(lambda("_") { } + ";")
            },
        ).contains("int b2 = b;").contains("int b = 1;")
    }

    @Test
    fun damagedReference() {
        val account = type("com.foo.Account")
        assertThatThrownBy { javaClass("p", "A") { method("m") { body { code("$account x;".take(9)) } } } }
            .hasMessage("Damaged reference in p/A.java, line 6, a text with a type was cut: com.foo.")
    }
}
