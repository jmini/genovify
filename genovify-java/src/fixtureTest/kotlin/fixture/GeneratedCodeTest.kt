package fixture

import fixture.declarations.Operation
import fixture.declarations.Shape
import fixture.expressions.Calls
import fixture.expressions.Lambdas
import fixture.expressions.Literals
import fixture.model.Account
import fixture.statements.Loops
import fixture.statements.Switches
import fixture.statements.Tries
import fr.jmini.genovify.java.LiteralValues
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.junit.jupiter.api.Test
import java.io.Closeable
import java.io.IOException
import java.time.DayOfWeek

/** Runs the generated code. */
class GeneratedCodeTest {
    @Test
    fun declarations() {
        assertThat(Shape.unit().area()).isEqualTo(Math.PI)
        assertThat(Shape.unit().asDouble).isEqualTo(Math.PI)
        assertThatIllegalArgumentException().isThrownBy { Shape.Circle(-1.0) }.withMessage("Negative radius: -1.0")
        assertThat(Operation.entries.map { it.applyAsInt(5, 3) }).containsExactly(8, 2, 5)
    }

    @Test
    fun loops() {
        assertThat(Loops.primes(20)).containsExactly(2, 3, 5, 7, 11, 13, 17, 19)
        assertThat(Loops.collatz(6)).isEqualTo(8)
        assertThat(Loops.others()).isEqualTo(41)
    }

    @Test
    fun switches() {
        assertThat(listOf(1, 2, 3, 4).map(Switches::old)).containsExactly("one few", "few", "few", "many")
        assertThat(DayOfWeek.entries.map(Switches::arrows)).containsExactly(6, 8, 8, 8, 6, 0, 0)
        assertThat(listOf("", "a", Switches.Point(3, 3), Switches.Point(3, 4), null).map(Switches::patterns))
            .containsExactly("empty", "a", "diagonal 3", "other", "other")
    }

    @Test
    fun tries() {
        val given = Closeable { Tries.LOG.add("given") }
        Tries.resources(false, given)
        assertThat(Tries.LOG).containsExactly("body", "first", "first", "given", "finally", "only")
        Tries.LOG.clear()
        Tries.resources(true, given)
        assertThat(Tries.LOG).containsExactly("first", "first", "given", IOException("failed").toString(), "finally", "only")
        assertThat(listOf("abc", 5, 'c', null).map { Tries.others(this, it) }).containsExactly(3, 5, 0, -1)
        assertThat(Tries.localTypes()).isEqualTo("local")
    }

    @Test
    fun expressions() {
        assertThat(Lambdas.tags(listOf(Account("1", listOf("a", "b")), Account("2", listOf("c"))), setOf("b"))).containsExactly("#C", "#A")
        assertThat(Lambdas.all()).isEqualTo("abbb")
        assertThat(listOf("bb", "a").sortedWith(Lambdas.BY_LENGTH)).containsExactly("a", "bb")
        assertThat(
            Lambdas.Unit.DOZEN.factor
                .applyAsInt(2),
        ).isEqualTo(24)
        assertThat(listOf(1, 2).map { Lambdas.lazy(it).asInt }).containsExactly(1, 4)
        assertThat(Lambdas.text()).isEqualTo(-4)
    }

    @Test
    fun literals() {
        assertThat(Calls.lines()).containsExactly("a", "b-c")
        assertThat(Literals.STRINGS).containsExactlyElementsOf(LiteralValues.TEXTS)
        assertThat(Literals.TEXT_BLOCKS).containsExactlyElementsOf(LiteralValues.TEXTS)
        LiteralValues.OTHERS.forEach { (name, values) ->
            assertThat(Literals::class.java.getField(name).get(null) as Array<*>).describedAs(name).containsExactlyElementsOf(values)
        }
    }
}
