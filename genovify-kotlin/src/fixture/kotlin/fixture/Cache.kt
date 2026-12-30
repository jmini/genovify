package fixture

import java.io.IOException

/**
 * Keeps the values.
 */
@Suppress("unused", "MemberVisibilityCanBePrivate")
class Cache<K : Any, out V>(
    private val load: (K) -> V,
) {
    @get:JvmName("errors")
    val errors = mutableListOf<String>()

    @Synchronized
    fun find(key: K): V? {
        try {
            return load(key)
        } catch (e: IOException) {
            errors += e.toString()
        } catch (e: IllegalStateException) {
            throw IllegalArgumentException(e)
        } finally {
            if (errors.size > 1) {
                errors.removeFirst()
            }
        }
        return null
    }
}

inline fun <reified T : Any> List<T>.second(
    @Suppress("UNUSED_PARAMETER") ignored: String = "",
): T = this[1]

fun single(
    @Suppress a: String,
) = a

fun plain(
    @Suppress a: String,
    b: String,
) = a

class Named(
    @field:Transient
    val first: String,
    val second: String,
)
