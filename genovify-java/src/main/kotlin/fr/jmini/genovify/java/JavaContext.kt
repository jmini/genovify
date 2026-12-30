package fr.jmini.genovify.java

import fr.jmini.genovify.core.Name
import fr.jmini.genovify.core.References
import fr.jmini.genovify.core.Scope
import javax.lang.model.SourceVersion

/** A variable, parameter or field of the generated code. In a string template it gives its name. */
public class Variable internal constructor(
    name: String,
    private val declaredType: JavaType?,
) : Name(name) {
    /** The declared type. Not known for the parameters of a lambda without types. */
    public val type: JavaType get() = checkNotNull(declaredType) { "The type of $name is not known" }
}

/** What is declared in a file, collected while its content is created. */
internal class JavaContext(
    val packageName: String,
    val options: JavaOptions,
) {
    /** Identifiers of the types which are declared at top level or as a member. */
    val memberTypes = mutableSetOf<String>()

    /** Identifiers, without package, of the types declared in a block. */
    val localTypes = mutableSetOf<String>()

    /** Simple names which designate something else than an import. */
    val reserved = mutableSetOf<String>()

    /** Names of the variables, fields and methods: they hide a static import. */
    val names = mutableSetOf<String>()

    fun newScope() =
        Scope {
            checkIdentifier(it)
            names += it
        }

    fun declareType(
        id: String,
        local: Boolean,
    ): JavaType {
        checkIdentifier(id.substringAfterLast('.'))
        if (local) localTypes += id else check(memberTypes.add(id)) { "Type already declared: $id" }
        return JavaType(References.mark(id))
    }

    fun typeParameter(
        name: String,
        bounds: Array<out CharSequence>,
    ): Pair<JavaType, String> {
        checkIdentifier(name)
        reserved += name
        val extends = if (bounds.isEmpty()) "" else " extends " + bounds.joinToString(" & ") { type(it) }
        return type(name) to name + extends
    }
}

internal fun finalKeyword(final: Boolean) = if (final) "final" else ""

internal fun checkIdentifier(name: String) = require(SourceVersion.isIdentifier(name) && (name == "_" || !SourceVersion.isKeyword(name))) { "Not a valid Java name: $name" }

/** Declares the variable. The unnamed variable `_` (Java 22) is not declared. */
internal fun Scope.variable(
    name: String,
    type: CharSequence?,
): Variable {
    if (name != "_") declare(name)
    return Variable(name, type?.let { type(it) })
}

internal fun Array<out Any>.toArguments() = joinToString(", ", "(", ")")
