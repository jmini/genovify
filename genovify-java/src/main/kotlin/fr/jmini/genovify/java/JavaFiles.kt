package fr.jmini.genovify.java

import fr.jmini.genovify.core.References
import fr.jmini.genovify.core.SourceFile
import fr.jmini.genovify.core.blockComment
import fr.jmini.genovify.core.braces
import fr.jmini.genovify.core.words
import javax.lang.model.SourceVersion

/**
 * Generates a file with one or more types.
 *
 * @param packageName can be empty
 * @param name the name of the file, without extension
 */
public fun javaFile(
    packageName: String,
    name: String,
    options: JavaOptions = JavaOptions(),
    content: JavaFileCreator.() -> Unit,
): SourceFile {
    val file = JavaFileCreator(JavaContext(checkPackage(packageName), options)).apply(content)
    return SourceFile(javaPath(packageName, name), file.render())
}

/** Generates a file with a class. */
public fun javaClass(
    packageName: String,
    name: String,
    modifiers: Modifiers = PUBLIC,
    options: JavaOptions = JavaOptions(),
    content: ClassCreator.() -> Unit,
): SourceFile = javaFile(packageName, name, options) { class_(name, modifiers, content) }

/** Generates a file with an interface. */
public fun javaInterface(
    packageName: String,
    name: String,
    modifiers: Modifiers = PUBLIC,
    options: JavaOptions = JavaOptions(),
    content: InterfaceCreator.() -> Unit,
): SourceFile = javaFile(packageName, name, options) { interface_(name, modifiers, content) }

/** Generates a file with an enum. */
public fun javaEnum(
    packageName: String,
    name: String,
    modifiers: Modifiers = PUBLIC,
    options: JavaOptions = JavaOptions(),
    content: EnumCreator.() -> Unit,
): SourceFile = javaFile(packageName, name, options) { enum_(name, modifiers, content) }

/** Generates a file with a record (Java 16). */
public fun javaRecord(
    packageName: String,
    name: String,
    modifiers: Modifiers = PUBLIC,
    options: JavaOptions = JavaOptions(),
    content: RecordCreator.() -> Unit,
): SourceFile = javaFile(packageName, name, options) { record_(name, modifiers, content) }

/** Generates a file with an annotation type. */
public fun javaAnnotationType(
    packageName: String,
    name: String,
    modifiers: Modifiers = PUBLIC,
    options: JavaOptions = JavaOptions(),
    content: AnnotationTypeCreator.() -> Unit,
): SourceFile = javaFile(packageName, name, options) { annotationType(name, modifiers, content) }

/** Generates a `package-info.java`: the Javadoc and the annotations of a package. */
public fun javaPackageInfo(
    packageName: String,
    options: JavaOptions = JavaOptions(),
    content: PackageInfoCreator.() -> Unit,
): SourceFile {
    val context = JavaContext(checkPackage(packageName), options)
    val declaration = PackageInfoCreator().apply(content).annotations.before("package $packageName;")
    val imports = JavaImports(context, declaration)
    return SourceFile(javaPath(packageName, "package-info"), fileText(options, imports.resolve(declaration), imports.render()))
}

/** Generates a `module-info.java`. The types are written with their qualified name. */
public fun javaModuleInfo(
    name: String,
    open: Boolean = false,
    options: JavaOptions = JavaOptions(),
    content: ModuleCreator.() -> Unit,
): SourceFile {
    val module = ModuleCreator().apply(content)
    val header = module.annotations.before(words(if (open) "open" else "", "module", name))
    return SourceFile("module-info.java", fileText(options, References.plain(braces(header, module.directives.joinToString("\n")))))
}

/** The types of a file. */
public class JavaFileCreator internal constructor(
    private val context: JavaContext,
) : TypeContainer {
    private val types = mutableListOf<TypeCreator>()

    override val placement: TypePlacement =
        TypePlacement(
            context,
            TypePlacement.Kind.FILE,
            if (context.packageName.isEmpty()) "" else context.packageName + ".",
            scope = null,
        ) { types += it() }

    /**
     * Prevents imports with this simple name, because it designates a type the generator does not see: a type of the same package with the name of
     * a type of `java.lang`, a member type inherited from a super type, a type written in free text.
     */
    public fun reserve(simpleName: String) {
        context.reserved += simpleName
    }

    internal fun render(): String {
        val contents = types.map { Triple(it.name, it.header(), it.body()) }
        val imports = JavaImports(context, contents.joinToString("") { it.second + it.third })
        val declarations = contents.map { (name, header, body) -> "${imports.resolve(header)} ${imports.resolve(body, name)}" }
        val packageLine = if (context.packageName.isEmpty()) "" else "package ${context.packageName};"
        return fileText(context.options, packageLine, imports.render(), *declarations.toTypedArray())
    }
}

public class PackageInfoCreator internal constructor(
    internal val annotations: Annotations = Annotations(),
) : Documented by annotations

/** The directives of a module, in the order of the calls. */
public class ModuleCreator internal constructor(
    internal val annotations: Annotations = Annotations(),
) : Documented by annotations {
    internal val directives = mutableListOf<String>()

    /**
     * @param transitive whether the modules which require this one can use it too
     * @param static whether it is only needed to compile
     */
    public fun requires_(
        module: String,
        transitive: Boolean = false,
        static: Boolean = false,
    ) {
        directives += "${words("requires", if (transitive) "transitive" else "", if (static) "static" else "", module)};"
    }

    /** @param to the modules which can use the package, by default all */
    public fun exports_(
        packageName: String,
        vararg to: String,
    ): Unit = directive("exports $packageName", "to", to)

    /** @param to the modules which can use reflection on the package, by default all */
    public fun opens_(
        packageName: String,
        vararg to: String,
    ): Unit = directive("opens $packageName", "to", to)

    public fun uses_(service: CharSequence): Unit = directive("uses ${type(service)}")

    public fun provides_(
        service: CharSequence,
        vararg with: CharSequence,
    ): Unit = directive("provides ${type(service)}", "with", with)

    private fun directive(
        start: String,
        keyword: String = "",
        names: Array<out CharSequence> = emptyArray(),
    ) {
        directives += if (names.isEmpty()) "$start;" else "$start $keyword ${names.joinToString { type(it) }};"
    }
}

private fun fileText(
    options: JavaOptions,
    vararg parts: String,
) = (options.fileComment?.let { blockComment(it, start = "/*") + "\n" } ?: "") + parts.filter { it.isNotEmpty() }.joinToString("\n\n") + "\n"

private fun javaPath(
    packageName: String,
    name: String,
) = (if (packageName.isEmpty()) "" else packageName.replace('.', '/') + "/") + "$name.java"

private fun checkPackage(name: String): String {
    require(name.isEmpty() || SourceVersion.isName(name)) { "Not a valid package name: $name" }
    return name
}
