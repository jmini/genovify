package fr.jmini.genovify.core

import java.nio.file.Files
import java.nio.file.Path

/**
 * A generated file.
 *
 * Fails if the content still has a part of a reference, see [References].
 *
 * @property path relative to the source folder, with `/` as separator
 */
public class SourceFile(
    public val path: String,
    public val content: String,
) {
    init {
        References.checkResolved(path, content)
    }

    /** Writes the file if its content is different. Returns whether it was written. */
    public fun writeTo(sourceFolder: Path): Boolean {
        val file = sourceFolder.resolve(path)
        if (Files.exists(file) && Files.readString(file) == content) {
            return false
        }
        file.parent?.let(Files::createDirectories)
        Files.writeString(file, content)
        return true
    }

    override fun toString(): String = content
}
