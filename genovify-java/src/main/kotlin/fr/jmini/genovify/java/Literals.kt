package fr.jmini.genovify.java

import fr.jmini.genovify.core.INDENT
import fr.jmini.genovify.core.References
import fr.jmini.genovify.core.indented

/** A Java literal: string, character, number, boolean, `null`, enum constant or class. */
public fun literal(value: Any?): String =
    when (value) {
        null -> "null"
        is CharSequence -> "\"" + References.plain(value.toString()).map { escape(it, '"') }.joinToString("") + "\""
        is Char -> "'${escape(value, '\'')}'"
        is Boolean, is Int -> "$value"
        is Long -> "${value}L"
        is Byte -> "(byte) $value"
        is Short -> "(short) $value"
        is Float -> if (value.isFinite()) "${value}f" else "Float.${notFinite(value.toDouble())}"
        is Double -> if (value.isFinite()) "$value" else "Double.${notFinite(value)}"
        is Enum<*> -> "${type(value.declaringJavaClass)}.${value.name}"
        is Class<*> -> "${type(value)}.class"
        else -> throw IllegalArgumentException("No literal for ${value.javaClass.name}: $value")
    }

/** A text block (Java 15), on several lines. The value is exactly [text], whatever the indentation of the block. */
public fun textBlock(text: String): String {
    val lines =
        References.plain(text).split("\n").map { line ->
            val escaped = line.map { if (it == '"') "\"" else escape(it, '"') }.joinToString("").replace("\"\"\"", "\"\"\\\"")
            // Trailing spaces would be removed by the compiler
            if (escaped.endsWith(" ")) escaped.dropLast(1) + "\\s" else escaped
        }
    // The delimiter has its own line: it sets the indentation. Without new line at the end of the text, the last one is escaped.
    val body = if (lines.last().isEmpty() && lines.size > 1) lines.dropLast(1).joinToString("\n") else lines.joinToString("\n") + "\\"
    return "\"\"\"\n" + "$body\n\"\"\"".indented(2 * INDENT)
}

/** An array initializer, or the value of an annotation: `{ a, b }`. */
public fun array(values: Iterable<Any?>): String = values.joinToString(prefix = "{ ", postfix = " }").let { if (it == "{  }") "{}" else it }

/** Like [array], with one value per line. */
public fun arrayLines(values: Iterable<Any?>): String = values.joinToString(",").let { if (it.isEmpty()) "{}" else values.joinToString(",\n", "{\n", "\n}") { value -> "$value".indented(2 * INDENT) } }

/** The arguments of a call, with one per line: `"$LIST.of(${argumentLines(values)})"`. */
public fun argumentLines(values: Iterable<Any?>): String = values.joinToString(",") { "\n" + "$it".indented(2 * INDENT) }

private fun notFinite(value: Double) =
    when {
        value.isNaN() -> "NaN"
        value > 0 -> "POSITIVE_INFINITY"
        else -> "NEGATIVE_INFINITY"
    }

private fun escape(
    char: Char,
    quote: Char,
): String =
    when {
        char == quote || char == '\\' -> "\\$char"
        char == '\n' -> "\\n"
        char == '\r' -> "\\r"
        char == '\t' -> "\\t"
        char == '\b' -> "\\b"
        char == '\u000C' -> "\\f"
        char.isISOControl() || char == '\u2028' || char == '\u2029' || (char.isSurrogate() && quote == '\'') -> "\\u%04x".format(char.code)
        else -> char.toString()
    }
