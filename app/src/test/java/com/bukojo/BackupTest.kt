package com.bukojo

import com.bukojo.data.BulletState
import com.bukojo.data.BulletType
import com.bukojo.data.Entry
import com.bukojo.data.fromJson
import com.bukojo.data.toJson
import com.bukojo.data.toMarkdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTest {
    private val entries = listOf(
        Entry(id = 1, text = "Call plumber", type = BulletType.TASK, state = BulletState.MIGRATED, date = 20675),
        Entry(id = 2, text = "Lunch with Mia", type = BulletType.EVENT, state = BulletState.OPEN, date = 20675),
        Entry(id = 3, text = "Priority thing", type = BulletType.TASK, state = BulletState.OPEN, date = 20676, signifier = "*", indent = 1),
        Entry(id = 4, text = "The Martian", type = BulletType.TASK, state = BulletState.OPEN, date = 20676, collection = "Books to read"),
        Entry(id = 5, text = "Old plan", type = BulletType.NOTE, state = BulletState.STRUCK, date = 20674),
    )

    @Test fun jsonRoundTripPreservesEverythingButIds() {
        val restored = fromJson(toJson(entries))
        assertEquals(entries.map { it.copy(id = 0) }, restored)
    }

    @Test fun markdownRendersStatesAndSections() {
        val md = toMarkdown(entries)
        assertTrue(md.contains("- > Call plumber"))
        assertTrue(md.contains("  - * • Priority thing"))
        assertTrue(md.contains("## Books to read"))
        assertTrue(md.contains("~~Old plan~~"))
    }
}
