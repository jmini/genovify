package fr.jmini.genovify.core

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries

/**
 * Folders which contain only generated files: writes the new files, and deletes the ones of a previous run.
 *
 * Only a file directly in one of the folders, with the same extension as a generated file, is deleted. The sub folders and the other
 * files stay.
 *
 * @param folders relative to the source folder, with `/` as separator
 */
public class GeneratedFolders(
    private val sourceFolder: Path,
    private val folders: Set<String>,
) {
    init {
        val root = sourceFolder.normalize()
        folders.forEach {
            val folder = root.resolve(it).normalize()
            require(it.isNotBlank() && folder != root && folder.startsWith(root)) { "The generated folder '$it' must be a sub folder of the source folder" }
        }
    }

    /** Fails before the first change if a file is not directly in one of the folders. */
    public fun write(files: List<SourceFile>): GeneratedChanges {
        val generated = folders.map { sourceFolder.resolve(it).normalize() }
        val expected = files.map { sourceFolder.resolve(it.path).normalize() }
        val outside = files.filterIndexed { i, _ -> expected[i].parent !in generated }
        require(outside.isEmpty()) { "Some files are outside of $folders: ${outside.map { it.path }}" }

        val extensions = expected.map { it.extension }.toSet()
        val old =
            generated
                .distinct()
                .filter { it.isDirectory() }
                .flatMap { it.listDirectoryEntries() }
                .filter { it.isRegularFile() && it.extension in extensions && it !in expected }
                .sorted()
        // Before writing: without difference between upper and lower case, an old file can be the same as a new one
        old.forEach(Files::delete)
        return GeneratedChanges(
            generated = files.map { it.path },
            written = files.filter { it.writeTo(sourceFolder) }.map { it.path },
            deleted = old.map { sourceFolder.normalize().relativize(it).joinToString("/") },
        )
    }
}

/**
 * What [GeneratedFolders.write] did, with paths relative to the source folder.
 *
 * @property generated all the generated files
 * @property written the ones which are new or different
 * @property deleted the files of a previous run
 */
public class GeneratedChanges(
    public val generated: List<String>,
    public val written: List<String>,
    public val deleted: List<String>,
) {
    /** For the output of a program: `12 files generated, 2 written, 1 deleted` */
    override fun toString(): String = "${generated.size} files generated, ${written.size} written, ${deleted.size} deleted"
}
