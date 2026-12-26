package com.toeicspace.android.feature.notification.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationTargetTest {
    @Test
    fun `a web path to an assignment opens that assignment`() {
        val expected = NotificationTarget.Assignment("c1", "a1")
        listOf(
            "/my-classes/c1?assignmentId=a1",
            "/my-classes/c1/assignments/a1",
            "/my-classes/c1?tab=posts&postId=p1&postType=Assignment&referenceId=a1",
        ).forEach { path ->
            assertEquals(path, expected, notificationTarget("GradePublished", path, "c1"))
        }
    }

    @Test
    fun `a web path to a post or a reply opens that post`() {
        listOf(
            "/my-classes/c1?tab=posts&postId=p1&postType=Material&referenceId=x1",
            "/my-classes/c1?tab=posts&postId=p1&postType=Assignment&referenceId=a1&replyId=r1",
        ).forEach { path ->
            assertEquals(
                path,
                NotificationTarget.ClassPost("c1", "p1"),
                notificationTarget("ClassPostCreated", path, "p1"),
            )
        }
    }

    @Test
    fun `a material opens the materials of its class`() {
        assertEquals(
            NotificationTarget.ClassMaterials("c1"),
            notificationTarget("ClassroomMaterialAdded", "/my-classes/c1?tab=materials", "m1"),
        )
        // Usually only the material is named, so its class has to be looked up.
        assertEquals(
            NotificationTarget.Material("m1"),
            notificationTarget("ClassroomMaterialPublished", null, "m1"),
        )
        assertEquals(
            NotificationTarget.ClassResults("c1"),
            notificationTarget("GradePublished", "/my-classes/c1?tab=results", "c1"),
        )
    }

    @Test
    fun `any other class path opens the class`() {
        listOf(
            "/my-classes/c1",
            "/my-classes/c1?tab=learn&meetingId=m1",
            "/my-classes/c1?tab=posts&postId=..%2Fx",
            "/my-classes/c1?assignmentId=../../x",
        ).forEach { path ->
            assertEquals(
                path,
                NotificationTarget.ClassDetail("c1"),
                notificationTarget("ClassPostCreated", path, "p1"),
            )
        }
    }

    @Test
    fun `an unknown path falls back to the type`() {
        listOf("https://evil.test/my-classes/c1", "/teacher/classes?class=c1", "").forEach { path ->
            assertEquals(
                NotificationTarget.ClassAssignments("c1"),
                notificationTarget("AssignmentPublished", path, "c1"),
            )
        }
    }

    @Test
    fun `without a path the type and its id decide`() {
        fun target(
            type: String,
            id: String? = "x1",
        ) = notificationTarget(type, null, id)

        assertEquals(NotificationTarget.ClassDetail("x1"), target("ClassEnrolled"))
        assertEquals(NotificationTarget.MyClasses, target("ClassEnrolled", id = null))
        assertEquals(NotificationTarget.MyClasses, target("StudentWithdrawn"))
        // The id is a session here, so it must not be opened as a class.
        assertEquals(NotificationTarget.MyClasses, target("SessionCancelled"))
        assertEquals(NotificationTarget.ExamResult("x1"), target("ExamAttemptScored"))
        assertEquals(NotificationTarget.Course("x1"), target("CourseEnrolled"))
        assertEquals(NotificationTarget.MyCourses, target("PaymentSucceeded"))
        assertEquals(NotificationTarget.Account, target("PasswordChanged"))
        assertNull(target("ExamAttemptScored", id = "a/b"))
        assertNull(target("SomethingNew"))
    }

    @Test
    fun `topics follow the type`() {
        assertEquals(NotificationTopic.GRADE, notificationTopic("AssignmentFeedbackPublished"))
        assertEquals(NotificationTopic.ASSIGNMENT, notificationTopic("AssignmentOverdue"))
        assertEquals(NotificationTopic.POST, notificationTopic("ClassPostCreated"))
        assertEquals(NotificationTopic.MATERIAL, notificationTopic("ClassroomMaterialAdded"))
        assertEquals(NotificationTopic.CLASS, notificationTopic("ClassStarted"))
        assertEquals(NotificationTopic.OTHER, notificationTopic("SomethingNew"))
    }
}
