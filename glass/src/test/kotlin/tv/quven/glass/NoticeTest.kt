package tv.quven.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks what the library leaves in an application's package. */
class NoticeTest {

    @Test
    fun theLicence_goesWithTheLibrary() {
        assertTrue("Quven Technologies S.R.L." in read("META-INF/tv.quven.glass/LICENSE"))
    }

    @Test
    fun theVersion_isOneLine() {
        assertEquals(1, Regex("""\d+\.\d+\.\d+""").findAll(read("META-INF/tv.quven.glass_glass.version")).count())
    }

    private fun read(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource(name)) { "$name is not in the library" }.readText()
}
