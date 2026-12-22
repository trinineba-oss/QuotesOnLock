package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HelpTest {
    private val book = Help.parse(File("src/main/res/raw/help.txt").readLines())
    private val main = File("src/main/java/com/trinineba/quotesonlock/MainActivity.kt").readText()

    @Test fun articlesAreWhole() {
        assertTrue(book.articles.size >= 25)
        assertEquals(book.articles.size, book.articles.map { it.key }.toSet().size)
        book.articles.forEach { a ->
            assertTrue(a.key, a.title.isNotBlank() && a.summary.isNotBlank() && a.parts.isNotEmpty())
            assertTrue("${a.key}: topic ${a.topic}", Help.topics.any { it.key == a.topic })
            a.related.forEach { assertTrue("${a.key} → $it", book.article(it) != null) }
        }
        Help.topics.forEach { t -> assertTrue(t.key, book.articles.any { it.topic == t.key }) }
        assertEquals(7, book.common.size)
        book.common.forEach { assertTrue(it, book.article(it) != null) }
    }

    @Test fun everyRouteGoesSomewhere() {
        val pages = setOf("settings", "schedule", "quotes", "appearance", "about", "favorites", "mine", "today", "discover", "yours", "solace")
        val routes = book.articles.flatMap { a -> a.parts.filterIsInstance<HelpPart.Go>().map { it.route } + a.parts.filterIsInstance<HelpPart.Feature>().map { it.route } } +
            book.settings.map { it.route }
        assertTrue(routes.size > 30)
        routes.forEach { r ->
            val kind = r.substringBefore(':'); val v = r.substringAfter(':')
            assertTrue(r, kind in Help.routeKinds)
            when (kind) {
                "page" -> assertTrue(r, v in pages)
                "appearance" -> assertTrue(r, v.toInt() in 0..3)
                // Every tool and browse key is one MainActivity opens.
                "tool" -> assertTrue(r, main.contains("\"$v\" ->") || main.contains("\"${v.substringBefore(':')}:\"") ||
                    main.contains("\"$v\", ") || main.contains("t.startsWith(\"${v.substringBefore(':')}:\")"))
                "browse" -> assertTrue(r, main.contains("it == \"$v\"") || Regex("\"$v\"(, \"\\w+\")* ->").containsMatchIn(main))
                "phone" -> assertTrue(r, v == "app" || v == "notifications")
                "url" -> assertEquals("feedback", v)
                "help" -> assertTrue(r, book.article(v) != null)
            }
        }
    }

    @Test fun namesMatchTheScreens() {
        // Labels the articles lean on must still be the app's own.
        val src = File("src/main/java/com/trinineba/quotesonlock").listFiles()!!.joinToString("\n") { it.readText() }
        listOf(
            "About and backup", "Change the quote every", "Lock-screen playlist", "Play my saved quotes", "A quote each day",
            "Quotes and authors", "Reading voice", "Backup & restore", "Save backup file", "Stop after", "Sleep screen", "Add large", "Add small",
            "Show the quote on the wallpaper", "Where it shows", "Swipe the card to change quotes", "Follow the time of day",
            "Dim at night", "Random theme", "Changing on its own", "My own quotes", "Notes & journal", "Share as a story (tall)",
            "Find an author or theme", "It's too much right now", "Talk to someone",
        ).forEach { assertTrue(it, src.contains(it)) }
        assertTrue(src.contains("listOf(\"Picture\", \"Text and card\", \"Lock screen\")"))
    }

    @Test fun searchFindsTheRightThings() {
        val lock = Help.search(book, "lock screen")
        assertEquals("Lock screen quote", lock.settings.first().title)
        assertEquals("lock", lock.settings.first().toggle)
        assertTrue(lock.articles.any { it.key == "lockoff" })
        assertEquals("backup", Help.search(book, "backup").articles.first().key)
        assertEquals("backup", Help.search(book, "move to a new phone").articles.first().key)
        assertTrue(Help.search(book, "font").settings.any { it.title.startsWith("Font") })
        assertTrue(Help.search(book, "sleep timer").settings.any { it.title == "Sleep timer" })
        // Spelling slips are forgiven.
        assertTrue(Help.search(book, "notifcations").articles.isNotEmpty())
        assertTrue(Help.search(book, "favourits").articles.any { it.key == "favourites" })
        assertEquals(0, Help.search(book, "xyzzy").size)
    }

    @Test fun pagesOpenTheirTopic() {
        listOf("SCHEDULE", "THEMES", "SETTINGS", "ABOUT", "FAVORITES", "MINE", "TOOLBOX", "DISCOVER", "HOME").forEach { p ->
            val t = helpTopicFor(p)
            assertTrue(p, if (t.startsWith("topic:")) Help.topics.any { it.key == t.removePrefix("topic:") } else book.article(t) != null)
        }
    }

    @Test fun whatElseCanItDo() {
        val a = book.article(Help.FEATURES)!!
        val rows = a.parts.filterIsInstance<HelpPart.Feature>()
        assertTrue(rows.size >= 20)
        // Today, Library, Haven and your phone.
        assertEquals(listOf("Today", "Library", "Haven", "Your phone"), a.parts.filterIsInstance<HelpPart.Head>().map { it.text })
        // Every row says where it lives.
        rows.forEach { assertTrue(it.name, it.where.isNotBlank() && it.line.isNotBlank()) }
        // Nothing points at places that have gone.
        rows.forEach { r -> listOf("Discover", "Yours", "Simple", "All tools").forEach { gone -> assertTrue("${r.name}: $gone", gone !in r.where) } }
        listOf("what can it do", "features", "what else").forEach { q -> assertEquals(q, Help.FEATURES, Help.search(book, q).articles.first().key) }
        assertTrue(book.article("around")!!.related.contains("quote"))
    }
}
