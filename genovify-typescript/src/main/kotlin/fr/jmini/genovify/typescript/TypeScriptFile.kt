package fr.jmini.genovify.typescript

import fr.jmini.genovify.core.GenovifyDsl
import fr.jmini.genovify.core.Name
import fr.jmini.genovify.core.Scope
import fr.jmini.genovify.core.SourceFile
import fr.jmini.genovify.core.blockComment
import fr.jmini.genovify.core.braces
import fr.jmini.genovify.core.freeText
import fr.jmini.genovify.core.words

/**
 * Generates a TypeScript file. Proof of concept.
 *
 * @param path relative to the source folder, with the extension
 */
public fun typeScriptFile(
    path: String,
    content: TypeScriptFileCreator.() -> Unit,
): SourceFile {
    val file = TypeScriptFileCreator(path).apply(content)
    return SourceFile(path, renderTypeScriptFile(path, file.declared + file.typeParameters, file.declarations.joinToString("\n\n")))
}

@GenovifyDsl
public class TypeScriptFileCreator internal constructor(
    private val path: String,
) {
    internal val declarations = mutableListOf<String>()
    internal val declared = mutableSetOf<String>()

    /** An import with the name of a type parameter would be hidden: it gets an alias. */
    internal val typeParameters = mutableSetOf<String>()

    public fun interface_(
        name: String,
        modifiers: String = "export",
        extends: List<String> = emptyList(),
        content: InterfaceCreator.() -> Unit,
    ): String {
        val creator = InterfaceCreator(typeParameters).apply(content)
        code(braces(words(modifiers, "interface", name + creator.renderTypeParameters(), clause("extends", extends)), creator.members.joinToString("\n")))
        return declare(name)
    }

    public fun class_(
        name: String,
        modifiers: String = "export",
        extends: String? = null,
        implements: List<String> = emptyList(),
        content: ClassCreator.() -> Unit,
    ): String {
        val creator = ClassCreator(typeParameters).apply(content)
        val superTypes = words(clause("extends", listOfNotNull(extends)), clause("implements", implements))
        code(braces(words(modifiers, "class", name + creator.renderTypeParameters(), superTypes), creator.members.joinToString("\n\n")))
        return declare(name)
    }

    /** `type name = value;` */
    public fun type_(
        name: String,
        value: String,
        modifiers: String = "export",
    ): String {
        code("${words(modifiers, "type", name)} = $value;")
        return declare(name)
    }

    public fun const_(
        name: String,
        value: Any,
        type: String? = null,
        modifiers: String = "export",
    ): Name {
        code("${words(modifiers, "const", name + typeSuffix(type))} = $value;")
        declare(name)
        return Name(name)
    }

    public fun function_(
        name: String,
        returns: String? = null,
        modifiers: String = "export",
        content: FunctionCreator.() -> Unit,
    ) {
        code(FunctionCreator(typeParameters).apply(content).render(words(modifiers, "function", name), returns))
        declare(name)
    }

    public fun doc(text: String): Unit = code(blockComment(text))

    public fun code(text: String) {
        declarations += freeText(text)
    }

    private fun clause(
        keyword: String,
        types: List<String>,
    ) = if (types.isEmpty()) "" else "$keyword ${types.joinToString()}"

    private fun declare(name: String): String {
        check(declared.add(name)) { "Already declared: $name" }
        return symbol("/" + path.removeSuffix(".ts"), name)
    }
}

/** A declaration which can have type parameters. */
@GenovifyDsl
public abstract class GenericCreator internal constructor(
    internal val namesOfFile: MutableSet<String>,
) {
    private val typeParameters = mutableListOf<String>()

    /** Declares a type parameter: `typeParameter("T", "object")` for `<T extends object>`. */
    public fun typeParameter(
        name: String,
        extends: String? = null,
    ): String {
        namesOfFile += name
        typeParameters += if (extends == null) name else "$name extends $extends"
        return name
    }

    internal fun renderTypeParameters() = if (typeParameters.isEmpty()) "" else typeParameters.joinToString(", ", "<", ">")
}

public class InterfaceCreator internal constructor(
    namesOfFile: MutableSet<String>,
) : GenericCreator(namesOfFile) {
    internal val members = mutableListOf<String>()

    public fun property(
        name: String,
        type: String,
        optional: Boolean = false,
    ) {
        members += "$name${if (optional) "?" else ""}: $type;"
    }

    public fun method(
        name: String,
        returns: String = "void",
        content: FunctionCreator.() -> Unit = {},
    ) {
        val method = FunctionCreator(namesOfFile).apply(content)
        members += "$name${method.renderTypeParameters()}(${method.parameters.joinToString()}): $returns;"
    }
}

public class ClassCreator internal constructor(
    namesOfFile: MutableSet<String>,
) : GenericCreator(namesOfFile) {
    internal val members = mutableListOf<String>()
    private val fields = Scope()

    public fun field(
        name: String,
        type: String,
        value: Any? = null,
        modifiers: String = "private",
    ): Name {
        fields.declare(name)
        members += words(modifiers, "$name: $type", value?.let { "= $it" }) + ";"
        return Name(name)
    }

    /** A parameter with a modifier, as `private readonly name`, declares a field. */
    public fun constructor(content: FunctionCreator.() -> Unit) {
        members += FunctionCreator(namesOfFile).apply(content).render("constructor", null)
    }

    public fun method(
        name: String,
        returns: String = "void",
        modifiers: String = "",
        content: FunctionCreator.() -> Unit,
    ) {
        members += FunctionCreator(namesOfFile).apply(content).render(words(modifiers, name), returns)
    }
}

public class FunctionCreator internal constructor(
    namesOfFile: MutableSet<String>,
) : GenericCreator(namesOfFile) {
    private val scope = Scope()
    internal val parameters = mutableListOf<String>()
    private var body = ""

    public fun parameter(
        name: String,
        type: String,
        modifiers: String = "",
    ): Name {
        scope.declare(name)
        parameters += words(modifiers, "$name: $type")
        return Name(name)
    }

    public fun body(content: TypeScriptBlock.() -> Unit) {
        body = TypeScriptBlock(scope).apply(content).render()
    }

    internal fun render(
        header: String,
        returns: String?,
    ) = braces("$header${renderTypeParameters()}(${parameters.joinToString()})${typeSuffix(returns)}", body)
}
