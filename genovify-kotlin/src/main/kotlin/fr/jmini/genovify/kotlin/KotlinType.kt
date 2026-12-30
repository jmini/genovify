package fr.jmini.genovify.kotlin

import fr.jmini.genovify.core.References

/** A type of the generated code, to use in any text. The import is added when the file is rendered. */
public class KotlinType internal constructor(
    private val text: String,
) : CharSequence by text {
    public val nullable: KotlinType get() = KotlinType("$text?")

    public fun of(vararg arguments: CharSequence): KotlinType = KotlinType("$text<${arguments.joinToString { type(it) }}>")

    override fun toString(): String = text
}

/** A type written with qualified names: `kotlin.collections.Map<kotlin.String, com.foo.Bar?>`. */
public fun type(text: CharSequence): KotlinType = text as? KotlinType ?: KotlinType(References.markNames(text.toString(), setOf("in", "out", "suspend")))

/** A top level or extension function, which needs an import. */
public fun function(qualifiedName: String): String = References.mark(qualifiedName)

/** A Kotlin string literal. The generated text has no template: `$` is escaped. */
public fun literal(text: String): String =
    "\"" +
        References
            .plain(text)
            .map {
                when {
                    it == '\n' -> "\\n"
                    it == '\r' -> "\\r"
                    it == '\t' -> "\\t"
                    it in "\\\"$" -> "\\$it"
                    it.isISOControl() -> "\\u%04x".format(it.code)
                    else -> "$it"
                }
            }.joinToString("") + "\""

/** The packages which Kotlin imports by default, on the JVM. */
private val DEFAULT_IMPORTS =
    setOf("annotation", "collections", "comparisons", "io", "jvm", "ranges", "sequences", "text").map { "kotlin.$it" }.toSet() + "kotlin" + "java.lang"

/** Same principle as the imports of the Java DSL, with the packages which Kotlin imports by default. */
internal fun renderKotlinFile(
    packageName: String,
    declared: Set<String>,
    body: String,
): String {
    val default = DEFAULT_IMPORTS + packageName + ""
    val idBySimpleName = declared.associateBy { it.substringAfterLast('.') }.toMutableMap()
    val (withoutImport, others) = References.find(body).distinct().partition { it.substringBeforeLast('.', "") in default }
    withoutImport.forEach { idBySimpleName.putIfAbsent(it.substringAfterLast('.'), it) }
    val imports = others.filter { it !in declared && idBySimpleName.putIfAbsent(it.substringAfterLast('.'), it) in setOf(null, it) }.sorted()
    val text = References.resolve(body) { id -> id.substringAfterLast('.').let { if (idBySimpleName[it] == id) it else id } }
    return listOf("package $packageName", imports.joinToString("\n") { "import $it" }, text).filter { it.isNotEmpty() }.joinToString("\n\n") + "\n"
}
