package tv.quven.glass

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/** Holds the comments of every Kotlin source to a short statement of a constraint. */
class CommentConventionTest {

    private val library = kotlin("src/main")
    private val everything = library + kotlin("src/test") + kotlin("../sample/src/main")

    @Test
    fun aLineComment_isAtMostTwelveWords() {
        assertEquals(emptyList<String>(), everything.offenders { it.words > LongestComment })
    }

    @Test
    fun noComment_tellsWhereAValueWasRead() {
        assertEquals(emptyList<String>(), everything.offenders { Provenance.containsMatchIn(it.text) })
    }

    @Test
    fun theLibrary_namesNoDeviceAndNoVersionOfAnotherSystem() {
        assertEquals(emptyList<String>(), library.offenders { Reference.containsMatchIn(it.text) })
    }

    @Test
    fun aSummary_opensWithAVerbOrAnArticle_neverWithAQuestionWord() {
        assertEquals(emptyList<String>(), library.summaries().filter { Question.containsMatchIn(it.second) }.map { it.first })
    }

    private fun List<File>.summaries(): List<Pair<String, String>> = flatMap { file ->
        Summary.findAll(file.readText()).map { file.name to it.groupValues[1] }
    }

    private fun kotlin(root: String): List<File> = File(root).walk().filter { it.extension == "kt" }.toList()

    private fun List<File>.offenders(breaks: (Comment) -> Boolean): List<String> = flatMap { file ->
        file.readLines().withIndex().mapNotNull { (index, line) -> Comment.of(line)?.takeIf(breaks)?.let { "${file.name}:${index + 1}" } }
    }

    private class Comment(val text: String, isLine: Boolean) {
        val words = if (isLine) text.split(' ').count(String::isNotBlank) else 0

        companion object {
            fun of(line: String): Comment? = line.trim().let { text ->
                when {
                    text.startsWith("//") -> Comment(text.removePrefix("//"), isLine = true)
                    text.startsWith("*") || text.startsWith("/**") -> Comment(text, isLine = false)
                    else -> null
                }
            }
        }
    }

    private companion object {
        const val LongestComment = 12
        val Provenance = Regex("""\b([Mm]easured on (an?|the system's)|[Rr]ead on an?|as measured)\b""")
        val Summary = Regex("""/\*\*[\s*]*([^\n]*)""")
        val Question = Regex("""^(How|What|Where|Which|Whether|When|Who|Why|About|Over|Under|At|From|Beside|One)\b""")
        val Reference = Regex("""\b(iPhone|iPad|iOS|iPadOS)\b""")
    }
}
