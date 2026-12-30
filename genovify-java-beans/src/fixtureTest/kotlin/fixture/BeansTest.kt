package fixture

import fixture.beans.Address
import fixture.beans.Nothing
import fixture.beans.Numbers
import fixture.beans.Person
import fixture.beans.Point
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Runs the generated beans. */
class BeansTest {
    private fun person() =
        Person().apply {
            name = "A"
            addAddress(Address().setStreet("1 rue"))
        }

    @Test
    fun beans() {
        assertThat(person())
            .isEqualTo(person())
            .hasSameHashCodeAs(person())
            .isNotEqualTo(person().apply { isActive = false })
            .isNotEqualTo(null)
            .isNotEqualTo("A")
        assertThat(person()).hasToString("Person [name=A, active=true, addresses=[Address [street=1 rue, city=Paris]]]")
        assertThat(Nothing()).isEqualTo(Nothing()).hasSameHashCodeAs(Nothing()).hasToString("Nothing []")
        assertThat(Point(1, 2)).isEqualTo(Point(1, 2)).isNotEqualTo(Point(1, 3))
    }

    @Test
    fun arraysAndNumbers() {
        fun numbers() =
            Numbers().apply {
                value3 = Double.NaN
                value5 = intArrayOf(1)
                value6 = arrayOf(arrayOf("a"))
                value7 = 1000
            }
        assertThat(numbers()).isEqualTo(numbers()).hasSameHashCodeAs(numbers())
        listOf<Numbers.() -> Unit>({ value0 = 1 }, { value1 = 1 }, { value2 = 1f }, { value3 = 1.0 }, { value4 = 'a' }, { value5 = intArrayOf(2) }, { value6 = arrayOf(arrayOf("b")) }, { value7 = 1 })
            .forEach { assertThat(numbers().apply(it)).isNotEqualTo(numbers()) }
        assertThat(numbers().toString()).contains("value5=[1]", "value6=[[a]]")
    }
}
