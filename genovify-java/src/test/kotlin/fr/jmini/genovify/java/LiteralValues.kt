package fr.jmini.genovify.java

import java.util.concurrent.TimeUnit

/** Values which are written as literals. `GeneratedCodeTest` reads them from the compiled class and expects the same values. */
object LiteralValues {
    val TEXTS =
        listOf(
            "",
            "plain",
            "\"quoted\" 'single'",
            "C:\\new\\users",
            "line\nother\r\n\ttab\b\u000C\u0000\u0085\u2028",
            "é € 𝄞",
            "ends with a new line\n",
            "\n",
            "\n\n first",
            "  indented\n    more  \n\nspaces at the end  ",
            "\"\"\"triple\"\"\"\"",
            "\\u0041 \\",
            "a\"",
        )

    val OTHERS =
        mapOf(
            "CHARS" to listOf('a', '\'', '"', '\\', '\n', '\u0000', '€'),
            "INTS" to listOf(0, -1, Int.MIN_VALUE),
            "LONGS" to listOf(1L, Long.MIN_VALUE),
            "BYTES" to listOf<Byte>(-1),
            "SHORTS" to listOf<Short>(300),
            "BOOLEANS" to listOf(true, false),
            "FLOATS" to listOf(1.5f, Float.MIN_VALUE, Float.NaN, Float.NEGATIVE_INFINITY),
            "DOUBLES" to listOf(0.1, 1e300, Double.POSITIVE_INFINITY, Double.NaN),
            "OTHERS" to listOf(null, TimeUnit.DAYS, Map.Entry::class.java, Int::class.java, Array<String>::class.java),
        )
}
