package fixture

import com.caoccao.javet.interop.V8Host
import com.caoccao.javet.interop.V8Runtime
import com.caoccao.javet.values.reference.V8ValueObject
import java.io.File
import java.net.JarURLConnection
import java.util.Properties
import java.util.jar.JarFile

/** The TypeScript compiler, run in V8 without Node.js. The files are in memory. */
class TypeScriptCompiler : AutoCloseable {
    private val runtime: V8Runtime = V8Host.getV8Instance().createV8Runtime()

    init {
        runtime.getExecutor("var module = { exports: {} }; var files = {};").executeVoid()
        val folder = "META-INF/resources/webjars/typescript/${version()}/lib"
        val script = checkNotNull(javaClass.classLoader.getResource("$folder/typescript.js"))
        JarFile(File((script.openConnection() as JarURLConnection).jarFileURL.toURI())).use { content ->
            fun read(name: String) = content.getInputStream(content.getEntry(name)).use { it.readBytes().decodeToString() }
            runtime.getExecutor(read("$folder/typescript.js")).executeVoid()
            val libraries =
                content
                    .entries()
                    .toList()
                    .map { it.name }
                    .filter { it.matches(Regex("$folder/lib\\..*\\.d\\.ts")) }
            add(libraries.associate { "/lib/${it.substringAfterLast('/')}" to read(it) })
        }
        runtime.getExecutor(checkNotNull(javaClass.getResource("/check.js")).readText()).executeVoid()
    }

    /**
     * @param files the content by path, `/account/model/account.ts`
     * @return the errors, with the path and the line
     */
    fun check(files: Map<String, String>): List<String> {
        add(files)
        return runtime.globalObject
            .invokeString("check", files.keys.joinToString("\n"))
            .lines()
            .filter { it.isNotEmpty() }
    }

    override fun close() = runtime.close()

    private fun add(files: Map<String, String>) = runtime.globalObject.get<V8ValueObject>("files").use { target -> files.forEach { (path, content) -> target.set(path, content) } }

    private fun version(): String =
        Properties()
            .apply { checkNotNull(TypeScriptCompiler::class.java.getResourceAsStream("/META-INF/maven/org.webjars.npm/typescript/pom.properties")).use(::load) }
            .getProperty("version")
}
