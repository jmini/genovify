package fr.jmini.genovify.java

import fr.jmini.genovify.core.GenovifyDsl
import fr.jmini.genovify.core.Scope
import fr.jmini.genovify.core.braces
import fr.jmini.genovify.core.freeText
import fr.jmini.genovify.core.words

/** The members of a type, in the order of the calls. */
@GenovifyDsl
public sealed class MembersCreator(
    internal val context: JavaContext,
    private val outerScope: Scope?,
) : TypeContainer,
    ExpressionContainer {
    override val expressions: Expressions = Expressions(context, ::newScope)
    internal val members = mutableListOf<String>()
    internal val fields = context.newScope()
    private var comment = ""

    internal open val defaultFieldModifiers: Modifiers get() = PRIVATE
    internal open val defaultMethodModifiers: Modifiers get() = PUBLIC

    internal open fun hasBody(methodModifiers: Modifiers) = ABSTRACT !in methodModifiers && NATIVE !in methodModifiers

    /** @param value the initializer */
    public fun field(
        name: String,
        type: CharSequence,
        value: Any? = null,
        modifiers: Modifiers = defaultFieldModifiers,
        details: FieldCreator.() -> Unit = {},
    ): Variable {
        val variable = fields.variable(name, type)
        val declaration = words(modifiers, variable.type, name) + (if (value == null) "" else " = $value") + ";"
        member(FieldCreator().apply(details).annotations.before(declaration))
        return variable
    }

    /** A method without [body][ParametersCreator.body] must be abstract or native. */
    public fun method(
        name: String,
        returns: CharSequence = "void",
        modifiers: Modifiers = defaultMethodModifiers,
        content: MethodCreator.() -> Unit,
    ) {
        checkIdentifier(name)
        context.names += name
        val method = MethodCreator(context, newScope(), returns).apply(content)
        val body = method.body
        check((body != null) == hasBody(modifiers)) { if (body == null) "Method $name has no body" else "Method $name can not have a body with the modifiers '$modifiers'" }
        val header = method.header(modifiers, "${type(method.returns)} $name")
        member(method.annotations.before(if (body == null) "$header;" else braces(header, body)))
    }

    /** `{ .. }`, executed before each constructor. */
    public fun instanceInitializer(content: JavaBlock.() -> Unit): Unit = member(braces("", block(newScope(), content)))

    /** A member as free text, one or more lines. */
    public fun code(text: String): Unit = member(freeText(text))

    /** A line comment before the next member, or at the end. */
    public fun comment(text: String) {
        comment += freeText(text).lines().joinToString("") { "// $it".trimEnd() + "\n" }
    }

    internal fun newScope() = outerScope?.child() ?: context.newScope()

    internal fun block(
        scope: Scope,
        content: JavaBlock.() -> Unit,
    ) = JavaBlock(context, scope).apply(content).render()

    internal fun member(text: String) {
        members += comment + text
        comment = ""
    }

    internal open fun bodyParts(): List<String> = members + listOf(comment.trimEnd()).filter { it.isNotEmpty() }

    internal fun body(): String = bodyParts().let { if (it.isEmpty()) "{\n}" else braces("", "\n" + it.joinToString("\n\n")) }
}

/** The body of an anonymous class. */
public open class AnonymousClassCreator internal constructor(
    context: JavaContext,
    scope: Scope?,
) : MembersCreator(context, scope) {
    override val placement: TypePlacement = TypePlacement(context, TypePlacement.Kind.LOCAL, "", scope) { member(it().render()) }
}

/** The annotations and the Javadoc of an enum constant, and its body if it has members. */
public class EnumConstantCreator internal constructor(
    context: JavaContext,
    internal val annotations: Annotations = Annotations(),
) : AnonymousClassCreator(context, null),
    Documented by annotations

/** A type with a name. */
public sealed class TypeCreator(
    private val identity: TypeIdentity,
    private val keyword: String,
    private val modifiers: Modifiers,
    kind: TypePlacement.Kind = TypePlacement.Kind.MEMBER_OF_CLASS,
    private val annotations: Annotations = Annotations(),
) : MembersCreator(identity.context, identity.scope),
    Documented by annotations {
    private val typeParameters = mutableListOf<String>()
    private val permitted = mutableListOf<JavaType>()

    override val placement: TypePlacement = identity.members(kind, ::member)

    /** The type itself, without type arguments. */
    public val self: JavaType get() = identity.self

    internal val name get() = identity.name

    /** Declares a type parameter: `typeParameter("T", "java.lang.Number")` for `<T extends Number>`. */
    public fun typeParameter(
        name: String,
        vararg bounds: CharSequence,
    ): JavaType {
        val (type, declaration) = context.typeParameter(name, bounds)
        typeParameters += declaration
        return type
    }

    internal fun permit(types: Array<out CharSequence>) {
        types.mapTo(permitted) { type(it) }
    }

    /** What follows the name and the type parameters. */
    internal open val components get() = ""
    internal abstract val superTypes: String

    internal fun header() =
        annotations.before(
            words(
                modifiers,
                keyword,
                name + (if (typeParameters.isEmpty()) "" else typeParameters.joinToString(", ", "<", ">")) + components,
                superTypes,
                clause("permits", permitted),
            ),
        )

    internal fun render() = "${header()} ${body()}"

    internal fun clause(
        keyword: String,
        types: List<JavaType>,
    ) = if (types.isEmpty()) "" else "$keyword ${types.joinToString()}"
}

/** A class, an enum or a record. */
public sealed class ConstructibleCreator(
    identity: TypeIdentity,
    keyword: String,
    modifiers: Modifiers,
    internal val defaultConstructorModifiers: Modifiers,
) : TypeCreator(identity, keyword, modifiers) {
    private val interfaces = mutableListOf<JavaType>()

    internal override val superTypes get() = clause("implements", interfaces)

    public fun implements_(vararg types: CharSequence) {
        types.mapTo(interfaces) { type(it) }
    }

    public fun constructor(
        modifiers: Modifiers = defaultConstructorModifiers,
        content: ConstructorCreator.() -> Unit,
    ) {
        val constructor = ConstructorCreator(context, newScope()).apply(content)
        val body = checkNotNull(constructor.body) { "The constructor of $name has no body" }
        member(constructor.annotations.before(braces(constructor.header(modifiers, name), body)))
    }

    /** `static { .. }` */
    public fun staticInitializer(content: JavaBlock.() -> Unit): Unit = member(braces("static", block(newScope(), content)))
}

public class ClassCreator internal constructor(
    identity: TypeIdentity,
    modifiers: Modifiers,
) : ConstructibleCreator(identity, "class", modifiers, PUBLIC) {
    private var superClass: JavaType? = null

    internal override val superTypes get() = words(clause("extends", listOfNotNull(superClass)), super.superTypes)

    public fun extends_(type: CharSequence) {
        check(superClass == null) { "Class $name already extends ${superClass?.qualifiedName}" }
        superClass = type(type)
    }

    /** The direct sub classes of a `sealed` class. */
    public fun permits_(vararg types: CharSequence): Unit = permit(types)
}

public class EnumCreator internal constructor(
    identity: TypeIdentity,
    modifiers: Modifiers,
) : ConstructibleCreator(identity, "enum", modifiers, NO_MODIFIER) {
    private val constants = mutableListOf<EnumConstant>()

    private class EnumConstant(
        val text: String,
        val simple: Boolean,
    )

    /** The constants are always before the other members. */
    public fun constant(
        name: String,
        vararg arguments: Any,
        content: EnumConstantCreator.() -> Unit = {},
    ): Variable {
        val variable = fields.variable(name, self)
        val constant = EnumConstantCreator(context).apply(content)
        val hasBody = constant.bodyParts().isNotEmpty()
        val text = constant.annotations.before(name + (if (arguments.isEmpty()) "" else arguments.toArguments()) + if (hasBody) " ${constant.body()}" else "")
        constants += EnumConstant(text, "\n" !in text)
        return variable
    }

    internal override fun bodyParts(): List<String> {
        val separator = if (constants.all { it.simple }) ",\n" else ",\n\n"
        val others = super.bodyParts()
        return if (constants.isEmpty() && others.isEmpty()) others else listOf(constants.joinToString(separator) { it.text } + ";") + others
    }
}

public class RecordCreator internal constructor(
    identity: TypeIdentity,
    modifiers: Modifiers,
) : ConstructibleCreator(identity, "record", modifiers, PUBLIC) {
    private val list = mutableListOf<Pair<Variable, String>>()

    internal override val components get() = list.joinToString(", ", "(", ")") { it.second }

    /** A component of the record: a field, an accessor and a parameter of the constructor. */
    public fun component(
        name: String,
        type: CharSequence,
        annotations: VariableCreator.() -> Unit = {},
    ): Variable {
        val variable = fields.variable(name, type)
        list += variable to words(VariableCreator().apply(annotations).annotations.inline(), variable.type, name)
        return variable
    }

    /** The constructor without parameters, which can check or replace the values of the components. To be called after the components are declared. */
    public fun compactConstructor(
        modifiers: Modifiers = PUBLIC,
        content: JavaBlock.() -> Unit,
    ) {
        val scope = newScope()
        list.forEach { (variable) -> scope.declare(variable.name) }
        member(braces(words(modifiers, name), block(scope, content)))
    }
}

public class InterfaceCreator internal constructor(
    identity: TypeIdentity,
    modifiers: Modifiers,
) : TypeCreator(identity, "interface", modifiers, TypePlacement.Kind.MEMBER_OF_INTERFACE) {
    private val interfaces = mutableListOf<JavaType>()

    internal override val superTypes get() = clause("extends", interfaces)
    internal override val defaultFieldModifiers get() = NO_MODIFIER
    internal override val defaultMethodModifiers get() = NO_MODIFIER

    internal override fun hasBody(methodModifiers: Modifiers) = DEFAULT in methodModifiers || STATIC in methodModifiers || PRIVATE in methodModifiers

    public fun extends_(vararg types: CharSequence) {
        types.mapTo(interfaces) { type(it) }
    }

    /** The direct sub types of a `sealed` interface. */
    public fun permits_(vararg types: CharSequence): Unit = permit(types)
}

public class AnnotationTypeCreator internal constructor(
    identity: TypeIdentity,
    modifiers: Modifiers,
) : TypeCreator(identity, "@interface", modifiers, TypePlacement.Kind.MEMBER_OF_INTERFACE) {
    internal override val superTypes get() = ""
    internal override val defaultFieldModifiers get() = NO_MODIFIER
    internal override val defaultMethodModifiers get() = NO_MODIFIER

    internal override fun hasBody(methodModifiers: Modifiers) = false

    /** `type name() default value;` */
    public fun element(
        name: String,
        type: CharSequence,
        default: Any? = null,
        details: FieldCreator.() -> Unit = {},
    ) {
        checkIdentifier(name)
        val declaration = "${type(type)} $name()" + (if (default == null) "" else " default $default") + ";"
        member(FieldCreator().apply(details).annotations.before(declaration))
    }
}
