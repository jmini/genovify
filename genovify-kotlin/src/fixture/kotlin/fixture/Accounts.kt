package fixture

import java.time.Duration
import java.util.NoSuchElementException

/**
 * An account.
 */
data class Account(
    val id: String,
    val tags: List<String> = emptyList(),
)

fun interface AccountService {
    fun read(id: String): Account?
}

fun AccountService.load(id: String): Account {
    val account = read(id)
    if (account == null) {
        throw NoSuchElementException(id)
    }
    return account
}

object Limits {
    const val MAX: Int = 3
}

fun describe(accounts: List<Account> = emptyList()): String {
    var count = 0
    outer@ for (account in accounts) {
        for (tag in account.tags) {
            if (tag.isEmpty()) {
                continue@outer
            }
            if (count >= Limits.MAX) {
                break@outer
            }
        }
        count++
    }
    return when (count) {
        0, 1 -> {
            "few \$"
        }

        in 2..3 -> {
            val time: Duration = Duration.ofDays(1)
            time.toString()
        }

        else -> {
            accounts
                .map({ it -> it.id })
                .joinToString()
        }
    }
}

fun conflict(): other.Account? = null
