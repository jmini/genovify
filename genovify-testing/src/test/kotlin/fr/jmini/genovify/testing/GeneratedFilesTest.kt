package fr.jmini.genovify.testing

import fr.jmini.genovify.core.SourceFile
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class GeneratedFilesTest {
    @Test
    fun failsOnceThenPasses(
        @TempDir folder: Path,
    ) {
        val file = SourceFile("a/A.java", "class A {}")
        assertThatThrownBy { GeneratedFiles.assertUpToDate(folder, file) }.isInstanceOf(AssertionError::class.java).hasMessageEndingWith("updated: a/A.java")
        GeneratedFiles.assertUpToDate(folder, file)
        assertThat(folder.resolve("a/A.java")).hasContent("class A {}")
    }

    @Test
    fun deletesWhatIsNoLongerGenerated(
        @TempDir folder: Path,
    ) {
        Files.writeString(folder.resolve("Manual.java"), "")
        val a = SourceFile("gen/A.java", "a")
        val b = SourceFile("gen/sub/B.java", "b")
        val c = SourceFile("gen/sub/C.java", "c")
        assertThatThrownBy { GeneratedFiles.assertFolderUpToDate(folder, "gen", listOf(a, b, c)) }.hasMessageContaining("updated: gen/A.java\nupdated: gen/sub/B.java\nupdated: gen/sub/C.java")
        GeneratedFiles.assertFolderUpToDate(folder, "gen", listOf(a, b, c))
        assertThatThrownBy { GeneratedFiles.assertFolderUpToDate(folder, "gen", listOf(b)) }.hasMessageEndingWith("again:\ndeleted: gen/A.java\ndeleted: gen/sub/C.java")
        GeneratedFiles.assertFolderUpToDate(folder, "gen", listOf(b))
        assertThat(folder.resolve("Manual.java")).exists()
    }

    @Test
    fun keepsTheOtherFiles(
        @TempDir folder: Path,
    ) {
        val kept = listOf("gen/readme.md", "gen/manual/Manual.java", "gen/sub/deep/Manual.java").map(folder::resolve)
        kept.forEach {
            Files.createDirectories(it.parent)
            Files.writeString(it, "old")
        }
        val files = listOf(SourceFile("gen/A.java", "a"), SourceFile("gen/sub/B.java", "b"))
        assertThatThrownBy { GeneratedFiles.assertFolderUpToDate(folder, "gen", files) }.hasMessageEndingWith("again:\nupdated: gen/A.java\nupdated: gen/sub/B.java")
        GeneratedFiles.assertFolderUpToDate(folder, "gen", files)
        assertThat(kept).allSatisfy { assertThat(it).hasContent("old") }
    }

    @Test
    fun protectsTheSourceFolder(
        @TempDir folder: Path,
    ) {
        assertThatIllegalArgumentException().isThrownBy { GeneratedFiles.assertFolderUpToDate(folder, ".", emptyList()) }
        assertThatIllegalArgumentException().isThrownBy { GeneratedFiles.assertFolderUpToDate(folder, "gen", listOf(SourceFile("A.java", ""))) }
    }
}
