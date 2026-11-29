package com.openjarvis.assistant

import com.openjarvis.assistant.device.WakePhraseNormalizer
import org.junit.Assert.assertEquals
import org.junit.Test

class WakePhraseNormalizerTest {
    @Test fun stripsEnglishWakePhraseAndKeepsCommand() {
        assertEquals("open camera", WakePhraseNormalizer.normalize("Hey Jarvis, open camera!"))
        assertEquals("battery", WakePhraseNormalizer.normalize("okay jarvis battery"))
    }
    @Test fun stripsRomanUrduWakePhrase() {
        assertEquals("waqt batao", WakePhraseNormalizer.normalize("Jarvis waqt batao"))
    }
    @Test fun stripsWakePhraseAtEndWhenSpeechEngineReordersWords() {
        assertEquals("open camera", WakePhraseNormalizer.normalize("Open camera, hey Jarvis"))
        assertEquals("battery", WakePhraseNormalizer.normalize("battery okay jarvis"))
    }
    @Test fun wakePhraseAloneBecomesEmptyAndNormalTextIsPreserved() {
        assertEquals("", WakePhraseNormalizer.normalize("Hey Jarvis"))
        assertEquals("explain discrete mathematics", WakePhraseNormalizer.normalize("Explain discrete mathematics"))
    }
}
