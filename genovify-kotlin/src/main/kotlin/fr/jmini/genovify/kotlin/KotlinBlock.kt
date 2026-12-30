package fr.jmini.genovify.kotlin

import fr.jmini.genovify.core.BlockCreator
import fr.jmini.genovify.core.GenovifyDsl
import fr.jmini.genovify.core.Label
import fr.jmini.genovify.core.Name
import fr.jmini.genovify.core.Scope
import fr.jmini.genovify.core.braces
import fr.jmini.genovify.core.words

/** The statements of a function. Proof of concept: what is not here is free text. */
public class KotlinBlock internal constructor(
    scope: Scope,
) : BlockCreator<KotlinBlock>(scope, "") {
    override fun newBlock(scope: Scope): KotlinBlock = KotlinBlock(scope)

    override fun labelText(label: Label): String = "$label@ "

    override fun jumpText(
        keyword: String,
        label: Label,
    ): String = "$keyword@$label"

    public fun val_(
        name: String,
        value: Any,
        type: CharSequence? = null,
    ): Name = variable("val", name, type, value)

    public fun var_(
        name: String,
        value: Any,
        type: CharSequence? = null,
    ): Name = variable("var", name, type, value)

    public fun throw_(
        type: CharSequence,
        vararg arguments: Any,
    ): Unit = simple("throw ${type(type)}(${arguments.joinToString()})")

    public fun for_(
        name: String,
        items: Any,
        label: Label? = null,
        body: KotlinBlock.(Name) -> Unit,
    ) {
        val inner = scope.child()
        inner.declare(name)
        labeled(label, braces("for ($name in $items)", nested(inner) { body(Name(name)) }))
    }

    /** To be completed with [TryStatement.catch_] or `finally_`. */
    public fun try_(content: KotlinBlock.() -> Unit): TryStatement = TryStatement(statement(braces("try", nested(content = content))))

    public fun when_(
        subject: Any? = null,
        content: WhenCreator.() -> Unit,
    ) {
        statement(whenOf(subject, content))
    }

    /** `when (subject) { .. }` as an expression. */
    public fun whenOf(
        subject: Any? = null,
        content: WhenCreator.() -> Unit,
    ): String = braces(words("when", subject?.let { "($it)" }), whileNested { WhenCreator { nested(content = it) }.apply(content).render() })

    /** `{ name -> .. }`, to be used in a text. */
    public fun lambda(
        name: String,
        body: KotlinBlock.(Name) -> Unit,
    ): String {
        val inner = scope.child()
        inner.declare(name)
        return braces("", nested(inner) { body(Name(name)) }).replaceFirst("{", "{ $name ->")
    }

    /** `{ name -> body }` */
    public fun lambdaOf(
        name: String,
        body: (Name) -> Any,
    ): String {
        scope.child().declare(name)
        return "{ $name -> ${body(Name(name))} }"
    }

    public inner class TryStatement internal constructor(
        statement: Statement,
    ) : BaseTryStatement(statement) {
        public fun catch_(
            name: String,
            type: CharSequence,
            content: KotlinBlock.(Name) -> Unit,
        ): TryStatement {
            val inner = scope.child()
            inner.declare(name)
            add("catch ($name${typeSuffix(type)})", inner) { content(Name(name)) }
            return this
        }
    }

    private fun variable(
        keyword: String,
        name: String,
        type: CharSequence?,
        value: Any,
    ): Name {
        scope.declare(name)
        simple("$keyword $name${typeSuffix(type)} = $value")
        return Name(name)
    }
}

@GenovifyDsl
public class WhenCreator internal constructor(
    private val block: (KotlinBlock.() -> Unit) -> String,
) {
    private class Case(
        val header: String,
        val body: String,
        val isBlock: Boolean,
    )

    private val cases = mutableListOf<Case>()

    /** If a case has several lines, all of them are blocks, with an empty line between them. */
    internal fun render(): String = if (cases.any { it.isBlock }) cases.joinToString("\n\n") { braces(it.header, it.body) } else cases.joinToString("\n") { "${it.header} ${it.body}" }

    public fun case_(
        vararg conditions: Any,
        content: KotlinBlock.() -> Unit,
    ) {
        cases += Case("${conditions.joinToString()} ->", block(content), isBlock = true)
    }

    public fun caseOf(
        vararg conditions: Any,
        value: Any,
    ) {
        cases += Case("${conditions.joinToString()} ->", "$value", isBlock = "\n" in "$value")
    }

    public fun elseOf(value: Any): Unit = caseOf("else", value = value)
}

internal fun typeSuffix(type: CharSequence?) = if (type == null) "" else ": ${type(type)}"
