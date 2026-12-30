package fr.jmini.genovify.java

import fr.jmini.genovify.core.References
import kotlin.reflect.KClass

/**
 * A type of the generated code, to use in any text: `"new $ACCOUNT($id)"`. The import is added when the file is rendered, and only if the type is used.
 *
 * All the functions expecting a type accept this class, or a text with qualified names. In other texts, a type must be written with [type].
 */
public class JavaType internal constructor(
    private val text: String,
) : CharSequence by text {
    /** The type as text, with qualified names: `java.util.List<java.lang.String>`. */
    public val qualifiedName: String get() = References.plain(text)

    /** The type without type arguments and array dimensions. */
    public val raw: JavaType get() = JavaType(text.takeWhile { it != '<' && it != '[' }.removeSuffix("..."))

    /** `List` for `java.util.List<java.lang.String>`. */
    public val simpleName: String get() = raw.qualifiedName.substringAfterLast('.')

    /**
     * The type arguments: `java.lang.String` and `int[]` for `java.util.Map<java.lang.String, int[]>`. Empty if there is none.
     *
     * A wildcard is an argument: `? extends com.foo.Bar`.
     */
    public val arguments: List<JavaType> get() = typeArguments(text).map(::JavaType)

    public val array: JavaType get() = JavaType("$text[]")

    /** Adds the type arguments: `type("java.util.List").of(ACCOUNT)`. */
    public fun of(vararg arguments: CharSequence): JavaType = JavaType("$text<${arguments.joinToString { type(it) }}>")

    /** A type declared in this one: `type("java.util.Map").member("Entry")` is `java.util.Map.Entry`. */
    public fun member(name: String): JavaType = type("${raw.qualifiedName}.$name")

    override fun toString(): String = text

    override fun equals(other: Any?): Boolean = other is JavaType && other.text == text

    override fun hashCode(): Int = text.hashCode()
}

/**
 * A type written with qualified names. Accepts any type usage: `java.util.List<? extends com.foo.Bar>[]`, `java.io.IOException | com.foo.BarException`.
 *
 * A name without package is a type of the same package (`Account`, `Account.Id`), or a type parameter.
 *
 * The annotations of a type are written before its qualified name, `@com.foo.Nullable java.util.Map.Entry`. The file has them where Java expects
 * them: `Map.@Nullable Entry`.
 */
public fun type(text: CharSequence): JavaType = text as? JavaType ?: JavaType(markAnnotatedTypes(References.markNames(text.toString(), KEYWORDS)))

public fun type(type: Class<*>): JavaType = type(requireNotNull(type.canonicalName) { "No canonical name: $type" })

/** The Java type: `Int::class` is `int`, `String::class` is `java.lang.String`, `List::class` is `java.util.List`. */
public fun type(type: KClass<*>): JavaType = type(type.java)

/** A static method or field, imported with `import static`: `"${staticImport("java.util.stream.Collectors.toList")}()"`. */
public fun staticImport(qualifiedName: String): String {
    require(qualifiedName.count { it == '.' } >= 1) { "Expected the qualified name of a type and the name of a member: $qualifiedName" }
    return References.mark(STATIC_MEMBER + qualifiedName)
}

internal const val STATIC_MEMBER = "static "

/** Between the annotations of a type and the type. Not used for the annotations of a declaration, which stay before the qualified name. */
internal const val ANNOTATED_TYPE = " "

/** The values of an annotation, with their parentheses. */
private val VALUES =
    run {
        val string = """"(?:[^"\\]++|\\.)*+""""
        val nested = """\((?:[^()"]++|$string)*+\)"""
        """\((?:[^()"]++|$string|$nested)*+\)"""
    }

private val ANNOTATION_VALUES = Regex(VALUES)

/**
 * One or more annotations. The parentheses of the values can be nested once.
 *
 * The quantifiers are possessive: the others need a stack as deep as the values are long.
 */
private val ANNOTATIONS =
    run {
        val annotation = """@${References.PATTERN}(?:$VALUES)?"""
        """$annotation(?:\s+$annotation)*"""
    }

private val ANNOTATIONS_BEFORE_TYPE = Regex("""($ANNOTATIONS)\s+(?=${References.PATTERN})""")

private val ANNOTATED = Regex("($ANNOTATIONS)${References.mark(ANNOTATED_TYPE)}(${References.PATTERN})")

private fun markAnnotatedTypes(text: String) = ANNOTATIONS_BEFORE_TYPE.replace(text) { it.groupValues[1] + References.mark(ANNOTATED_TYPE) }

/** Moves the annotations of the types before the last name: `java.awt.@Nullable List`. */
internal fun placeTypeAnnotations(
    text: String,
    resolve: (String) -> String,
): String =
    ANNOTATED.replace(text) {
        val (annotations, type) = it.destructured
        val name = resolve(type)
        val simpleName = name.substringAfterLast('.')
        "${name.removeSuffix(simpleName)}$annotations $simpleName"
    }

/** The texts between the first `<` and its `>`. The annotations of a type can contain the same characters, in their parentheses. */
private fun typeArguments(text: String): List<String> {
    val arguments = mutableListOf<String>()
    var depth = 0
    var start = 0
    var position = 0
    while (position < text.length) {
        when (text[position]) {
            '(' -> {
                position = ANNOTATION_VALUES.matchAt(text, position)?.range?.last ?: position
            }

            '<' -> {
                if (depth++ == 0) start = position + 1
            }

            ',' -> {
                if (depth == 1) {
                    arguments += text.substring(start, position).trim()
                    start = position + 1
                }
            }

            '>' -> {
                if (--depth == 0) return arguments + text.substring(start, position).trim()
            }
        }
        position++
    }
    return emptyList()
}

private val KEYWORDS = setOf("boolean", "byte", "char", "short", "int", "long", "float", "double", "void", "var", "extends", "super", "final", "this")
