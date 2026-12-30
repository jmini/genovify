package fixture

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Runs the generated code. */
class AccountsTest {
    @Test
    fun accounts() {
        val service = AccountService { if (it == "1") Account(it) else null }
        assertThat(service.load("1")).isEqualTo(Account("1", emptyList()))
        assertThatThrownBy { service.load("2") }.isInstanceOf(NoSuchElementException::class.java).hasMessage("2")
        assertThat(describe()).isEqualTo("few $")
        assertThat(describe(listOf("a", "b", "c").map { Account(it) })).isEqualTo("PT24H")
        assertThat(describe(listOf("a", "b", "c", "d").map { Account(it) })).isEqualTo("a, b, c, d")
    }
}
