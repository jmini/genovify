package fr.jmini.genovify.java

import fr.jmini.genovify.core.SourceFile
import fr.jmini.genovify.testing.GeneratedFiles
import java.nio.file.Path

/** The expected files are compiled by the `fixtureTest` task: a missing import is an error. */
internal val SOURCE_FOLDER: Path = Path.of("src/fixture/java")

internal fun assertUpToDate(vararg files: SourceFile) = GeneratedFiles.assertUpToDate(SOURCE_FOLDER, *files)

internal const val STRING = "java.lang.String"
internal const val OBJECT = "java.lang.Object"
internal const val OVERRIDE = "java.lang.Override"

internal val LIST = type("java.util.List")
internal val ACCOUNT = type("fixture.model.Account")
internal val NOT_FOUND = type("fixture.model.NotFoundException")

/** The statements of a method, without the class around. */
internal fun statements(
    options: JavaOptions = JavaOptions(),
    content: JavaBlock.() -> Unit,
): String {
    val file = javaClass("p", "A", options = options) { method("m") { body(content) } }.content
    return file.substringAfter("public void m() {\n").substringBeforeLast("\n    }\n}").trimIndent()
}
