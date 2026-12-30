package fixture

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.junit.jupiter.api.Test
import java.io.IOException

/** Runs the generated code. */
class CacheTest {
    @Test
    fun cache() {
        val cache =
            Cache<Int, String> {
                when (it) {
                    1 -> "one"
                    2 -> throw IOException("two")
                    else -> error("other")
                }
            }
        assertThat(cache.find(1)).isEqualTo("one")
        assertThat(cache.find(2)).isNull()
        assertThat(cache.errors).containsExactly("java.io.IOException: two")
        assertThatIllegalArgumentException().isThrownBy { cache.find(3) }
        assertThat(listOf(1, 2).second()).isEqualTo(2)
    }
}
