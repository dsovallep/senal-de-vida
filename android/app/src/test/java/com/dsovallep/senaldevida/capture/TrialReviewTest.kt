package com.dsovallep.senaldevida.capture

import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TrialReviewTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var folder: File
    private lateinit var writer: TrialWriter

    @Before
    fun createTrial() {
        folder = tmp.newFolder("t1")
        File(folder, "acc.csv").writeText("data")
        writer = TrialWriter(tmp.root)
    }

    private fun saved() = JSONObject(File(folder, "review.json").readText())

    @Test
    fun aGoodTrialIsMarkedGood() {
        writer.writeReview("t1", Verdict.Good)
        assertEquals("good", saved().getString("verdict"))
        assertFalse(saved().has("reason"))
    }

    @Test
    fun aDiscardedTrialKeepsItsDataAndItsReason() {
        writer.writeReview("t1", Verdict.Discarded(DiscardReason.CABLE))
        assertEquals("discarded", saved().getString("verdict"))
        assertEquals("cable", saved().getString("reason"))
        assertArrayEquals(arrayOf("acc.csv", "review.json"), folder.list()!!.sortedArray())
    }

    @Test
    fun otherNeedsANote() {
        assertThrows(IllegalArgumentException::class.java) {
            writer.writeReview("t1", Verdict.Discarded(DiscardReason.OTHER, "  "))
        }
        writer.writeReview("t1", Verdict.Discarded(DiscardReason.OTHER, " sonó \"algo\" "))
        assertEquals("sonó \"algo\"", saved().getString("note"))
    }

    @Test
    fun anUnknownTrialIsRejected() {
        assertThrows(IllegalStateException::class.java) { writer.writeReview("nope", Verdict.Good) }
    }
}
