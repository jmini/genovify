// tag::jbang[]
///usr/bin/env jbang "$0" "$@" ; exit $?
//JAVA 17+
//KOTLIN 2.4.21
//DEPS fr.jmini.genovify:genovify-java:1.0.0
// end::jbang[]
package example

import fr.jmini.genovify.core.SourceFile
import fr.jmini.genovify.java.FINAL
import fr.jmini.genovify.java.PRIVATE
import fr.jmini.genovify.java.javaEnum
import fr.jmini.genovify.java.literal
import fr.jmini.genovify.java.type
import java.nio.file.Files
import java.nio.file.Path

private val STRING = type("java.lang.String")
private val DECIMAL = type("java.math.BigDecimal") // <1>
private val ROUNDING = type("java.math.RoundingMode")

fun main() { // <2>
    val rows = Files.readAllLines(Path.of("currencies.csv")).drop(1).map { it.split(",") }
    currencyFile(rows).writeTo(Path.of("src/main/java"))
}

fun currencyFile(rows: List<List<String>>): SourceFile =
    javaEnum("example", "Currency") { // <3>
        javadoc("Generated from currencies.csv, do not edit.")
        for ((code, label, digits) in rows) { // <4>
            constant(code, literal(label), digits) // <5>
        }

        val label = field("label", STRING, modifiers = PRIVATE + FINAL) // <6>
        val digits = field("digits", "int", modifiers = PRIVATE + FINAL)
        constructor {
            val labelParameter = parameter("label", STRING)
            val digitsParameter = parameter("digits", "int")
            body {
                code("this.$label = $labelParameter;") // <7>
                code("this.$digits = $digitsParameter;")
            }
        }

        method("getLabel", returns = STRING) {
            body { return_(label) }
        }

        method("format", returns = STRING) {
            val amount = parameter("amount", DECIMAL)
            body {
                if_("$amount == null") { // <8>
                    return_(literal(""))
                }
                val rounded = localVar("rounded", DECIMAL, "$amount.setScale($digits, $ROUNDING.HALF_UP)")
                return_("$rounded + ${literal(" ")} + name()")
            }
        }
    }
