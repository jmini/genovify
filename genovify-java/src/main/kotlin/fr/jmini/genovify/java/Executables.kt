package fr.jmini.genovify.java

import fr.jmini.genovify.core.GenovifyDsl
import fr.jmini.genovify.core.Scope
import fr.jmini.genovify.core.words

/** Something with parameters and a body. The parameters must be declared before the body, which uses them. */
@GenovifyDsl
public abstract class ParametersCreator internal constructor(
    internal val context: JavaContext,
    internal val scope: Scope,
) {
    internal val parameters = mutableListOf<String>()
    internal var body: String? = null

    /**
     * @param type for a variable number of arguments, ends with `...`. The type of the returned variable is then an array.
     * @param final by default see [JavaOptions.finalVariables]
     */
    public fun parameter(
        name: String,
        type: CharSequence,
        final: Boolean = context.options.finalVariables,
        annotations: VariableCreator.() -> Unit = {},
    ): Variable {
        checkNoBody()
        val written = type(type).toString()
        val variable = scope.variable(name, JavaType(if (written.endsWith("...")) written.removeSuffix("...") + "[]" else written))
        parameters += words(VariableCreator().apply(annotations).annotations.inline(), finalKeyword(final), written, name)
        return variable
    }

    /** To be called after the parameters are declared. */
    public fun body(content: JavaBlock.() -> Unit) {
        checkNoBody()
        body = JavaBlock(context, scope).apply(content).render()
    }

    internal fun checkNoBody() = check(body == null) { "The body must be the last call" }
}

/** A lambda whose parameters have a type. */
public class LambdaCreator internal constructor(
    context: JavaContext,
    scope: Scope,
) : ParametersCreator(context, scope)

public abstract class ExecutableCreator internal constructor(
    context: JavaContext,
    scope: Scope,
    internal val annotations: Annotations = Annotations(),
) : ParametersCreator(context, scope),
    Documented by annotations {
    private val typeParameters = mutableListOf<String>()
    private val exceptions = mutableListOf<JavaType>()

    /** Declares a type parameter: `typeParameter("T", "java.lang.Number")` for `<T extends Number>`. */
    public fun typeParameter(
        name: String,
        vararg bounds: CharSequence,
    ): JavaType {
        val (type, declaration) = context.typeParameter(name, bounds)
        typeParameters += declaration
        return type
    }

    public fun throws_(vararg types: CharSequence) {
        types.mapTo(exceptions) { type(it) }
    }

    /** The parameter `this`, only useful to annotate its type. */
    public fun receiver(
        type: CharSequence,
        name: String = "this",
        annotations: VariableCreator.() -> Unit = {},
    ) {
        check(parameters.isEmpty()) { "The receiver must be the first parameter" }
        parameters += words(VariableCreator().apply(annotations).annotations.inline(), type(type), name)
    }

    internal fun header(
        modifiers: Modifiers,
        name: String,
    ) = words(
        modifiers,
        if (typeParameters.isEmpty()) "" else typeParameters.joinToString(", ", "<", ">"),
        name + parameters.joinToString(", ", "(", ")"),
        if (exceptions.isEmpty()) "" else "throws ${exceptions.joinToString()}",
    )
}

public class MethodCreator internal constructor(
    context: JavaContext,
    scope: Scope,
    returns: CharSequence,
) : ExecutableCreator(context, scope) {
    /** The return type. Can be set here when it uses a type parameter of the method. */
    public var returns: CharSequence = returns
}

public class ConstructorCreator internal constructor(
    context: JavaContext,
    scope: Scope,
) : ExecutableCreator(context, scope)
