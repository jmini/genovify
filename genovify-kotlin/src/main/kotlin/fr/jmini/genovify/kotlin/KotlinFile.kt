package fr.jmini.genovify.kotlin

import fr.jmini.genovify.core.GenovifyDsl
import fr.jmini.genovify.core.Name
import fr.jmini.genovify.core.Scope
import fr.jmini.genovify.core.SourceFile
import fr.jmini.genovify.core.blockComment
import fr.jmini.genovify.core.braces
import fr.jmini.genovify.core.freeText
import fr.jmini.genovify.core.indented
import fr.jmini.genovify.core.words

/** Generates a Kotlin file. Proof of concept. */
public fun kotlinFile(
    packageName: String,
    name: String,
    content: KotlinDeclarations.() -> Unit,
): SourceFile {
    val declared = mutableSetOf<String>()
    val file = KotlinDeclarations("$packageName.", declared, Scope()).apply(content)
    return SourceFile("${packageName.replace('.', '/')}/$name.kt", renderKotlinFile(packageName, declared, file.declarations.joinToString("\n\n")))
}

/** The declarations of a file or a class. */
@GenovifyDsl
public open class KotlinDeclarations internal constructor(
    private val prefix: String,
    private val declared: MutableSet<String>,
    private val scope: Scope,
) {
    internal val declarations = mutableListOf<String>()

    public fun class_(
        name: String,
        modifiers: String = "",
        content: KotlinClass.() -> Unit = {},
    ): KotlinType = type("class", name, modifiers, content)

    public fun interface_(
        name: String,
        modifiers: String = "",
        content: KotlinClass.() -> Unit = {},
    ): KotlinType = type("interface", name, modifiers, content)

    public fun object_(
        name: String,
        modifiers: String = "",
        content: KotlinClass.() -> Unit = {},
    ): KotlinType = type("object", name, modifiers, content)

    public fun val_(
        name: String,
        type: CharSequence? = null,
        value: Any? = null,
        modifiers: String = "",
        annotations: AnnotationsCreator.() -> Unit = {},
    ): Name = property("val", name, type, value, modifiers, annotations)

    public fun var_(
        name: String,
        type: CharSequence? = null,
        value: Any? = null,
        modifiers: String = "",
        annotations: AnnotationsCreator.() -> Unit = {},
    ): Name = property("var", name, type, value, modifiers, annotations)

    /** @param receiver for an extension function */
    public fun function_(
        name: String,
        returns: CharSequence? = null,
        modifiers: String = "",
        receiver: CharSequence? = null,
        content: FunctionCreator.() -> Unit,
    ) {
        val function = FunctionCreator().apply(content)
        val signature = (if (receiver == null) "" else "${type(receiver)}.") + "$name${function.parametersText()}${typeSuffix(returns)}"
        val header = words(modifiers, "fun", function.typeParameters.render(), signature)
        code(function.annotations.before(function.body?.let { braces(header, it) } ?: function.expression?.let { "$header = $it" } ?: header))
    }

    public fun code(text: String) {
        declarations += freeText(text)
    }

    private fun type(
        keyword: String,
        name: String,
        modifiers: String,
        content: KotlinClass.() -> Unit,
    ): KotlinType {
        declared += prefix + name
        val creator = KotlinClass("$prefix$name.", declared).apply(content)
        val header = words(modifiers, keyword, name + creator.typeParameters.render() + creator.constructorText()) + if (creator.superTypes.isEmpty()) "" else " : ${creator.superTypes.joinToString()}"
        val body = if (creator.declarations.isEmpty()) header else braces(header, creator.declarations.joinToString("\n\n"))
        code(listOfNotNull(creator.kdoc, creator.annotations.before(body)).joinToString("\n"))
        return type(prefix + name)
    }

    private fun property(
        keyword: String,
        name: String,
        type: CharSequence?,
        value: Any?,
        modifiers: String,
        annotations: AnnotationsCreator.() -> Unit,
    ): Name {
        scope.declare(name)
        code(AnnotationsCreator().apply(annotations).before(words(modifiers, keyword, "$name${typeSuffix(type)}", value?.let { "= $it" })))
        return Name(name)
    }
}

public class KotlinClass internal constructor(
    prefix: String,
    declared: MutableSet<String>,
    private val names: Scope = Scope(),
    internal val annotations: AnnotationsCreator = AnnotationsCreator(),
    internal val typeParameters: TypeParameters = TypeParameters(),
) : KotlinDeclarations(prefix, declared, names),
    Annotated by annotations,
    Generic by typeParameters {
    private val constructor = mutableListOf<String>()
    internal val superTypes = mutableListOf<String>()
    internal var kdoc: String? = null

    /** A property declared in the primary constructor. */
    public fun constructorVal(
        name: String,
        type: CharSequence,
        default: Any? = null,
        modifiers: String = "",
        annotations: AnnotationsCreator.() -> Unit = {},
    ): Name {
        names.declare(name)
        constructor += AnnotationsCreator().apply(annotations).before(words(modifiers, "val", "$name${typeSuffix(type)}", default?.let { "= $it" }))
        return Name(name)
    }

    /** An interface, or a class with the arguments of its constructor. */
    public fun extends_(
        type: CharSequence,
        vararg arguments: Any,
        interfaceType: Boolean = arguments.isEmpty(),
    ) {
        superTypes += "${type(type)}" + if (interfaceType) "" else "(${arguments.joinToString()})"
    }

    public fun kdoc(text: String) {
        kdoc = blockComment(text)
    }

    internal fun constructorText() = if (constructor.isEmpty()) "" else onePerLine(constructor)
}

private fun onePerLine(parameters: List<String>) = parameters.joinToString(",\n", "(\n", ",\n)") { it.indented() }

@GenovifyDsl
public class FunctionCreator internal constructor(
    internal val annotations: AnnotationsCreator = AnnotationsCreator(),
    internal val typeParameters: TypeParameters = TypeParameters(),
) : Annotated by annotations,
    Generic by typeParameters {
    private val scope = Scope()
    private val parameters = mutableListOf<String>()
    private var onePerLine = false
    internal var body: String? = null
    internal var expression: Any? = null

    public fun parameter(
        name: String,
        type: CharSequence,
        default: Any? = null,
        annotations: AnnotationsCreator.() -> Unit = {},
    ): Name {
        scope.declare(name)
        val creator = AnnotationsCreator().apply(annotations)
        parameters += creator.inline(words("$name${typeSuffix(type)}", default?.let { "= $it" }))
        onePerLine = onePerLine || !creator.isEmpty
        return Name(name)
    }

    /** One parameter per line if one has an annotation, as ktlint does. */
    internal fun parametersText() = if (onePerLine) onePerLine(parameters) else parameters.joinToString(", ", "(", ")")

    public fun body(content: KotlinBlock.() -> Unit) {
        body = KotlinBlock(scope).apply(content).render()
    }

    /** `fun name() = value` */
    public fun bodyOf(content: KotlinBlock.() -> Any) {
        val block = KotlinBlock(scope)
        expression = block.content()
        check(block.render().isEmpty()) { "bodyOf expects an expression, use body for statements" }
    }
}
