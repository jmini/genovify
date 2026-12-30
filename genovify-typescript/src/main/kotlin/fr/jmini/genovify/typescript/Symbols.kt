package fr.jmini.genovify.typescript

import fr.jmini.genovify.core.References

/**
 * A name exported by a module, to use in any text. The import is added when the file is rendered.
 *
 * @param module a package (`rxjs`), or a file of the source folder: its path without extension after `/`, as `/model/account`
 */
public fun symbol(
    module: String,
    name: String,
): String = References.mark("$module#$name")

/** A TypeScript string literal, with simple quotes. */
public fun literal(text: String): String =
    "'" +
        References
            .plain(text)
            .map {
                when {
                    it == '\n' -> "\\n"
                    it == '\r' -> "\\r"
                    it == '\t' -> "\\t"
                    it in "\\'" -> "\\$it"
                    it.isISOControl() || it == '\u2028' || it == '\u2029' -> "\\u%04x".format(it.code)
                    else -> "$it"
                }
            }.joinToString("") + "'"

/** Two symbols with the same name: the second one is imported with an alias. */
internal fun renderTypeScriptFile(
    path: String,
    declared: Set<String>,
    body: String,
): String {
    val module = "/" + path.removeSuffix(".ts")
    val used = declared.toMutableSet()
    val names =
        References.find(body).distinct().associateWith { id ->
            val name = id.substringAfter('#')
            if (id.substringBefore('#') == module) {
                name
            } else {
                generateSequence(1) { it + 1 }.map { if (it == 1) name else "$name$it" }.first { used.add(it) }
            }
        }
    val imports =
        names
            .filterKeys { it.substringBefore('#') != module }
            .entries
            .groupBy({ it.key.substringBefore('#') }) { (id, name) -> id.substringAfter('#').let { if (it == name) it else "$it as $name" } }
            .toSortedMap(compareBy<String> { it.startsWith("/") }.thenBy { it })
            .map { (from, symbols) -> "import { ${symbols.sorted().joinToString()} } from '${if (from.startsWith("/")) relative(module, from) else from}';" }
    return listOf(imports.joinToString("\n"), References.resolve(body, names::getValue)).filter { it.isNotEmpty() }.joinToString("\n\n") + "\n"
}

private fun relative(
    from: String,
    to: String,
): String {
    val source = from.split("/").dropLast(1)
    val target = to.split("/")
    val common = source.zip(target.dropLast(1)).takeWhile { (a, b) -> a == b }.size
    val up = source.size - common
    return ((if (up == 0) listOf(".") else List(up) { ".." }) + target.drop(common)).joinToString("/")
}
