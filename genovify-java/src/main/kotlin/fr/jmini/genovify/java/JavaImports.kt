package fr.jmini.genovify.java

import fr.jmini.genovify.core.References

/**
 * Decides how each type is written: with its simple name, imported if needed, or with its qualified name if the simple name designates another type.
 *
 * The simple names are given in this order: types declared in the file, names written without package, types of the same package,
 * types of `java.lang`, then the others in the order of their first usage.
 *
 * A member type is written with the type which contains it, `Map.Entry`: only the top level type is imported.
 */
internal class JavaImports(
    private val context: JavaContext,
    text: String,
) {
    private val idBySimpleName = mutableMapOf<String, String>()
    private val imports = sortedSetOf<String>()
    private val staticImports = mutableMapOf<String, String>()

    init {
        (context.memberTypes + context.localTypes).forEach(::take)
        context.reserved.forEach(::take)

        val used = References.find(text).toSet() - ANNOTATED_TYPE
        val (static, types) = used.partition { it.startsWith(STATIC_MEMBER) }
        static.map { it.removePrefix(STATIC_MEMBER) }.filter { it.memberName() !in context.names }.forEach { staticImports.putIfAbsent(it.memberName(), it) }
        val typesOfMembers = static.map { it.removePrefix(STATIC_MEMBER) }.filter { staticImports[it.memberName()] != it }.map { it.substringBeforeLast('.') }

        val (relative, ids) = (types + typesOfMembers).partition { isRelative(it) }
        relative.map { it.substringBefore('.') }.forEach(::take)
        val topLevel = ids.filter { !isDeclared(it) }.map { it.topLevelType() }
        topLevel.filter { '.' !in it }.forEach(::take)
        topLevel.filter { it.packageName() == context.packageName }.forEach(::take)
        topLevel.filter { it.packageName() == "java.lang" }.forEach(::take)
        topLevel.filter { it.packageName() !in setOf("", "java.lang", context.packageName) }.forEach { if (take(it)) imports += it }
    }

    /** @param typeAround the simple name of the top level type whose body contains the text, `null` outside of a body */
    fun resolve(
        text: String,
        typeAround: String? = null,
    ): String {
        val names = { part: String ->
            References.resolve(part) { id ->
                if (id.startsWith(STATIC_MEMBER)) memberName(id.removePrefix(STATIC_MEMBER), typeAround) else typeName(id, typeAround)
            }
        }
        return names(placeTypeAnnotations(text, names))
    }

    fun render(): String {
        val groups = context.options.importGroups
        val static = staticImports.values.sorted().joinToString("\n") { "import $STATIC_MEMBER$it;" }
        val types =
            imports
                .groupBy { name -> groups.indexOfFirst { name.startsWith(it) }.let { if (it < 0) groups.size else it } }
                .toSortedMap()
                .values
                .joinToString("\n\n") { group -> group.joinToString("\n") { "import $it;" } }
        return (if (context.options.staticImportsFirst) listOf(static, types) else listOf(types, static)).filter { it.isNotEmpty() }.joinToString("\n\n")
    }

    private fun memberName(
        member: String,
        typeAround: String?,
    ): String = if (staticImports[member.memberName()] == member) member.memberName() else "${typeName(member.substringBeforeLast('.'), typeAround)}.${member.memberName()}"

    private fun typeName(
        id: String,
        typeAround: String?,
    ): String =
        when {
            id in context.localTypes -> {
                id
            }

            id in context.memberTypes -> {
                val path = if (context.packageName.isEmpty()) id else id.removePrefix(context.packageName + ".")
                val names = path.split(".")
                // Inside the body of a type, its member types are visible with their simple name
                val visible = names.size > 1 && names[0] == typeAround && idBySimpleName[names[1]]?.endsWith("${names[0]}.${names[1]}") == true
                if (visible) names.drop(1).joinToString(".") else path
            }

            isRelative(id) -> {
                id
            }

            else -> {
                val topLevel = id.topLevelType()
                if (idBySimpleName[topLevel.simpleName()] == topLevel) topLevel.simpleName() + id.removePrefix(topLevel) else id
            }
        }

    /** `java.util.Map` for `java.util.Map.Entry`: the names of types start with an upper case, those of packages do not. */
    private fun String.topLevelType(): String {
        val names = split('.')
        val nested = names.takeLastWhile { it[0].isUpperCase() }.size - 1
        return if (nested > 0) names.dropLast(nested).joinToString(".") else this
    }

    /** A member type written without package, as `Map.Entry`: recognized by the upper case of the first name. */
    private fun isRelative(id: String) = '.' in id && id[0].isUpperCase() && !isDeclared(id)

    private fun isDeclared(id: String) = id in context.memberTypes || id in context.localTypes

    private fun take(id: String): Boolean = idBySimpleName.putIfAbsent(id.simpleName(), id).let { it == null || it == id }

    private fun String.simpleName() = substringAfterLast('.')

    private fun String.memberName() = substringAfterLast('.')

    private fun String.packageName() = substringBeforeLast('.', "")
}
