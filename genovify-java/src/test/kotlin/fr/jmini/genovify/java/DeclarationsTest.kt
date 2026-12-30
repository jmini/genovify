package fr.jmini.genovify.java

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Everything which can be declared in a file or in a type. */
class DeclarationsTest {
    private val pkg = "fixture.declarations"

    @Test
    fun classWithAllKindsOfMembers() =
        assertUpToDate(
            javaClass(pkg, "Repository", modifiers = PUBLIC + ABSTRACT, options = JavaOptions(fileComment = "A license,\non two lines.")) {
                val item = typeParameter("T", "java.lang.Comparable<? super T>", "java.io.Serializable")
                val key = typeParameter("K")
                extends_("java.util.AbstractList<$item>")
                implements_("java.util.RandomAccess", "java.io.Closeable")
                annotation("java.lang.SuppressWarnings", listOf(literal("unused"), literal("serial")))
                annotation("$pkg.Info", "name" to literal("repository"), "links" to listOf(annotationOf("$pkg.Info.Link", literal("a")), annotationOf("$pkg.Info.Link", literal("b"))))
                javadoc(
                    """
            Stores items.

            @param <T> type of the items */
            @see ${type("java.util.Map")}
        """,
                )

                val names = field("NAMES", LIST.of(STRING), modifiers = PRIVATE + STATIC + FINAL, value = "new ${type("java.util.ArrayList")}<>()")
                val items = field("items", LIST.of(item), modifiers = PROTECTED + FINAL)
                field("size", "int", modifiers = VOLATILE) {
                    javadoc("Not used.")
                    annotation("java.lang.Deprecated")
                }
                field("matrix", "int[][]", value = "{ { 1, 2 }, { 3 } }")

                staticInitializer { code("$names.add(${literal("first")});") }
                instanceInitializer { code("matrix[0][0]++;") }

                constructor {
                    annotation("java.lang.SafeVarargs")
                    javadoc("Creates a repository.")
                    val values = parameter("values", "$item...")
                    body { this_("$LIST.of($values)") }
                }
                constructor(modifiers = PROTECTED) {
                    val values = parameter("values", "java.util.Collection<? extends $item>")
                    throws_("java.lang.IllegalStateException")
                    body {
                        super_()
                        code("this.$items = $LIST.copyOf($values);")
                    }
                }

                method("find", modifiers = PUBLIC + ABSTRACT) {
                    val result = typeParameter("R", item)
                    returns = "java.util.Optional<$result>"
                    parameter("key", key) { annotation("$pkg.Info", "name" to literal("key")) }
                    parameter("type", "java.lang.Class<$result>", final = true)
                    throws_("java.io.IOException", "java.util.concurrent.TimeoutException")
                }
                method("nativeCall", returns = "long", modifiers = PRIVATE + STATIC + NATIVE) { }
                method("get", returns = item) {
                    annotation(OVERRIDE)
                    receiver("Repository<$item, $key>")
                    val index = parameter("index", "int")
                    body { return_("$items.get($index)") }
                }
                method("size", returns = "int") {
                    annotation(OVERRIDE)
                    body { return_("$items.size()") }
                }
                method("toString", returns = STRING) {
                    annotation(OVERRIDE)
                    body { return_("super.toString()") }
                }
                method("close", modifiers = PUBLIC + SYNCHRONIZED) {
                    annotation(OVERRIDE)
                    body { }
                }

                comment("Free text")
                code(
                    """
            int free() {
                return 1;
            }
        """,
                )
                comment("The end")
            },
        )

    @Test
    fun annotationType() =
        assertUpToDate(
            javaAnnotationType(pkg, "Info") {
                annotation("java.lang.annotation.Retention", staticImport("java.lang.annotation.RetentionPolicy.RUNTIME"))
                annotation("java.lang.annotation.Target", listOf("TYPE", "PARAMETER", "METHOD", "FIELD").map { staticImport("java.lang.annotation.ElementType.$it") })
                val none = field("NONE", STRING, value = literal(""))
                val link = annotationType("Link") { element("value", STRING) }
                element("name", STRING) { javadoc("The name.") }
                element("description", STRING, default = none)
                element("links", link.array, default = "{}")
            },
        )

    @Test
    fun sealedInterface() =
        assertUpToDate(
            javaInterface(pkg, "Shape", modifiers = PUBLIC + SEALED) {
                val epsilon = field("EPSILON", "double", value = 0.001)
                val circle = type("$pkg.Shape.Circle")
                permits_(circle, "$pkg.Shape.Square", "$pkg.Shape.Empty")
                extends_("java.util.function.DoubleSupplier")

                method("area", returns = "double") { }
                method("isSmall", returns = "boolean", modifiers = DEFAULT) {
                    body { return_("area() < $epsilon") }
                }
                method("unit", returns = self, modifiers = STATIC) {
                    body { return_("new $circle(1)") }
                }
                method("getAsDouble", returns = "double", modifiers = DEFAULT) {
                    annotation(OVERRIDE)
                    body { return_("area()") }
                }

                record_("Circle") {
                    implements_("$pkg.Shape")
                    javadoc("A circle.")
                    val radius = component("radius", "double")
                    compactConstructor {
                        if_("$radius < 0") { throw_("java.lang.IllegalArgumentException", "${literal("Negative radius: ")} + $radius") }
                    }
                    method("area", returns = "double") {
                        annotation(OVERRIDE)
                        body { return_("${staticImport("java.lang.Math.PI")} * $radius * $radius") }
                    }
                }
                class_("Square", modifiers = NON_SEALED) {
                    implements_("$pkg.Shape")
                    val side = field("side", "double", modifiers = PROTECTED)
                    method("area", returns = "double") {
                        annotation(OVERRIDE)
                        body { return_("$side * $side") }
                    }
                }
                enum_("Empty") {
                    implements_("$pkg.Shape")
                    constant("EMPTY")
                    method("area", returns = "double") {
                        annotation(OVERRIDE)
                        body { return_(0) }
                    }
                }
            },
        )

    @Test
    fun enumWithBodies() =
        assertUpToDate(
            javaEnum(pkg, "Operation") {
                implements_("java.util.function.IntBinaryOperator")
                val symbol = field("symbol", "char", modifiers = PRIVATE + FINAL)

                fun operator(
                    name: String,
                    operator: Char,
                ) = constant(name, literal(operator)) {
                    method("applyAsInt", returns = "int") {
                        annotation(OVERRIDE)
                        val left = parameter("left", "int")
                        val right = parameter("right", "int")
                        body { return_("$left $operator $right") }
                    }
                }
                operator("PLUS", '+')
                val minus = operator("MINUS", '-')
                constant("FIRST", literal('1')) {
                    javadoc("Returns the first operand.")
                    annotation("java.lang.Deprecated")
                    method("applyAsInt", returns = "int") {
                        val left = parameter("left", "int")
                        parameter("right", "int")
                        body { return_(left) }
                    }
                }
                constructor {
                    val value = parameter("symbol", "char")
                    body { code("this.$symbol = $value;") }
                }
                method("last", returns = self, modifiers = PUBLIC + STATIC) { body { return_(minus) } }
                method("symbol", returns = "char") { body { return_(symbol) } }
            },
        )

    @Test
    fun simpleTypes() =
        assertUpToDate(
            javaEnum(pkg, "Color") {
                markdownJavadoc("A *color*,\nin Markdown.")
                constant("RED")
                constant("GREEN")
            },
            javaClass(pkg, "Empty", modifiers = PACKAGE_PRIVATE) { },
            javaRecord(pkg, "Pair") {
                val first = typeParameter("A")
                val second = typeParameter("B")
                component("first", first) { annotation("java.lang.Deprecated") }
                component("second", second)
                staticInitializer { }
                constructor {
                    val both = parameter("both", "java.util.Map.Entry<$first, $second>")
                    body { this_("$both.getKey()", "$both.getValue()") }
                }
            },
            javaPackageInfo(pkg) {
                javadoc("Examples of declarations.")
                annotation("java.lang.Deprecated")
            },
        )

    /** Types which are referenced before they are declared, and types with the simple name of another type. */
    @Test
    fun nestedTypes() =
        assertUpToDate(
            javaFile(pkg, "Nesting") {
                class_("Nesting") {
                    extends_("java.util.ArrayList<$pkg.Nesting.List>")
                    field("own", "$pkg.Nesting.List")
                    field("other", "java.util.List<$pkg.Nesting.List.Node>")
                    class_("List") {
                        class_("Node") {
                            field("next", self)
                            interface_("Visitor") {
                                interface_("Child") { }
                                method("visit") { parameter("node", "$pkg.Nesting.List.Node") }
                            }
                        }
                    }
                    class_("Inner", modifiers = PRIVATE) {
                        method("outer", returns = "$pkg.Nesting") { body { return_("Nesting.this") } }
                    }
                }
                class_("Second", modifiers = PACKAGE_PRIVATE) {
                    field("other", "$pkg.Nesting.List.Node")
                }
            },
        )

    @Test
    fun moduleInfo() {
        val module =
            javaModuleInfo("fr.example", open = false) {
                javadoc("A module.")
                annotation("java.lang.Deprecated")
                requires_("java.sql", transitive = true)
                requires_("java.compiler", static = true)
                exports_("fr.example.api")
                exports_("fr.example.spi", "fr.other", "fr.another")
                opens_("fr.example.model", "fr.mapper")
                uses_("java.sql.Driver")
                provides_("java.sql.Driver", "fr.example.FirstDriver", "fr.example.SecondDriver")
            }
        assertThat(module.path).isEqualTo("module-info.java")
        assertThat(module.content).isEqualTo(
            """
            /**
             * A module.
             */
            @java.lang.Deprecated
            module fr.example {
                requires transitive java.sql;
                requires static java.compiler;
                exports fr.example.api;
                exports fr.example.spi to fr.other, fr.another;
                opens fr.example.model to fr.mapper;
                uses java.sql.Driver;
                provides java.sql.Driver with fr.example.FirstDriver, fr.example.SecondDriver;
            }
            """.trimIndent() + "\n",
        )
        assertThat(javaModuleInfo("a.b", open = true) { }.content).isEqualTo("open module a.b {\n}\n")
    }

    @Test
    fun orderOfTheModifiers() {
        assertThat("${FINAL + STATIC + PUBLIC + STATIC}").isEqualTo("public static final")
        assertThat("${PACKAGE_PRIVATE + FINAL}").isEqualTo("final")
        assertThat(STATIC + PUBLIC).isEqualTo(PUBLIC + STATIC).isNotEqualTo(PUBLIC)
        assertThat("$PACKAGE_PRIVATE").isEmpty()
    }
}
