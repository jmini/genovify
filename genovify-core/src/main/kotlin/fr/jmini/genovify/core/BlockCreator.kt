package fr.jmini.genovify.core

/**
 * The statements of a block, and what is common to the languages with braces.
 *
 * A subclass adds the statements which are specific to its language.
 *
 * @param B the type of the block itself, given to the nested blocks
 * @param terminator the end of a statement, `;` or nothing
 */
@GenovifyDsl
public abstract class BlockCreator<B : BlockCreator<B>> protected constructor(
    protected val scope: Scope,
    private val terminator: String,
) {
    private val statements = mutableListOf<Statement>()
    private var nested = false

    /** Creates a block of the same kind, for the content of a nested block. */
    protected abstract fun newBlock(scope: Scope): B

    /** Free text, one or more lines. A text starting with a new line has its common indentation removed. */
    public fun code(text: String) {
        statement(freeText(text))
    }

    /** A line comment, one `//` for each line of the text. */
    public fun comment(text: String): Unit = code(freeText(text).lines().joinToString("\n") { "// $it".trimEnd() })

    public fun blankLine(): Unit = code("")

    /** `return value`, or `return` without a value. */
    public fun return_(value: Any? = null): Unit = simple(words("return", value))

    /** The result can be completed with [IfStatement.elseIf] and [IfStatement.else_], also from a loop. */
    public fun if_(
        condition: Any,
        then: B.() -> Unit,
    ): IfStatement = if_(condition, scope.child(), then)

    /** For a condition which declares names, visible in the block. */
    protected fun if_(
        condition: Any,
        scope: Scope,
        then: B.() -> Unit,
    ): IfStatement = IfStatement(statement(braces("if ($condition)", nested(scope, then))))

    public fun while_(
        condition: Any,
        label: Label? = null,
        body: B.() -> Unit,
    ) {
        labeled(label, braces("while ($condition)", nested(content = body)))
    }

    /** `do { .. } while (condition)` */
    public fun doWhile(
        condition: Any,
        label: Label? = null,
        body: B.() -> Unit,
    ) {
        labeled(label, braces("do", nested(content = body)) + " while ($condition)$terminator")
    }

    /** Declares a label, to be given to a loop, and to [break_] or [continue_]. */
    public fun label(name: String): Label = Label(name)

    public fun break_(label: Label? = null): Unit = jump("break", label)

    public fun continue_(label: Label? = null): Unit = jump("continue", label)

    /**
     * Returns [base], or [base] followed by a number if this name is already in scope.
     * For the reusable parts of a generator, which do not know the names declared around them.
     */
    public fun uniqueName(base: String): String = scope.unique(base)

    /** The text of the block. */
    public fun render(): String =
        statements.joinToString("\n") {
            it.check()
            it.text
        }

    /** How a label is written before a loop. */
    protected open fun labelText(label: Label): String = "$label: "

    protected open fun jumpText(
        keyword: String,
        label: Label,
    ): String = "$keyword $label"

    protected fun simple(text: String): Unit = code(text + terminator)

    protected fun statement(text: String): Statement {
        check(!nested) { "Statement added to a block while a nested block is open, use the functions of the nested block: ${References.plain(text)}" }
        return Statement(text).also { statements += it }
    }

    protected fun labeled(
        label: Label?,
        text: String,
    ): Statement = statement(if (label == null) text else labelText(label) + text)

    /** Runs [content] on a nested block and returns its text. The names declared in [scope] are visible only there. */
    protected fun nested(
        scope: Scope = this.scope.child(),
        content: B.() -> Unit,
    ): String = whileNested { newBlock(scope).apply(content).render() }

    /** Runs [content], during which no statement can be added to this block. */
    protected fun <T> whileNested(content: () -> T): T {
        val before = nested
        nested = true
        try {
            return content()
        } finally {
            nested = before
        }
    }

    private fun jump(
        keyword: String,
        label: Label?,
    ) = simple(if (label == null) keyword else jumpText(keyword, label))

    /** A statement which can be continued as long as it is the last one of its block. */
    public inner class Statement internal constructor(
        internal var text: String,
    ) {
        internal var check: () -> Unit = {}

        /** Adds ` header { .. }`. */
        public fun append(
            header: String,
            scope: Scope = this@BlockCreator.scope.child(),
            content: B.() -> Unit,
        ) {
            check(statements.last() === this) { "Code was added since this statement, it can not be continued with: ${References.plain(header)}" }
            text += " " + braces(header, nested(scope, content))
        }

        /** [check] is called when the block is complete. */
        public fun checkAtEnd(check: () -> Unit) {
            this.check = check
        }
    }

    public inner class IfStatement internal constructor(
        private val statement: Statement,
    ) {
        private var complete = false

        public fun elseIf(
            condition: Any,
            then: B.() -> Unit,
        ): IfStatement {
            checkNoElse()
            statement.append("else if ($condition)", content = then)
            return this
        }

        public infix fun else_(then: B.() -> Unit) {
            checkNoElse()
            statement.append("else", content = then)
            complete = true
        }

        private fun checkNoElse() = check(!complete) { "This if statement already has an else" }
    }

    /** What the `try` statements of the languages have in common. Each language adds its `catch_`. */
    public abstract inner class BaseTryStatement protected constructor(
        private val statement: Statement,
        private var needsMore: Boolean = true,
    ) {
        private var complete = false

        init {
            statement.checkAtEnd { check(!needsMore) { "try_ needs a catch_ or a finally_" } }
        }

        public fun finally_(content: B.() -> Unit) {
            add("finally", scope.child(), content)
            complete = true
        }

        /** Adds a `catch`. The [scope] has the name of the exception. */
        protected fun add(
            header: String,
            scope: Scope,
            content: B.() -> Unit,
        ) {
            check(!complete) { "This try statement already has a finally" }
            statement.append(header, scope, content)
            needsMore = false
        }
    }
}

/** The label of a loop. */
public class Label internal constructor(
    name: String,
) : Name(name)
