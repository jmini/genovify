package fr.jmini.genovify.kotlin

import fr.jmini.genovify.core.GenovifyDsl

/** A declaration which can be annotated. */
@GenovifyDsl
public interface Annotated {
    /**
     * @param type can start with a target: `get:com.foo.Bar`
     * @param arguments `"value"`, or `"name = value"`
     */
    public fun annotation(
        type: CharSequence,
        vararg arguments: Any,
    )
}

/** The annotations of a property or a parameter. */
public class AnnotationsCreator internal constructor() : Annotated {
    private val annotations = mutableListOf<String>()
    internal val isEmpty get() = annotations.isEmpty()

    override fun annotation(
        type: CharSequence,
        vararg arguments: Any,
    ) {
        annotations += "@${type(type)}" + if (arguments.isEmpty()) "" else arguments.joinToString(", ", "(", ")")
    }

    /** The annotations on their own lines before the declaration. */
    internal fun before(declaration: String) = (annotations + declaration).joinToString("\n")

    internal fun inline(declaration: String) = (annotations + declaration).joinToString(" ")
}

/** A declaration which can have type parameters. */
@GenovifyDsl
public interface Generic {
    /** Declares a type parameter: `typeParameter("T", "kotlin.Number", "out")` for `<out T : Number>`. */
    public fun typeParameter(
        name: String,
        bound: CharSequence? = null,
        modifiers: String = "",
    ): KotlinType
}

internal class TypeParameters : Generic {
    private val parameters = mutableListOf<String>()

    override fun typeParameter(
        name: String,
        bound: CharSequence?,
        modifiers: String,
    ): KotlinType {
        parameters += listOf(modifiers, name).filter { it.isNotEmpty() }.joinToString(" ") + if (bound == null) "" else " : ${type(bound)}"
        return type(name)
    }

    /** `<T, S>`, or nothing. */
    fun render() = if (parameters.isEmpty()) "" else parameters.joinToString(", ", "<", ">")
}
