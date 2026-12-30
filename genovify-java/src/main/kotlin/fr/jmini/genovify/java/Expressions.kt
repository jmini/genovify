package fr.jmini.genovify.java

import fr.jmini.genovify.core.GenovifyDsl
import fr.jmini.genovify.core.References
import fr.jmini.genovify.core.Scope
import fr.jmini.genovify.core.braces

/**
 * The expressions which declare a name or open a block. They add nothing to the generated code: their result is to be used in a text.
 *
 * Available in the blocks, and wherever an expression can be needed: the members of a type, the cases of a `switch`, the resources of a `try`.
 */
@GenovifyDsl
public sealed interface ExpressionContainer {
    /** Used by the functions of this interface only. */
    public val expressions: Expressions

    /** `switch (selector) { .. }` as an expression (Java 14). */
    public fun switchOf(
        selector: Any,
        content: SwitchCreator.() -> Unit,
    ): String = expressions.switchText(selector, true, content)

    /** `() -> { .. }` */
    public fun lambda(body: JavaBlock.() -> Unit): String = expressions.lambdaBlock(emptyList()) { body() }

    /** `name -> { .. }` */
    public fun lambda(
        name: String,
        body: JavaBlock.(Variable) -> Unit,
    ): String = expressions.lambdaBlock(listOf(name)) { body(it[0]) }

    /** `(first, second) -> { .. }` */
    public fun lambda(
        first: String,
        second: String,
        body: JavaBlock.(Variable, Variable) -> Unit,
    ): String = expressions.lambdaBlock(listOf(first, second)) { body(it[0], it[1]) }

    /** `(first, second, third) -> { .. }` */
    public fun lambda(
        first: String,
        second: String,
        third: String,
        body: JavaBlock.(Variable, Variable, Variable) -> Unit,
    ): String = expressions.lambdaBlock(listOf(first, second, third)) { body(it[0], it[1], it[2]) }

    /** `() -> body` */
    public fun lambdaOf(body: JavaBlock.() -> Any): String = expressions.lambdaExpression(emptyList()) { body() }

    /** `name -> body` */
    public fun lambdaOf(
        name: String,
        body: JavaBlock.(Variable) -> Any,
    ): String = expressions.lambdaExpression(listOf(name)) { body(it[0]) }

    /** `(first, second) -> body` */
    public fun lambdaOf(
        first: String,
        second: String,
        body: JavaBlock.(Variable, Variable) -> Any,
    ): String = expressions.lambdaExpression(listOf(first, second)) { body(it[0], it[1]) }

    /** `(first, second, third) -> body` */
    public fun lambdaOf(
        first: String,
        second: String,
        third: String,
        body: JavaBlock.(Variable, Variable, Variable) -> Any,
    ): String = expressions.lambdaExpression(listOf(first, second, third)) { body(it[0], it[1], it[2]) }

    /** `(Type name, ..) -> { .. }`: the parameters have a type, and their number is not limited. */
    public fun typedLambda(content: LambdaCreator.() -> Unit): String {
        val lambda = LambdaCreator(expressions.context, expressions.newScope())
        expressions.around { lambda.content() }
        return braces("(${lambda.parameters.joinToString()}) ->", checkNotNull(lambda.body) { "The lambda has no body" })
    }

    /** `new Type(arguments) { .. }` */
    public fun anonymousClass(
        type: CharSequence,
        vararg arguments: Any,
        content: AnonymousClassCreator.() -> Unit,
    ): String = "new ${type(type)}${arguments.toArguments()} " + expressions.around { AnonymousClassCreator(expressions.context, expressions.scope()).apply(content).body() }
}

/**
 * Where the expressions of an [ExpressionContainer] are.
 *
 * @property scope gives the variables which are visible in the expression
 * @property around runs the content of the expression
 */
public class Expressions internal constructor(
    internal val context: JavaContext,
    internal val scope: () -> Scope,
    private val around: ((() -> Unit) -> Unit) = { it() },
) {
    internal fun newScope() = scope().child()

    internal fun <T : Any> around(content: () -> T): T {
        lateinit var result: T
        around.invoke { result = content() }
        return result
    }

    internal fun block(
        scope: Scope,
        content: JavaBlock.() -> Unit,
    ): String = around { JavaBlock(context, scope).apply(content).render() }

    internal fun lambdaBlock(
        names: List<String>,
        body: JavaBlock.(List<Variable>) -> Unit,
    ): String {
        val inner = newScope()
        val variables = names.map { inner.variable(it, null) }
        return braces(lambdaHeader(names), block(inner) { body(variables) })
    }

    internal fun lambdaExpression(
        names: List<String>,
        body: JavaBlock.(List<Variable>) -> Any,
    ): String {
        val inner = newScope()
        val variables = names.map { inner.variable(it, null) }
        var expression: Any = ""
        val statements = block(inner) { expression = body(variables) }
        check(statements.isEmpty()) { "lambdaOf expects an expression, use lambda for statements: ${References.plain(statements)}" }
        return "${lambdaHeader(names)} $expression"
    }

    /** The cases are not indented. */
    internal fun switchText(
        selector: Any,
        arrows: Boolean,
        content: SwitchCreator.() -> Unit,
    ): String {
        val cases = around { SwitchCreator(this, arrows).apply(content).cases }
        return (listOf("switch ($selector) {") + cases + "}").joinToString("\n")
    }

    private fun lambdaHeader(names: List<String>) = if (names.size == 1) "${names[0]} ->" else names.joinToString(", ", "(", ") ->")
}
