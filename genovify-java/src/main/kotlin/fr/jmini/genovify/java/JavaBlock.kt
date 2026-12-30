package fr.jmini.genovify.java

import fr.jmini.genovify.core.BlockCreator
import fr.jmini.genovify.core.GenovifyDsl
import fr.jmini.genovify.core.INDENT
import fr.jmini.genovify.core.Label
import fr.jmini.genovify.core.Scope
import fr.jmini.genovify.core.braces
import fr.jmini.genovify.core.indented
import fr.jmini.genovify.core.words

/**
 * The statements of a method, a constructor, a lambda, ...
 *
 * The functions which return a `String` are expressions: they add nothing, their result is to be used in a text. See [ExpressionContainer].
 */
public class JavaBlock internal constructor(
    internal val context: JavaContext,
    scope: Scope,
) : BlockCreator<JavaBlock>(scope, ";"),
    TypeContainer,
    ExpressionContainer {
    override val placement: TypePlacement = TypePlacement(context, TypePlacement.Kind.LOCAL, "", scope) { statement(whileNested { it().render() }) }

    override val expressions: Expressions = Expressions(context, { this.scope }) { whileNested(it) }

    override fun newBlock(scope: Scope): JavaBlock = JavaBlock(context, scope)

    // Variables

    /**
     * @param type can be `var`
     * @param value without value, the variable is only declared
     * @param final by default see [JavaOptions.finalVariables]
     */
    public fun localVar(
        name: String,
        type: CharSequence,
        value: Any? = null,
        final: Boolean = context.options.finalVariables,
        annotations: VariableCreator.() -> Unit = {},
    ): Variable {
        val variable = scope.variable(name, type)
        simple(words(VariableCreator().apply(annotations).annotations.inline(), finalKeyword(final), variable.type, name) + if (value == null) "" else " = $value")
        return variable
    }

    /** Declares in this block a name introduced by free text: a pattern after `instanceof`, a variable of a `for`. Adds nothing to the code. */
    public fun binding(
        name: String,
        type: CharSequence,
    ): Variable = scope.variable(name, type)

    // Simple statements

    /** `throw new Type(arguments);` */
    public fun throw_(
        type: CharSequence,
        vararg arguments: Any,
    ): Unit = simple("throw new ${type(type)}${arguments.toArguments()}")

    /** `throw exception;` */
    public fun throw_(exception: Variable): Unit = simple("throw $exception")

    /** The value of a block in a [switchOf]. */
    public fun yield_(value: Any): Unit = simple("yield $value")

    public fun assert_(
        condition: Any,
        message: Any? = null,
    ): Unit = simple("assert $condition" + if (message == null) "" else " : $message")

    /** `this(arguments);` in a constructor. */
    public fun this_(vararg arguments: Any): Unit = simple("this${arguments.toArguments()}")

    /** `super(arguments);` in a constructor. */
    public fun super_(vararg arguments: Any): Unit = simple("super${arguments.toArguments()}")

    // Blocks

    /** A block without keyword, to limit the scope of its variables. */
    public fun block_(
        label: Label? = null,
        content: JavaBlock.() -> Unit,
    ) {
        labeled(label, braces("", nested(content = content)))
    }

    /** `if (value instanceof Type name) { .. }` (Java 16). */
    public fun ifInstanceOf(
        value: Any,
        type: CharSequence,
        name: String,
        then: JavaBlock.(Variable) -> Unit,
    ): IfStatement {
        val inner = scope.child()
        val variable = inner.variable(name, type)
        return if_("$value instanceof ${variable.type} $name", inner) { then(variable) }
    }

    /** `for (type name = start; condition; update) { .. }` */
    public fun for_(
        name: String,
        type: CharSequence,
        start: Any,
        condition: (Variable) -> Any,
        update: (Variable) -> Any,
        label: Label? = null,
        body: JavaBlock.(Variable) -> Unit,
    ) {
        val inner = scope.child()
        val variable = inner.variable(name, type)
        labeled(label, braces("for (${variable.type} $name = $start; ${condition(variable)}; ${update(variable)})", nested(inner) { body(variable) }))
    }

    /** `for (header) { .. }`, for the other forms: several variables, no condition, ... See [binding]. */
    public fun for_(
        header: String,
        label: Label? = null,
        body: JavaBlock.() -> Unit,
    ) {
        labeled(label, braces("for ($header)", nested(content = body)))
    }

    public fun forEach(
        name: String,
        type: CharSequence,
        items: Any,
        final: Boolean = context.options.finalVariables,
        label: Label? = null,
        body: JavaBlock.(Variable) -> Unit,
    ) {
        val inner = scope.child()
        val variable = inner.variable(name, type)
        labeled(label, braces("for (${words(finalKeyword(final), variable.type, name)} : $items)", nested(inner) { body(variable) }))
    }

    public fun synchronized_(
        lock: Any,
        content: JavaBlock.() -> Unit,
    ) {
        statement(braces("synchronized ($lock)", nested(content = content)))
    }

    /** To be completed with [TryStatement.catch_] or [TryStatement.finally_]. */
    public fun try_(content: JavaBlock.() -> Unit): TryStatement = TryStatement(statement(braces("try", nested(content = content))), needsMore = true)

    /** A `try` with resources, which are closed at the end. */
    public fun tryWith(content: TryWithCreator.() -> Unit): TryStatement {
        val creator = TryWithCreator(context, scope.child())
        whileNested { creator.content() }
        val body = checkNotNull(creator.body) { "tryWith has no body" }
        check(creator.resources.isNotEmpty()) { "tryWith has no resource" }
        val resources = creator.resources.reduce { before, resource -> "$before;\n${resource.indented(2 * INDENT)}" }
        return TryStatement(statement(braces("try ($resources)", body)), needsMore = false)
    }

    /** @param arrows `false` for the form with colons, without automatic `break`. It is the only one before Java 14. */
    public fun switch_(
        selector: Any,
        arrows: Boolean = true,
        content: SwitchCreator.() -> Unit,
    ) {
        statement(expressions.switchText(selector, arrows, content))
    }

    public inner class TryStatement internal constructor(
        statement: Statement,
        needsMore: Boolean,
    ) : BaseTryStatement(statement, needsMore) {
        /** @param type can be several types: `java.io.IOException | com.foo.BarException` */
        public fun catch_(
            name: String,
            type: CharSequence,
            final: Boolean = false,
            content: JavaBlock.(Variable) -> Unit,
        ): TryStatement {
            val inner = scope.child()
            val variable = inner.variable(name, type)
            add("catch (${words(finalKeyword(final), variable.type, name)})", inner) { content(variable) }
            return this
        }
    }
}

/** The resources, then the body, of a `try`. */
@GenovifyDsl
public class TryWithCreator internal constructor(
    private val context: JavaContext,
    private val scope: Scope,
) : ExpressionContainer {
    override val expressions: Expressions = Expressions(context, { scope })
    internal val resources = mutableListOf<String>()
    internal var body: String? = null

    public fun resource(
        name: String,
        type: CharSequence,
        value: Any,
        final: Boolean = context.options.finalVariables,
    ): Variable {
        check(body == null) { "The body must be the last call" }
        val variable = scope.variable(name, type)
        resources += "${words(finalKeyword(final), variable.type, name)} = $value"
        return variable
    }

    /** An existing variable, effectively final (Java 9). */
    public fun resource(variable: Variable) {
        check(body == null) { "The body must be the last call" }
        resources += "$variable"
    }

    public fun body(content: JavaBlock.() -> Unit) {
        check(body == null) { "The body must be the last call" }
        body = JavaBlock(context, scope).apply(content).render()
    }
}

/** The cases of a `switch`. */
@GenovifyDsl
public class SwitchCreator internal constructor(
    override val expressions: Expressions,
    private val arrows: Boolean,
) : ExpressionContainer {
    internal val cases = mutableListOf<String>()

    /** `case label, label -> { .. }` */
    public fun case_(
        vararg labels: Any,
        content: JavaBlock.() -> Unit,
    ) {
        require(labels.isNotEmpty()) { "case_ needs a label" }
        // Several labels in one case are not allowed with colons before Java 14
        val header = if (arrows) "case ${labels.joinToString()}" else labels.joinToString(":\n") { "case $it" }
        add(header, expressions.newScope(), content)
    }

    /** `case label, label -> value;` */
    public fun caseOf(
        vararg labels: Any,
        value: Any,
    ) {
        require(labels.isNotEmpty()) { "caseOf needs a label" }
        addExpression("case ${labels.joinToString()}", value)
    }

    /** `case Type name when guard -> { .. }` (Java 21). */
    public fun caseType(
        type: CharSequence,
        name: String,
        guard: ((Variable) -> Any)? = null,
        content: JavaBlock.(Variable) -> Unit,
    ) {
        val scope = expressions.newScope()
        val variable = scope.variable(name, type)
        add(words("case", variable.type, name, guard?.let { "when ${it(variable)}" }), scope) { content(variable) }
    }

    /** A case with any pattern (Java 21), which declares its names with [PatternCaseCreator.binding]. */
    public fun casePattern(content: PatternCaseCreator.() -> Unit) {
        val case = PatternCaseCreator(expressions.newScope(), expressions).apply(content)
        cases += text(words("case", case.pattern, case.guard?.let { "when $it" }), checkNotNull(case.body) { "The case has no body" })
    }

    public fun default_(content: JavaBlock.() -> Unit): Unit = add("default", expressions.newScope(), content)

    /** `default -> value;` */
    public fun defaultOf(value: Any): Unit = addExpression("default", value)

    private fun add(
        header: String,
        scope: Scope,
        content: JavaBlock.() -> Unit,
    ) {
        cases += text(header, expressions.block(scope, content))
    }

    private fun addExpression(
        header: String,
        value: Any,
    ) {
        check(arrows) { "Only a block is possible in a switch without arrows" }
        cases += "$header -> $value;"
    }

    private fun text(
        header: String,
        body: String,
    ) = braces(if (arrows) "$header ->" else "$header:", body)
}

/** A pattern, its names and the body which uses them. */
@GenovifyDsl
public class PatternCaseCreator internal constructor(
    private val scope: Scope,
    private val expressions: Expressions,
) {
    /** For example `"$POINT(int $x, int $y)"`, with names declared with [binding]. */
    public lateinit var pattern: String

    public var guard: Any? = null

    internal var body: String? = null

    public fun binding(
        name: String,
        type: CharSequence,
    ): Variable = scope.variable(name, type)

    public fun body(content: JavaBlock.() -> Unit) {
        check(body == null) { "The body must be the last call" }
        body = expressions.block(scope, content)
    }
}
