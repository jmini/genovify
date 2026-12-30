package fr.jmini.genovify.java

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.junit.jupiter.api.Test

/** How the types are written in the file. */
class ImportsTest {
    /** The imports, then the types of the fields. */
    private fun fields(
        vararg types: CharSequence,
        options: JavaOptions = JavaOptions(),
        before: JavaFileCreator.() -> Unit = {},
    ): List<String> =
        javaFile("p", "A", options) {
            before()
            class_("A") { types.forEachIndexed { index, type -> field("f$index", type, modifiers = PACKAGE_PRIVATE) } }
        }.content.lines().map { it.trim() }.filter { it.startsWith("import") || it.matches(Regex(".* f\\d+;")) }.map { it.replace(Regex(" f\\d+;"), "") }

    @Test
    fun simpleNames() {
        assertThat(fields("java.util.List<? extends java.util.Map.Entry<java.lang.String, p.B[]>>", "int", "T", "java.util.List"))
            .containsExactly("import java.util.List;", "import java.util.Map;", "List<? extends Map.Entry<String, B[]>>", "int", "T", "List")
    }

    @Test
    fun theFirstOfTwoTypesIsImported() {
        assertThat(fields("java.util.List", "java.awt.List")).containsExactly("import java.util.List;", "List", "java.awt.List")
        assertThat(fields("java.awt.List", "java.util.List")).containsExactly("import java.awt.List;", "List", "java.util.List")
    }

    /** Free text can use these types with their simple name. */
    @Test
    fun typesWithoutImportHavePriority() {
        assertThat(fields("other.Integer", "java.lang.Integer")).containsExactly("other.Integer", "Integer")
        assertThat(fields("other.B", "p.B")).containsExactly("other.B", "B")
        assertThat(fields("java.lang.Integer", "p.Integer")).containsExactly("java.lang.Integer", "Integer")
        assertThat(fields("other.B", "B")).containsExactly("other.B", "B")
    }

    @Test
    fun declaredTypesHavePriority() {
        assertThat(fields("other.A", "p.A", "java.util.List") { class_("List", modifiers = PACKAGE_PRIVATE) }).containsExactly("other.A", "A", "java.util.List")
        val file =
            javaClass("p", "A") {
                field("other", "other.T")
                method("m") {
                    val t = typeParameter("T")
                    parameter("t", t)
                    body { class_("Local") { field("o", "other.Local") } }
                }
            }
        assertThat(file.content)
            .contains("private other.T other;")
            .contains("public <T> void m(T t)")
            .contains("class Local {")
            .contains("private other.Local o;")
            .doesNotContain("import")
    }

    @Test
    fun memberTypesWithoutPackage() {
        assertThat(fields("Other.Item", "x.Other", "x.Item")).containsExactly("import x.Item;", "Other.Item", "x.Other", "Item")
    }

    @Test
    fun memberTypesAreWrittenWithTheirTopLevelType() {
        assertThat(fields("x.One.Builder", "x.Two.Builder", "x.One")).containsExactly("import x.One;", "import x.Two;", "One.Builder", "Two.Builder", "One")
        assertThat(fields("p.Other.Item", "java.lang.Thread.State", "x.A.B.C")).containsExactly("Other.Item", "Thread.State", "x.A.B.C")
        assertThat(fields("x.List", "java.util.List.Item")).containsExactly("import x.List;", "List", "java.util.List.Item")
        assertThat(fields("x.lower", "x.y.lower.Item")).containsExactly("import x.lower;", "import x.y.lower.Item;", "lower", "Item")
    }

    @Test
    fun annotationsOfTypes() {
        assertThat(fields("java.util.List", "@x.N java.awt.List", "@x.N java.util.List<@x.N java.awt.List>", "java.util.List<? extends @x.N java.awt.List>[]"))
            .containsExactly("import java.util.List;", "import x.N;", "List", "java.awt.@N List", "@N List<java.awt.@N List>", "List<? extends java.awt.@N List>[]")
        assertThat(fields("@x.N @x.M java.util.Map.Entry<@x.N T, int[]>", "@x.N int", "java.lang.String @x.N []"))
            .containsExactly("import java.util.Map;", "import x.M;", "import x.N;", "Map.@N @M Entry<@N T, int[]>", "@N int", "String @N []")
        val size = annotationOf("x.Size", "message" to literal("a) \"b.C\""), "groups" to annotationOf("x.G", 1))
        assertThat(fields(type("$size ${type("java.util.Map.Entry")}")).last()).endsWith(" Entry").startsWith("Map.@Size(message = ")
        assertThat(type("@x.N java.awt.List").qualifiedName).isEqualTo("@x.N java.awt.List")
        assertThat(type("@x.N java.awt.List").simpleName).isEqualTo("List")
    }

    @Test
    fun longAnnotation() {
        val values = List(5000) { annotationOf("x.Item", "name" to literal("a (\"$it\")"), "type" to "${type("y.B")}.class") }
        val file = javaClass("p", "A") { field("a", "@x.N java.util.Map.Entry") { annotation("x.Items", arrayLines(values)) } }
        assertThat(file.content).contains("@Item(name = \"a (\\\"4999\\\")\", type = B.class)\n    })\n    private Map.@N Entry a;")
    }

    /** It can be an annotation which is not allowed on a type: it stays before the qualified name. */
    @Test
    fun annotationsOfDeclarations() {
        val file =
            javaClass("p", "A") {
                method("m") {
                    parameter("e", "java.util.Map.Entry") { annotation("x.Id") }
                    body { }
                }
            }
        assertThat(file.content).contains("m(@Id Map.Entry e)")
    }

    @Test
    fun reservedNames() {
        assertThat(
            fields("java.lang.Integer", "java.util.List") {
                reserve("Integer")
                reserve("List")
            },
        ).containsExactly("java.lang.Integer", "java.util.List")
    }

    @Test
    fun unusedTypeIsNotImported() {
        val list = type("java.util.List")
        val file = javaClass("p", "A") { method("m") { body { list.of("a.B").toString() } } }
        assertThat(file.content).doesNotContain("import")
    }

    @Test
    fun defaultPackage() {
        val file =
            javaFile("", "A") {
                class_("A") {
                    val inner = class_("B")
                    field("a", "A")
                    field("b", inner)
                    field("c", "java.util.List")
                }
            }
        assertThat(file.path).isEqualTo("A.java")
        assertThat(file.content).startsWith("import java.util.List;\n\npublic class A {").contains("private A a;", "private B b;", "private List c;")
    }

    @Test
    fun staticImports() {
        val file =
            javaClass("p", "A") {
                method("mine") { body { } }
                method("m") {
                    body {
                        listOf("x.One.first", "x.Two.first", "x.One.mine", "x.One.first", "java.lang.Math.PI").forEach { code("${staticImport(it)};") }
                    }
                }
            }
        assertThat(file.content)
            .contains("import static java.lang.Math.PI;\nimport static x.One.first;\n\nimport x.One;\nimport x.Two;\n")
            .contains("        first;\n        Two.first;\n        One.mine;\n        first;\n        PI;\n")
        assertThatIllegalArgumentException().isThrownBy { staticImport("first") }
    }

    @Test
    fun groups() {
        val types = arrayOf("org.B", "org.A1", "java.util.List", "a.C", "javax.D", "com.E", "javafx.F")
        assertThat(imports(JavaOptions(), *types)).isEqualTo(
            "import static x.Y.z;\n\nimport java.util.List;\n\nimport javax.D;\n\nimport org.A1;\nimport org.B;\n\nimport com.E;\n\nimport a.C;\nimport javafx.F;",
        )
        assertThat(imports(JavaOptions(importGroups = emptyList(), staticImportsFirst = false), *types)).isEqualTo(
            "import a.C;\nimport com.E;\nimport java.util.List;\nimport javafx.F;\nimport javax.D;\nimport org.A1;\nimport org.B;\n\nimport static x.Y.z;",
        )
    }

    private fun imports(
        options: JavaOptions,
        vararg types: String,
    ) = javaClass("p", "A", options = options) {
        types.forEachIndexed { index, type -> field("f$index", type, value = staticImport("x.Y.z")) }
    }.content.substringAfter("package p;\n\n").substringBefore("\n\npublic class")

    @Test
    fun typeProperties() {
        val type = type("java.util.Map.Entry<java.lang.String, int[]>[]")
        assertThat(type.qualifiedName).isEqualTo("java.util.Map.Entry<java.lang.String, int[]>[]")
        assertThat(type.raw).isEqualTo(type("java.util.Map.Entry")).hasSameHashCodeAs(type("java.util.Map.Entry"))
        assertThat(type.simpleName).isEqualTo("Entry")
        assertThat(type("a.B...").raw).isEqualTo(type("a.B"))
        assertThat(type(String::class)).isEqualTo(type("java.lang.String")).isEqualTo(type(String::class.java))
        assertThat(type(Int::class)).isEqualTo(type("int"))
        assertThat(type(Map.Entry::class).of("java.lang.String", type("int").array).array).isEqualTo(type)
        assertThatIllegalArgumentException().isThrownBy { type(object {}.javaClass) }
    }

    @Test
    fun memberOfAType() {
        assertThat(type("java.util.Map").member("Entry")).isEqualTo(type("java.util.Map.Entry"))
        assertThat(type("java.util.Map<A, B>[]").member("Entry")).isEqualTo(type("java.util.Map.Entry"))
        assertThat(fields(type("x.One").member("Builder"), type("A").member("Item"))).containsExactly("import x.One;", "One.Builder", "A.Item")
    }

    @Test
    fun typeArguments() {
        fun arguments(type: String) = type(type).arguments.map { it.qualifiedName }
        assertThat(arguments("java.util.List")).isEmpty()
        assertThat(arguments("int[]")).isEmpty()
        assertThat(arguments("java.util.List<x.B>[]")).containsExactly("x.B")
        assertThat(arguments("java.util.Map<java.util.Map<x.A, x.B>, ? extends x.C[]>")).containsExactly("java.util.Map<x.A, x.B>", "? extends x.C[]")
        assertThat(type("java.util.List<x.B>").arguments).containsExactly(type("x.B"))
        // The text of an annotation has the same characters
        val size = annotationOf("x.Size", "message" to literal("a, <b> (\"c\""), "groups" to annotationOf("x.G", 1))
        val annotated = type("$size java.util.Map<$size x.Item, x.B>")
        assertThat(annotated.arguments).containsExactly(type("$size x.Item"), type("x.B"))
        assertThat(fields(annotated.arguments.first())).contains("import x.Item;", "import x.Size;")
    }
}
