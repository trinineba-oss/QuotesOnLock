package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PrivacyTest {
    private val inApp = File("src/main/res/raw/privacy.txt").readText()

    /** Google Play links to the page in docs, and the app shows its own copy: they must say the same thing. */
    @Test fun `the policy in the app is the one on the web`() {
        assertEquals(File("../docs/privacy-policy.md").readText(), inApp)
    }

    @Test fun `the policy gives the address the button writes to`() {
        assertTrue(CONTACT_EMAIL.isNotEmpty() && "write to $CONTACT_EMAIL." in inApp)
    }

    @Test fun `every section of the policy is shown`() {
        val (updated, sections) = PrivacyPolicy.parse(inApp)
        assertTrue(updated.startsWith("Last updated"))
        assertEquals(inApp.lines().filter { it.startsWith("## ") }.map { it.removePrefix("## ").trim() }, sections.map { it.title })
        sections.forEach { s ->
            assertTrue(s.title, s.lines.isNotEmpty())
            s.lines.forEach { l -> assertTrue(l, "**" !in PrivacyPolicy.words(l).text && !l.startsWith("#")) }
        }
    }
}
