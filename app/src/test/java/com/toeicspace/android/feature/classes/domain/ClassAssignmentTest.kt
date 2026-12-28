package com.toeicspace.android.feature.classes.domain

import com.toeicspace.android.testing.testAssignment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ClassAssignmentTest {
    @Test
    fun `open work comes first by deadline, then upcoming, then finished`() {
        val list =
            listOf(
                testAssignment("closed", availability = AssignmentAvailability.CLOSED),
                testAssignment("done", hasSubmitted = true, dueAt = "2026-12-20T00:00:00Z"),
                testAssignment("no-due"),
                testAssignment("upcoming", availability = AssignmentAvailability.NOT_YET_OPEN),
                testAssignment("soon", dueAt = "2026-12-26T00:00:00Z"),
            )

        assertEquals(
            listOf("soon", "no-due", "upcoming", "done", "closed"),
            list.sortedForStudent().map { it.id },
        )
    }

    @Test
    fun `only open work that was not handed in can be overdue`() {
        val now = Instant.parse("2026-12-25T00:00:00Z")
        val due = "2026-12-24T00:00:00Z"
        assertTrue(testAssignment("a", dueAt = due).isOverdue(now))
        assertFalse(testAssignment("a", dueAt = due, hasSubmitted = true).isOverdue(now))
        assertFalse(testAssignment("a").isOverdue(now))
    }

    @Test
    fun `files the server would refuse are named before uploading`() {
        fun problem(
            name: String,
            size: Long = 10,
        ) = PickedFile("content://f", name, size).problem()

        assertNull(problem("Bai lam.PDF"))
        assertEquals(FileProblem.UNSUPPORTED, problem("app.apk"))
        assertEquals(FileProblem.UNSUPPORTED, problem("pdf"))
        assertEquals(FileProblem.EMPTY, problem("a.docx", size = 0))
        assertEquals(
            FileProblem.TOO_LARGE,
            problem("a.mp3", size = AssignmentLimits.MAX_FILE_BYTES + 1),
        )
    }
}
