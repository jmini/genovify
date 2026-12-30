package fr.jmini.genovify.java.beans

import fr.jmini.genovify.java.ClassCreator
import fr.jmini.genovify.java.JavaBlock
import fr.jmini.genovify.java.JavaType
import fr.jmini.genovify.java.Modifiers
import fr.jmini.genovify.java.PUBLIC
import fr.jmini.genovify.java.Variable
import fr.jmini.genovify.java.literal
import fr.jmini.genovify.java.type

/*
 * The usual members of a class, to use one by one. They only use the public functions of the DSL: write your own the same way.
 */

/** `getName()`, or `isName()` for a `boolean`. */
public fun ClassCreator.getter(field: Variable) {
    val prefix = if (field.type.qualifiedName == "boolean") "is" else "get"
    method(prefix + field.name.capitalized(), returns = field.type) { body { return_("this.$field") } }
}

/** `setName(name)`. @param fluent whether it returns `this` */
public fun ClassCreator.setter(
    field: Variable,
    fluent: Boolean = false,
) {
    fluentMethod("set" + field.name.capitalized(), field.name, field.type, fluent) { code("this.$field = $it;") }
}

/** `addItem(item)` for a field with a collection. */
public fun ClassCreator.adder(
    field: Variable,
    itemName: String,
    itemType: CharSequence,
    fluent: Boolean = false,
) {
    fluentMethod("add" + itemName.capitalized(), itemName, itemType, fluent) { code("this.$field.add($it);") }
}

/** A constructor with a parameter for each field. */
public fun ClassCreator.constructorOf(
    fields: List<Variable>,
    modifiers: Modifiers = PUBLIC,
) {
    constructor(modifiers) {
        val parameters = fields.map { parameter(it.name, it.type) }
        body { fields.zip(parameters).forEach { (field, parameter) -> code("this.$field = $parameter;") } }
    }
}

/** `equals` and `hashCode`, comparing the class and the fields. */
public fun ClassCreator.equalsAndHashCode(fields: List<Variable>) {
    val self = self
    method("hashCode", returns = "int") {
        annotation(OVERRIDE)
        body { return_("$OBJECTS.hash(${fields.joinToString { if (it.type.isArray()) "$ARRAYS.${deep(it.type, "HashCode")}(this.$it)" else "this.$it" }})") }
    }
    method("equals", returns = "boolean") {
        annotation(OVERRIDE)
        val obj = parameter("obj", "java.lang.Object")
        body {
            if_("this == $obj") { return_(true) }
            if_("$obj == null || getClass() != $obj.getClass()") { return_(false) }
            if (fields.isEmpty()) {
                return_(true)
            } else {
                val other = localVar("other", self, "($self) $obj")
                return_(fields.joinToString("\n        && ") { sameValue(it.type, "this.$it", "$other.$it") })
            }
        }
    }
}

/** `toString`, as `Name [first=1, second=2]`. */
public fun ClassCreator.toStringOf(fields: List<Variable>) {
    val name = self.simpleName
    method("toString", returns = "java.lang.String") {
        annotation(OVERRIDE)
        val values =
            fields.mapIndexed { index, field ->
                val value = if (field.type.isArray()) "$ARRAYS.${deep(field.type, "ToString")}(this.$field)" else "this.$field"
                "${literal((if (index == 0) "$name [" else ", ") + "$field=")} + $value"
            }
        body { return_(if (values.isEmpty()) literal("$name []") else values.joinToString(" + ") + " + ${literal("]")}") }
    }
}

private const val OVERRIDE = "java.lang.Override"
private val OBJECTS = type("java.util.Objects")
private val ARRAYS = type("java.util.Arrays")
private val PRIMITIVES = setOf("boolean", "byte", "char", "short", "int", "long")

private fun ClassCreator.fluentMethod(
    name: String,
    parameter: String,
    type: CharSequence,
    fluent: Boolean,
    content: JavaBlock.(Variable) -> Unit,
) {
    method(name, returns = if (fluent) self else "void") {
        val value = parameter(parameter, type)
        body {
            content(value)
            if (fluent) return_("this")
        }
    }
}

private fun sameValue(
    type: JavaType,
    a: String,
    b: String,
): String =
    when (type.qualifiedName) {
        in PRIMITIVES -> "$a == $b"
        "float" -> "${type("java.lang.Float")}.compare($a, $b) == 0"
        "double" -> "${type("java.lang.Double")}.compare($a, $b) == 0"
        else -> if (type.isArray()) "$ARRAYS.${deep(type, "Equals")}($a, $b)" else "$OBJECTS.equals($a, $b)"
    }

private fun JavaType.isArray() = qualifiedName.endsWith("[]")

/** The `deep` methods of `Arrays` do not accept an array of primitives. */
private fun deep(
    type: JavaType,
    method: String,
): String {
    val item = type.qualifiedName.removeSuffix("[]")
    val primitive = item in PRIMITIVES || item == "float" || item == "double"
    return if (primitive) method.replaceFirstChar(Char::lowercase) else "deep$method"
}

internal fun String.capitalized() = replaceFirstChar(Char::uppercase)
