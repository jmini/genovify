package fr.jmini.genovify.java.beans

import fr.jmini.genovify.core.SourceFile
import fr.jmini.genovify.java.ClassCreator
import fr.jmini.genovify.java.JavaOptions
import fr.jmini.genovify.java.JavaType
import fr.jmini.genovify.java.javaClass
import fr.jmini.genovify.java.type

/**
 * Describes a class with properties.
 *
 * @property fluentSetters whether the setters return `this`
 */
public class JavaBean(
    public val packageName: String,
    public val name: String,
    public val properties: List<JavaProperty>,
    public val description: String? = null,
    public val fluentSetters: Boolean = false,
) {
    public val type: JavaType get() = type(if (packageName.isEmpty()) name else "$packageName.$name")
}

/**
 * @property value the initial value, as Java code
 * @property itemName for a collection, the name of an item: adds a method `addItem`
 */
public class JavaProperty(
    public val name: String,
    type: CharSequence,
    public val description: String? = null,
    public val value: Any? = null,
    public val itemName: String? = null,
) {
    public val type: JavaType = type(type)
}

/**
 * Generates the class: fields, getters, setters, `equals`, `hashCode` and `toString`.
 *
 * @param others adds members at the end
 */
public fun javaBean(
    bean: JavaBean,
    options: JavaOptions = JavaOptions(),
    others: ClassCreator.() -> Unit = {},
): SourceFile =
    javaClass(bean.packageName, bean.name, options = options) {
        bean.description?.let { javadoc(it) }
        val fields =
            bean.properties.map { property ->
                field(property.name, property.type, property.value) { property.description?.let { javadoc(it) } }
            }
        bean.properties.zip(fields).forEach { (property, field) ->
            getter(field)
            setter(field, bean.fluentSetters)
            property.itemName?.let { adder(field, it, itemType(property), bean.fluentSetters) }
        }
        equalsAndHashCode(fields)
        toStringOf(fields)
        others()
    }

private fun itemType(property: JavaProperty): CharSequence = requireNotNull(property.type.arguments.singleOrNull()) { "The type of ${property.name} needs one type argument: ${property.type.qualifiedName}" }
