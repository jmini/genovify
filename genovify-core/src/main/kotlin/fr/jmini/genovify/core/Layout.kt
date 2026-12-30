package fr.jmini.genovify.core

public const val INDENT: Int = 4

/** Indents each line. Unlike [prependIndent], leaves the empty lines empty. */
public fun String.indented(size: Int = INDENT): String = lines().joinToString("\n") { if (it.isBlank()) "" else " ".repeat(size) + it }

/** `header { .. }`, with the body on its own lines. */
public fun braces(
    header: String,
    body: String,
): String {
    val start = if (header.isEmpty()) "{" else "$header {"
    return if (body.isEmpty()) "$start\n}" else "$start\n${body.indented()}\n}"
}

/** One call per line: the head, then `.call` for each of the calls. The indentation is the usual one for Java, use [INDENT] for Kotlin. */
public fun chain(
    head: Any,
    vararg calls: Any,
    indent: Int = 2 * INDENT,
): String = "$head" + calls.joinToString("") { "\n" + ".$it".indented(indent) }

/** Joins the parts which are not empty with a space, for example the modifiers and the name of a declaration. */
public fun words(vararg parts: Any?): String = parts.mapNotNull { it?.toString() }.filter { it.isNotEmpty() }.joinToString(" ")

/** Free text written in a raw string: if it starts with a new line, removes the common indentation and the first and last lines. */
public fun freeText(text: String): String = if (text.startsWith("\n")) text.trimIndent() else text

/** A block comment starting with [start]: one ` * ` line for each line of the text. The end of comment sequence is escaped. */
public fun blockComment(
    text: String,
    start: String = "/**",
): String = "$start\n" + freeText(text).replace("*/", "*&#47;").lines().joinToString("") { " * $it".trimEnd() + "\n" } + " */"
