package fr.jmini.genovify.core

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class GeneratedFoldersTest {
    @TempDir
    lateinit var folder: Path

    private fun existing(path: String) = folder.resolve(path).also { Files.createDirectories(it.parent) }.also { Files.writeString(it, "old") }

    @Test
    fun writesTheNewFilesAndDeletesTheOldOnes() {
        existing("com/api/Same.java")
        val old = listOf(existing("com/api/Old.java"), existing("com/model/Old.java"))
        val kept = listOf("com/Manual.java", "com/api/readme.md", "com/api/sub/Manual.java", "com/other/Manual.java").map(::existing)

        val changes =
            GeneratedFolders(folder, setOf("com/api", "com/model"))
                .write(listOf(SourceFile("com/api/Same.java", "old"), SourceFile("com/model/New.java", "new")))

        assertThat(changes.generated).containsExactly("com/api/Same.java", "com/model/New.java")
        assertThat(changes.written).containsExactly("com/model/New.java")
        assertThat(changes.deleted).containsExactly("com/api/Old.java", "com/model/Old.java")
        assertThat(changes).hasToString("2 files generated, 1 written, 2 deleted")
        assertThat(folder.resolve("com/model/New.java")).hasContent("new")
        assertThat(old).allSatisfy { assertThat(it).doesNotExist() }
        assertThat(kept).allSatisfy { assertThat(it).hasContent("old") }
    }

    /** On a file system without difference between upper and lower case, it is the same file. */
    @Test
    fun renamedWithAnotherCase() {
        existing("api/City.java")
        GeneratedFolders(folder, setOf("api")).write(listOf(SourceFile("api/CITY.java", "new")))
        assertThat(folder.resolve("api")).isDirectoryContaining { it.fileName.toString() == "CITY.java" }
        assertThat(folder.resolve("api/CITY.java")).hasContent("new")
        assertThat(folder.resolve("api").toFile().list()).hasSize(1)
    }

    @Test
    fun aMistakeChangesNothing() {
        val old = existing("api/Old.java")
        assertThatIllegalArgumentException()
            .isThrownBy { GeneratedFolders(folder, setOf("api")).write(listOf(SourceFile("api/A.java", ""), SourceFile("other/B.java", ""))) }
            .withMessage("Some files are outside of [api]: [other/B.java]")
        assertThat(old).exists()
        assertThat(folder.resolve("api/A.java")).doesNotExist()
        listOf("", ".", "..", "api/..", "/").forEach {
            assertThatIllegalArgumentException().isThrownBy { GeneratedFolders(folder, setOf(it)) }.withMessageContaining("must be a sub folder")
        }
    }
}
