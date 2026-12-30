package fr.jmini.genovify.java.guide

import fr.jmini.genovify.core.chain
import fr.jmini.genovify.java.ClassCreator
import fr.jmini.genovify.java.DEFAULT
import fr.jmini.genovify.java.FINAL
import fr.jmini.genovify.java.JavaBlock
import fr.jmini.genovify.java.JavaOptions
import fr.jmini.genovify.java.PRIVATE
import fr.jmini.genovify.java.PUBLIC
import fr.jmini.genovify.java.STATIC
import fr.jmini.genovify.java.Variable
import fr.jmini.genovify.java.annotationOf
import fr.jmini.genovify.java.argumentLines
import fr.jmini.genovify.java.array
import fr.jmini.genovify.java.javaClass
import fr.jmini.genovify.java.javaEnum
import fr.jmini.genovify.java.javaInterface
import fr.jmini.genovify.java.javaPackageInfo
import fr.jmini.genovify.java.javaRecord
import fr.jmini.genovify.java.javadocText
import fr.jmini.genovify.java.literal
import fr.jmini.genovify.java.staticImport
import fr.jmini.genovify.java.textBlock
import fr.jmini.genovify.java.type
import fr.jmini.genovify.testing.GeneratedFiles
import org.junit.jupiter.api.Test
import java.nio.file.Path

// tag::types[]
private val STRING = type("java.lang.String")
private val LIST = type("java.util.List")
private val ACCOUNT = type("fixture.model.Account")
private val SERVICE = type("fixture.model.AccountService")
private val NOT_FOUND = type("fixture.model.NotFoundException")
// end::types[]

/** The examples of `docs/java-dsl.adoc` and `docs/integration.adoc`, which include the regions between the tags. */
class UserGuideTest {
    private val sources = Path.of("src/fixture/java")

    @Test
    fun accountReader() {
        GeneratedFiles.assertUpToDate(sources, accountReaderFile())
    }

    // tag::first[]
    private fun accountReaderFile() =
        javaClass("fixture.guide", "AccountReader") {
            method("load", returns = ACCOUNT) {
                val service = parameter("accountService", SERVICE)
                val id = parameter("id", STRING)
                body {
                    val account = localVar("account", ACCOUNT, "$service.read($id)")
                    if_("$account == null") {
                        throw_(NOT_FOUND, id)
                    }
                    return_(account)
                }
            }
        }
    // end::first[]

    // tag::macro[]

    /** Throws a `NotFoundException` when the variable is null. */
    context(block: JavaBlock)
    private fun Variable.standardNullCheck(id: Any) {
        block.if_("$this == null") {
            throw_(NOT_FOUND, id)
        }
    }
    // end::macro[]

    @Test
    fun macros() =
        GeneratedFiles.assertUpToDate(
            sources,
            javaClass("fixture.guide", "Macros") {
                // tag::macro-usage[]
                method("load", returns = ACCOUNT) {
                    val service = parameter("accountService", SERVICE)
                    val id = parameter("id", STRING)
                    body {
                        val found = localVar("account", ACCOUNT, "$service.read($id)")
                        found.standardNullCheck(id)
                        return_(found)
                    }
                }
                // end::macro-usage[]
                method("loadAll", returns = LIST.of(ACCOUNT)) {
                    val service = parameter("accountService", SERVICE)
                    val ids = parameter("ids", LIST.of(STRING))
                    body {
                        return_(
                            collect(ids, "java.lang.String", ACCOUNT) { id ->
                                val found = localVar("account", ACCOUNT, "$service.read($id)")
                                found.standardNullCheck(id)
                                found
                            },
                        )
                    }
                }
                constant("DEFAULT_ID", literal("1"))
            },
        )

    // tag::macro-block[]

    /** Fills a list in a loop, and returns the variable of the list. */
    private fun JavaBlock.collect(
        items: Any,
        itemType: CharSequence,
        resultType: CharSequence,
        convert: JavaBlock.(Variable) -> Any,
    ): Variable {
        val result = localVar(uniqueName("result"), LIST.of(resultType), "new ${type("java.util.ArrayList")}<>()")
        forEach(uniqueName("item"), itemType, items) { item ->
            code("$result.add(${convert(item)});")
        }
        return result
    }
    // end::macro-block[]

    // tag::macro-class[]
    private fun ClassCreator.constant(
        name: String,
        value: String,
    ) = field(name, STRING, value, modifiers = PUBLIC + STATIC + FINAL)
    // end::macro-class[]

    // tag::class[]
    private val box =
        javaClass("fixture.guide", "Box", modifiers = PUBLIC + FINAL) {
            val content = typeParameter("T", "java.lang.Comparable<T>")
            implements_("java.lang.Comparable<Box<$content>>")
            javadoc("Contains a value.")

            val value = field("value", content, modifiers = PRIVATE + FINAL)
            constructor {
                val parameter = parameter("value", content)
                body { code("this.$value = $parameter;") }
            }
            method("compareTo", returns = "int") {
                annotation("java.lang.Override")
                val other = parameter("other", "Box<$content>")
                body { return_("$value.compareTo($other.$value)") }
            }
            method("map", modifiers = PUBLIC + STATIC) {
                val from = typeParameter("A", "java.lang.Comparable<A>")
                val to = typeParameter("B", "java.lang.Comparable<B>")
                returns = "Box<$to>"
                val box = parameter("box", "Box<$from>")
                val function = parameter("function", "java.util.function.Function<$from, $to>")
                body { return_("new Box<>($function.apply($box.$value))") }
            }
        }
    // end::class[]

    // tag::enum[]
    private val level =
        javaEnum("fixture.guide", "Level") {
            val code = field("code", "int", modifiers = PRIVATE + FINAL)
            constant("LOW", 1) { javadoc("The default.") }
            constant("HIGH", 2)
            constructor {
                val parameter = parameter("code", "int")
                body { code("this.$code = $parameter;") }
            }
            method("code", returns = "int") { body { return_(code) } }
        }
    // end::enum[]

    // tag::record[]
    private val range =
        javaRecord("fixture.guide", "Range") {
            val start = component("start", "int")
            val end = component("end", "int")
            compactConstructor {
                if_("$start > $end") { throw_("java.lang.IllegalArgumentException", literal("start is after end")) }
            }
        }
    // end::record[]

    // tag::interface[]
    private val named =
        javaInterface("fixture.guide", "Named") {
            method("name", returns = STRING) { }
            method("displayName", returns = STRING, modifiers = DEFAULT) {
                body { return_("name().toUpperCase()") }
            }
            // The type declared here is a variable of the generator, as the variables are
            val anonymous =
                record_("Anonymous") {
                    component("name", STRING)
                    implements_("fixture.guide.Named")
                }
            method("unknown", returns = "fixture.guide.Named", modifiers = STATIC) {
                body { return_("new $anonymous(${literal("?")})") }
            }
        }
    // end::interface[]

    // tag::package-info[]
    private val packageInfo =
        javaPackageInfo("fixture.guide") {
            javadoc("Examples of the user guide.")
        }
    // end::package-info[]

    @Test
    fun kindsOfTypes() = GeneratedFiles.assertUpToDate(sources, box, level, range, named, packageInfo)

    @Test
    fun javadoc() =
        GeneratedFiles.assertUpToDate(
            sources,
            javaInterface("fixture.guide", "AccountFinder") {
                // tag::javadoc[]
                val description = "Finds the accounts of the team R&D with a balance < 0."
                method("find", returns = LIST.of(ACCOUNT)) {
                    val limit = parameter("limit", "int")
                    javadoc("${javadocText(description)}\n\n@param $limit ${javadocText("a value > 0")}")
                }
                // end::javadoc[]
            },
        )

    @Test
    fun annotations() =
        GeneratedFiles.assertUpToDate(
            sources,
            javaClass("fixture.guide", "Annotations") {
                // tag::annotations[]
                annotation("java.lang.Deprecated", "since" to literal("2"), "forRemoval" to true)
                annotation("java.lang.SuppressWarnings", listOf(literal("unused"), literal("rawtypes")))
                field("name", STRING) { annotation("fixture.declarations.Info", "name" to literal("a"), "links" to annotationOf("fixture.declarations.Info.Link", literal("b"))) }
                // end::annotations[]
                // tag::type-annotations[]
                field("entry", "@fixture.model.Nullable java.util.Map.Entry<java.lang.String, @fixture.model.Nullable java.lang.Integer>")
                // end::type-annotations[]
            },
        )

    @Test
    fun statements() =
        GeneratedFiles.assertUpToDate(
            sources,
            javaClass("fixture.guide", "Statements") {
                method("statements", modifiers = PUBLIC + STATIC, returns = "int") {
                    throws_("java.io.IOException")
                    val values = parameter("values", LIST.of("java.lang.Object"))
                    body {
                        val total = localVar("total", "int", 0)
                        // tag::if[]
                        val cases = if_("$values == null") { return_(-1) }
                        listOf(1, 2).forEach { size ->
                            cases.elseIf("$values.size() == $size") { code("$total += $size;") }
                        }
                        cases.else_ { code("$total++;") }
                        // end::if[]
                        // tag::instanceof[]
                        ifInstanceOf("$values.get(0)", STRING, "text") { text -> code("$total += $text.length();") }
                        // end::instanceof[]
                        // tag::loops[]
                        val outer = label("outer")
                        forEach("value", "java.lang.Object", values, label = outer) { value ->
                            for_("i", "int", 0, { "$it < 10" }, { "$it++" }) { i ->
                                if_("$value.equals($i)") { continue_(outer) }
                            }
                        }
                        while_("$total > 100") { code("$total--;") }
                        // end::loops[]
                        // tag::try[]
                        tryWith {
                            val reader = resource("reader", "java.io.Reader", "new ${type("java.io.StringReader")}(${literal("a")})")
                            body { code("$total += $reader.read();") }
                        }.catch_("e", "java.io.IOException | java.lang.IllegalStateException") { e ->
                            throw_("java.lang.RuntimeException", e)
                        }
                        // end::try[]
                        // tag::switch[]
                        return_(
                            switchOf("$total % 3") {
                                caseOf(0, value = total)
                                case_(1) {
                                    val half = localVar("half", "int", "$total / 2")
                                    yield_(half)
                                }
                                defaultOf(-1)
                            },
                        )
                        // end::switch[]
                    }
                }
            },
        )

    @Test
    fun expressions() =
        GeneratedFiles.assertUpToDate(
            sources,
            javaClass("fixture.guide", "Expressions") {
                method("expressions", modifiers = PUBLIC + STATIC, returns = LIST.of(STRING)) {
                    val accounts = parameter("accounts", LIST.of(ACCOUNT))
                    body {
                        // tag::lambda[]
                        val ids =
                            localVar(
                                "ids",
                                LIST.of(STRING),
                                chain(
                                    "$accounts.stream()",
                                    "map($ACCOUNT::id)",
                                    "filter(${lambdaOf("id") { "!$it.isEmpty()" }})",
                                    "map(${lambda("id") { id ->
                                        val trimmed = localVar("trimmed", STRING, "$id.trim()")
                                        return_("$trimmed + ${literal("!")}")
                                    }})",
                                    "collect(${staticImport("java.util.stream.Collectors.toList")}())",
                                ),
                            )
                        // end::lambda[]
                        // tag::anonymous[]
                        code(
                            "$ids.sort(${anonymousClass("java.util.Comparator<$STRING>") {
                                method("compare", returns = "int") {
                                    annotation("java.lang.Override")
                                    val a = parameter("a", STRING)
                                    val b = parameter("b", STRING)
                                    body { return_("$b.compareTo($a)") }
                                }
                            }});",
                        )
                        // end::anonymous[]
                        // tag::literals[]
                        localVar("quoted", STRING, literal("C:\\temp \"x\""))
                        localVar("big", "long", literal(10_000_000_000))
                        localVar("unit", "java.util.concurrent.TimeUnit", literal(java.util.concurrent.TimeUnit.DAYS))
                        localVar("primes", "int[]", array(listOf(2, 3, 5)))
                        localVar("query", STRING, textBlock("SELECT *\nFROM account\n"))
                        // end::literals[]
                        // tag::lines[]
                        val units = localVar("units", LIST.of(STRING), "$LIST.of(${argumentLines(listOf("day", "hour").map(::literal))})")
                        localVar("upperCase", LIST.of(STRING), chain("$units.stream()", "map($STRING::toUpperCase)", "toList()"))
                        // end::lines[]
                        // tag::free-text[]
                        comment("Free text, for what the DSL does not have")
                        code(
                            """
                    $ids.removeIf(
                            String::isBlank);
                """,
                        )
                        // end::free-text[]
                        return_(ids)
                    }
                }
            },
        )

    // tag::conflicts[]
    private val conflicts =
        javaClass("fixture.guide", "Conflicts", options = JavaOptions(finalVariables = true, fileComment = "Generated, do not edit.")) {
            field("first", LIST)
            field("second", "java.awt.List")
            field("mine", "fixture.model.Integer")
            field("theirs", "java.lang.Integer")
        }
    // end::conflicts[]

    @Test
    fun conflicts() = GeneratedFiles.assertUpToDate(sources, conflicts)
}
