package fr.jmini.genovify.typescript

import fr.jmini.genovify.core.BlockCreator
import fr.jmini.genovify.core.Label
import fr.jmini.genovify.core.Name
import fr.jmini.genovify.core.Scope
import fr.jmini.genovify.core.braces
import fr.jmini.genovify.core.words

/** The statements of a function. Proof of concept: what is not here is free text. */
public class TypeScriptBlock internal constructor(
    scope: Scope,
) : BlockCreator<TypeScriptBlock>(scope, ";") {
    override fun newBlock(scope: Scope): TypeScriptBlock = TypeScriptBlock(scope)

    public fun const_(
        name: String,
        value: Any,
        type: String? = null,
    ): Name = variable("const", name, type, value)

    public fun let_(
        name: String,
        value: Any? = null,
        type: String? = null,
    ): Name = variable("let", name, type, value)

    public fun throw_(
        type: String,
        vararg arguments: Any,
    ): Unit = simple("throw new $type(${arguments.joinToString()})")

    /** To be completed with [TryStatement.catch_] or `finally_`. */
    public fun try_(content: TypeScriptBlock.() -> Unit): TryStatement = TryStatement(statement(braces("try", nested(content = content))))

    public fun forOf(
        name: String,
        items: Any,
        label: Label? = null,
        body: TypeScriptBlock.(Name) -> Unit,
    ) {
        val inner = scope.child()
        inner.declare(name)
        labeled(label, braces("for (const $name of $items)", nested(inner) { body(Name(name)) }))
    }

    /** `(name) => { .. }`, to be used in a text. */
    public fun arrow(
        name: String,
        body: TypeScriptBlock.(Name) -> Unit,
    ): String {
        val inner = scope.child()
        inner.declare(name)
        return braces("($name) =>", nested(inner) { body(Name(name)) })
    }

    /** `(name) => body` */
    public fun arrowOf(
        name: String,
        body: (Name) -> Any,
    ): String {
        scope.child().declare(name)
        return "($name) => ${body(Name(name))}"
    }

    public inner class TryStatement internal constructor(
        statement: Statement,
    ) : BaseTryStatement(statement) {
        /** The error has no type in TypeScript, only one `catch_` is possible. */
        public fun catch_(
            name: String,
            content: TypeScriptBlock.(Name) -> Unit,
        ): TryStatement {
            check(!caught) { "This try statement already has a catch" }
            caught = true
            val inner = scope.child()
            inner.declare(name)
            add("catch ($name)", inner) { content(Name(name)) }
            return this
        }

        private var caught = false
    }

    private fun variable(
        keyword: String,
        name: String,
        type: String?,
        value: Any?,
    ): Name {
        scope.declare(name)
        simple(words(keyword, name + typeSuffix(type), value?.let { "= $it" }))
        return Name(name)
    }
}

internal fun typeSuffix(type: String?) = if (type == null) "" else ": $type"
