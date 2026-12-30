package fr.jmini.genovify.core

/**
 * References to names whose written form depends on the file: a type can need an import, or its qualified name.
 *
 * A reference is a marker in the text, delimited by characters of the Unicode private use area. It is replaced when the file is rendered, once
 * everything the file contains is known.
 *
 * The identifier of a reference is specific to the language, for example the qualified name of a Java type.
 */
public object References {
    private const val START = '\uE000'
    private const val END = '\uE001'

    /** The regular expression of a reference, without group: to find a reference with the text around it. */
    public const val PATTERN: String = "$START[^$START$END]*$END"
    private val MARKER = Regex("$START([^$START$END]*)$END")
    private val NAME = Regex("""(?<![\p{L}\p{N}_$.])[\p{L}_$][\p{L}\p{N}_$]*(\.[\p{L}_$][\p{L}\p{N}_$]*)*""")

    /** The text to write where the reference is used. */
    public fun mark(id: String): String {
        require(START !in id && END !in id) { "Already a reference: ${plain(id)}" }
        return "$START$id$END"
    }

    /** Replaces the names of the text, qualified or not, with references. What is already a reference is kept. */
    public fun markNames(
        text: String,
        keywords: Set<String>,
    ): String = mapText(text) { part -> NAME.replace(part) { if (it.value in keywords) it.value else mark(it.value) } }

    /** The identifiers used in the text, in order, with duplicates. */
    public fun find(text: String): List<String> = MARKER.findAll(text).map { it.groupValues[1] }.toList()

    /** Replaces each reference with the result of [name], called with its identifier. */
    public fun resolve(
        text: String,
        name: (String) -> String,
    ): String = MARKER.replace(text) { name(it.groupValues[1]) }

    /** The text with the identifiers instead of the markers, for messages and literals. */
    public fun plain(text: String): String = resolve(text) { it }

    /** Fails if a part of a marker is left: the text of a reference was cut before the file was rendered. */
    internal fun checkResolved(
        path: String,
        content: String,
    ) {
        val index = content.indexOfAny(charArrayOf(START, END))
        if (index < 0) return
        val number = content.substring(0, index).count { it == '\n' } + 1
        val line = content.lines()[number - 1].filter { it != START && it != END }.trim()
        throw IllegalArgumentException("Damaged reference in $path, line $number, a text with a type was cut: $line")
    }

    /** Transforms the parts of the text which are not a reference. */
    public fun mapText(
        text: String,
        transform: (String) -> String,
    ): String {
        val result = StringBuilder()
        var position = 0
        MARKER.findAll(text).forEach {
            result.append(transform(text.substring(position, it.range.first))).append(it.value)
            position = it.range.last + 1
        }
        return result.append(transform(text.substring(position))).toString()
    }
}
