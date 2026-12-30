package fr.jmini.genovify.core

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.assertj.core.api.Assertions.assertThatIllegalStateException
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class CoreTest {
    /** The smallest language: what a new language gets from the core. */
    private class TestBlock(
        scope: Scope = Scope(),
    ) : BlockCreator<TestBlock>(scope, ";") {
        override fun newBlock(scope: Scope) = TestBlock(scope)

        fun variable(name: String): Name {
            scope.declare(name)
            return Name(name)
        }

        fun lambda(content: TestBlock.() -> Unit) = braces("() ->", nested(content = content))
    }

    private fun block(content: TestBlock.() -> Unit) = TestBlock().apply(content).render()

    @Test
    fun statements() {
        assertThat(
            block {
                val loop = label("loop")
                while_("a", label = loop) {
                    if_("b") { break_(loop) }.elseIf("c") { continue_(loop) } else_ { continue_() }
                    blankLine()
                    comment("two\n\nlines")
                }
                doWhile("d") { }
                code(
                    """
                x();
                  y();
            """,
                )
                return_()
            },
        ).isEqualTo(
            """
            loop: while (a) {
                if (b) {
                    break loop;
                } else if (c) {
                    continue loop;
                } else {
                    continue;
                }

                // two
                //
                // lines
            }
            do {
            } while (d);
            x();
              y();
            return;
            """.trimIndent(),
        )
    }

    @Test
    fun ifMustBeTheLastStatement() {
        assertThatIllegalStateException()
            .isThrownBy {
                block {
                    val cases = if_("a") { }
                    code("b")
                    cases.else_ { }
                }
            }.withMessageStartingWith("Code was added since this statement")
        assertThatIllegalStateException()
            .isThrownBy {
                block {
                    val cases = if_("a") { }
                    cases.else_ { }
                    cases.elseIf("b") { }
                }
            }.withMessage("This if statement already has an else")
    }

    @Test
    fun outerBlockIsClosedWhileANestedBlockIsOpen() {
        assertThatIllegalStateException()
            .isThrownBy { block { if_("a") { this@block.code("b") } } }
            .withMessageStartingWith("Statement added to a block while a nested block is open")
            .withMessageEndingWith(": b")
        assertThat(block { code("run(${lambda { code(lambda { }) }});") }).isEqualTo("run(() -> {\n    () -> {\n    }\n});")
    }

    @Test
    fun scopes() {
        val scope = Scope()
        scope.declare("a")
        val child = scope.child()
        assertThatIllegalStateException().isThrownBy { child.declare("a") }.withMessage("Name already in scope: a")
        child.declare("b")
        scope.child().declare("b")
        assertThat(child.unique("c")).isEqualTo("c")
        assertThat(child.unique("a")).isEqualTo("a2")
        child.declare("a2")
        assertThat(child.unique("a")).isEqualTo("a3")
        assertThat(scope.unique("a")).isEqualTo("a2")
    }

    @Test
    fun references() {
        val text = "new ${References.mark("a.B")}(${References.mark("c.D")})"
        assertThat(References.find(text)).containsExactly("a.B", "c.D")
        assertThat(References.resolve(text) { it.substringAfter('.') }).isEqualTo("new B(D)")
        assertThat(References.plain(text)).isEqualTo("new a.B(c.D)")
        assertThat(References.plain(References.mapText(text) { it.uppercase() })).isEqualTo("NEW a.B(c.D)")
        assertThatIllegalArgumentException().isThrownBy { References.mark(text) }
        assertThat(References.find(References.markNames("a.B<? extends ${References.mark("c.D")}.E, F[]>", setOf("extends")))).containsExactly("a.B", "c.D", "F")
    }

    @Test
    fun layout() {
        assertThat("a\n\nb".indented()).isEqualTo("    a\n\n    b")
        assertThat(braces("x", "")).isEqualTo("x {\n}")
        assertThat(chain("a", "b()", "c()")).isEqualTo("a\n        .b()\n        .c()")
        assertThat(words("a", "", null, "b")).isEqualTo("a b")
        assertThat(blockComment("a\n\nb */")).isEqualTo("/**\n * a\n *\n * b *&#47;\n */")
    }

    @Test
    fun writesOnlyWhatChanged(
        @TempDir folder: Path,
    ) {
        val file = SourceFile("a/b/C.txt", "one")
        assertThat(file.writeTo(folder)).isTrue()
        assertThat(folder.resolve("a/b/C.txt")).hasContent("one")
        assertThat(file.writeTo(folder)).isFalse()
        assertThat(SourceFile("a/b/C.txt", "two").writeTo(folder)).isTrue()
        assertThat(Files.readString(folder.resolve("a/b/C.txt"))).isEqualTo("two")
    }

    @Test
    fun damagedReference() {
        val reference = References.mark("com.foo.Bar")
        listOf(reference.dropLast(1) to "com.foo.Bar", reference.drop(5) to "foo.Bar").forEach { (cut, shown) ->
            assertThatThrownBy { SourceFile("p/A.java", "class A {\n    $cut x;\n}\n") }
                .hasMessage("Damaged reference in p/A.java, line 2, a text with a type was cut: $shown x;")
        }
        assertThat(SourceFile("p/A.java", References.plain(reference)).content).isEqualTo("com.foo.Bar")
    }
}
