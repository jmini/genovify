package fr.jmini.genovify.testing

import fr.jmini.genovify.core.GeneratedFolders
import fr.jmini.genovify.core.SourceFile
import java.nio.file.Path

/**
 * Compares generated files with a source folder in a test.
 *
 * On a difference the file is updated, **then** the test fails: review the change with git, the next run passes.
 */
public object GeneratedFiles {
    /** Updates the files which are different, and fails if there are some. */
    public fun assertUpToDate(
        sourceFolder: Path,
        vararg files: SourceFile,
    ): Unit = fail(files.filter { it.writeTo(sourceFolder) }.map { "updated: ${it.path}" })

    /**
     * Same as [assertUpToDate], and **deletes** the files of a previous run, with the rule of [GeneratedFolders]: the files with the same
     * extension as a generated file, in [generatedFolder] and in each of its sub folders which has a generated file. The other sub folders
     * and the other files stay.
     *
     * @param generatedFolder relative to the source folder
     * @param files all the generated files, in this folder or its sub folders
     */
    public fun assertFolderUpToDate(
        sourceFolder: Path,
        generatedFolder: String,
        files: List<SourceFile>,
    ) {
        val root = sourceFolder.normalize()
        val folder = root.resolve(generatedFolder).normalize()
        val expected = files.map { root.resolve(it.path).normalize() }
        require(generatedFolder.isNotBlank() && folder != root) { "The generated folder must be a sub folder of the source folder" }
        require(expected.all { it.startsWith(folder) }) { "Some files are outside of $generatedFolder: ${files.map { it.path }}" }

        val folders = (files.map { it.path.substringBeforeLast('/') } + generatedFolder).toSet()
        val changes = GeneratedFolders(sourceFolder, folders).write(files)
        fail(changes.written.map { "updated: $it" } + changes.deleted.map { "deleted: $it" })
    }

    private fun fail(changes: List<String>) {
        if (changes.isNotEmpty()) {
            throw AssertionError("Generated files were not up to date, review the changes and run the test again:\n" + changes.joinToString("\n"))
        }
    }
}
