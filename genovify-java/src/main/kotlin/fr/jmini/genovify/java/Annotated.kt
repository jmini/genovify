package fr.jmini.genovify.java

import fr.jmini.genovify.core.GenovifyDsl
import fr.jmini.genovify.core.blockComment
import fr.jmini.genovify.core.freeText

/** A declaration which can be annotated. The order of the calls does not matter: the annotations are always written first. */
@GenovifyDsl
public interface Annotated {
    /** An annotation in Java syntax, without `@`: see [annotationOf] for the values. */
    public fun annotation(type: CharSequence)

    /** @param value text, or a list of texts */
    public fun annotation(
        type: CharSequence,
        value: Any,
    )

    public fun annotation(
        type: CharSequence,
        first: Pair<String, Any>,
        vararg others: Pair<String, Any>,
    )
}

/** A declaration which can be annotated and have a Javadoc comment. */
@GenovifyDsl
public interface Documented : Annotated {
    /** The content of the Javadoc comment, one or more lines. It is HTML: use [javadocText] for a text which comes from somewhere else. */
    public fun javadoc(text: String)

    /** A Javadoc comment in Markdown (Java 23): one `///` for each line. */
    public fun markdownJavadoc(text: String)
}

/**
 * A plain text, for example the description of an element in a schema, as content of [Documented.javadoc].
 * What Javadoc would read as HTML or as a tag is escaped: `<`, `>`, `&`, and `@` at the start of a line or after `{`.
 *
 * The tags are added to the result: `"${javadocText(description)}\n\n@param $id ${javadocText(idDescription)}"`.
 */
public fun javadocText(text: String): String =
    text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace(TAG) { it.groupValues[1] + "&#64;" }

private val TAG = Regex("""(^\s*|\{)@""", RegexOption.MULTILINE)

/** The text of an annotation, for example to nest it in another one: `@Type`. */
public fun annotationOf(type: CharSequence): String = "@${type(type)}"

/** `@Type(value)`. The value is text, or a list of texts. */
public fun annotationOf(
    type: CharSequence,
    value: Any,
): String = "@${type(type)}(${annotationValue(value)})"

/** `@Type(name = value, ...)`. Each value is text, or a list of texts. */
public fun annotationOf(
    type: CharSequence,
    first: Pair<String, Any>,
    vararg others: Pair<String, Any>,
): String = "@${type(type)}(${(listOf(first) + others).joinToString { (name, value) -> "$name = ${annotationValue(value)}" }})"

private fun annotationValue(value: Any): Any = if (value is Iterable<*>) array(value) else value

internal class Annotations : Documented {
    private val annotations = mutableListOf<String>()
    private var javadoc: String? = null

    override fun annotation(type: CharSequence) {
        annotations += annotationOf(type)
    }

    override fun annotation(
        type: CharSequence,
        value: Any,
    ) {
        annotations += annotationOf(type, value)
    }

    override fun annotation(
        type: CharSequence,
        first: Pair<String, Any>,
        vararg others: Pair<String, Any>,
    ) {
        annotations += annotationOf(type, first, *others)
    }

    override fun javadoc(text: String) = setJavadoc(blockComment(text))

    override fun markdownJavadoc(text: String) = setJavadoc(freeText(text).lines().joinToString("\n") { "/// $it".trimEnd() })

    private fun setJavadoc(comment: String) {
        check(javadoc == null) { "Javadoc already set" }
        javadoc = comment
    }

    /** The Javadoc and the annotations, on their own lines before the declaration. */
    fun before(declaration: String): String = (listOfNotNull(javadoc) + annotations + declaration).joinToString("\n")

    /** The annotations on the same line. */
    fun inline(): String = annotations.joinToString(" ")
}

/** The annotations of a parameter or a local variable. */
public class VariableCreator internal constructor(
    internal val annotations: Annotations = Annotations(),
) : Annotated by annotations

/** The annotations and the Javadoc of a field, or of an element of an annotation type. */
public class FieldCreator internal constructor(
    internal val annotations: Annotations = Annotations(),
) : Documented by annotations
