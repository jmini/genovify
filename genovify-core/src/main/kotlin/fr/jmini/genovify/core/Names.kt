package fr.jmini.genovify.core

/**
 * A name declared in the generated code (variable, parameter, field, ...), held by a variable of the generator.
 * In a string template it gives the name: `"$service.read($id)"`.
 */
public open class Name(
    public val name: String,
) {
    final override fun toString(): String = name
}

/**
 * The names declared at some place of the generated code. A name can be declared only once in a scope and the scopes around it.
 *
 * This is stricter than most languages, where an inner scope can hide a name of an outer one: in a generator, hiding is an accident.
 *
 * @param check called with each name, throws if this is not a valid identifier of the language
 */
public class Scope private constructor(
    private val parent: Scope?,
    private val check: (String) -> Unit,
) {
    private val names = mutableSetOf<String>()

    public constructor(check: (String) -> Unit = {}) : this(null, check)

    /** A scope for a nested block. */
    public fun child(): Scope = Scope(this, check)

    public operator fun contains(name: String): Boolean = name in names || (parent != null && name in parent)

    public fun declare(name: String) {
        check(name)
        check(name !in this) { "Name already in scope: $name" }
        names += name
    }

    /** Returns [base], or [base] followed by the first free number if this name is already used: `item`, `item2`, `item3`. The name is not declared. */
    public fun unique(base: String): String = if (base !in this) base else generateSequence(2) { it + 1 }.map { "$base$it" }.first { it !in this }
}
