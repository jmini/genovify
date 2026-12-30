package fr.jmini.genovify.java.beans

import fr.jmini.genovify.java.FINAL
import fr.jmini.genovify.java.PRIVATE
import fr.jmini.genovify.java.javaClass
import fr.jmini.genovify.java.literal
import fr.jmini.genovify.java.type
import fr.jmini.genovify.testing.GeneratedFiles
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.junit.jupiter.api.Test
import java.nio.file.Path

class JavaBeanTest {
    // tag::beans[]
    private val address =
        JavaBean(
            "fixture.beans",
            "Address",
            listOf(
                JavaProperty("street", "java.lang.String", description = "With the number."),
                JavaProperty("city", "java.lang.String", value = literal("Paris")),
            ),
            fluentSetters = true,
        )

    private val person =
        JavaBean(
            "fixture.beans",
            "Person",
            listOf(
                JavaProperty("name", "java.lang.String"),
                JavaProperty("active", "boolean", value = true),
                JavaProperty("addresses", "java.util.List<${address.type}>", value = "new ${type("java.util.ArrayList")}<>()", itemName = "address"),
            ),
            description = "Someone.",
        )
    // end::beans[]

    private val numbers =
        JavaBean(
            "fixture.beans",
            "Numbers",
            listOf("int", "long", "float", "double", "char", "int[]", "java.lang.String[][]", "java.lang.Integer").mapIndexed { index, type -> JavaProperty("value$index", type) },
        )

    // tag::members[]
    private val point =
        javaClass("fixture.beans", "Point") {
            val fields = listOf("x", "y").map { field(it, "int", modifiers = PRIVATE + FINAL) }
            constructorOf(fields)
            fields.forEach { getter(it) }
            equalsAndHashCode(fields)
        }
    // end::members[]

    @Test
    fun beans() =
        GeneratedFiles.assertFolderUpToDate(
            Path.of("src/fixture/java"),
            "fixture/beans",
            listOf(address, person, numbers, JavaBean("fixture.beans", "Nothing", emptyList())).map { javaBean(it) } + point,
        )

    @Test
    fun itemTypeIsNeeded() {
        assertThatIllegalArgumentException()
            .isThrownBy { javaBean(JavaBean("p", "A", listOf(JavaProperty("list", "java.util.List", itemName = "item")))) }
            .withMessage("The type of list needs one type argument: java.util.List")
    }
}
