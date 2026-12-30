package fr.jmini.genovify.java

import com.github.javaparser.JavaParser
import com.github.javaparser.ParserConfiguration
import com.github.javaparser.ast.Node
import com.github.javaparser.metamodel.JavaParserMetaModel
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.nio.file.Files

/**
 * JavaParser is the checklist of the Java syntax: each kind of node of its syntax tree must be in a generated file.
 *
 * When a new version of JavaParser supports a new syntax, this test fails.
 */
class JavaSyntaxTest {
    /** What the DSL does not support, with the reason. */
    private val notSupported = mapOf("UnparsableStmt" to "not Java, used by JavaParser for errors")

    /** Not in `src/fixture`, which is compiled with Java 21 and as a part of a module without name. */
    private val notCompiled =
        listOf(
            javaModuleInfo("a") {
                requires_("b")
                exports_("c")
                opens_("d")
                uses_("e.F")
                provides_("e.F", "g.H")
            },
            javaClass("p", "Unnamed") {
                method("m") {
                    parameter("value", OBJECT)
                    body {
                        switch_("value") {
                            casePattern {
                                pattern = "Point(int x, _)"
                                body { }
                            }
                            default_ { code(lambdaCall()) }
                        }
                    }
                }
            },
        )

    private fun JavaBlock.lambdaCall() = "run(${lambda("_", "_") { _, _ -> }});"

    @Test
    fun eachKindOfNodeIsGenerated() {
        val parser = JavaParser(ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25))
        val used = mutableSetOf<String>()
        val files = Files.walk(SOURCE_FOLDER).use { stream -> stream.filter { it.toString().endsWith(".java") }.toList() }
        (files.map(Files::readString) + notCompiled.map { it.content }).forEach { source ->
            val result = parser.parse(source)
            assertThat(result.problems).describedAs(source).isEmpty()
            result.commentsCollection
                .get()
                .comments
                .forEach { used += it.javaClass.simpleName }
            result.result
                .get()
                .findAll(Node::class.java)
                .forEach { used += it.javaClass.simpleName }
        }
        val all = JavaParserMetaModel.getNodeMetaModels().filter { !it.isAbstract }.map { it.typeName }
        assertThat(all - used).containsExactlyInAnyOrderElementsOf(notSupported.keys)
    }
}
