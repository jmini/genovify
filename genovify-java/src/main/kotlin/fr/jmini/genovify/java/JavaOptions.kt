package fr.jmini.genovify.java

/**
 * The style of a generated file.
 *
 * @property finalVariables whether the parameters and local variables are declared `final` by default
 * @property importGroups prefixes of the groups of imports, separated by an empty line. The other imports come last.
 * @property staticImportsFirst whether the group of the static imports is before or after the others
 * @property fileComment a comment at the start of the file, such as a license
 */
public data class JavaOptions(
    val finalVariables: Boolean = false,
    val importGroups: List<String> = listOf("java.", "javax.", "org.", "com."),
    val staticImportsFirst: Boolean = true,
    val fileComment: String? = null,
)
