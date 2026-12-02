package com.openjarvis.assistant

import com.openjarvis.assistant.device.StudyModeHelper
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyModeHelperTest {
    @Test
    fun recognizesEnglishAndRomanUrduStudyCommands() {
        assertTrue(StudyModeHelper.response("Study mode")!!.contains("Study Mode"))
        assertTrue(StudyModeHelper.response("parhai mode on")!!.contains("Quiz me on"))
        assertTrue(StudyModeHelper.response("exam prep")!!.contains("revision notes"))
        assertTrue(StudyModeHelper.response("parhai shuru karo")!!.contains("Study Mode"))
        assertTrue(StudyModeHelper.response("mujhe parhao")!!.contains("study plan"))
    }

    @Test
    fun doesNotInterceptOrdinaryMessagesOrTopics() {
        assertNull(StudyModeHelper.response("Explain discrete mathematics"))
        assertNull(StudyModeHelper.response("open camera"))
        assertNull(StudyModeHelper.response(""))
    }
}
