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
        assertEquals("open camera", WakePhraseNormalizer.normalize("Suno Jarvis, please open camera"))
        assertEquals("open camera", WakePhraseNormalizer.normalize("Jarvis suno zara open camera"))
    }
    @Test fun stripsWakePhraseAtEndWhenSpeechEngineReordersWords() {
        assertEquals("open camera", WakePhraseNormalizer.normalize("Open camera, hey Jarvis"))
        assertEquals("battery", WakePhraseNormalizer.normalize("battery okay jarvis"))
    }
    @Test fun removesPoliteFillersForOfflineCommandMatching() {
        assertEquals("camera kholo", WakePhraseNormalizer.normalize("Jarvis please camera kholo"))
        assertEquals("battery", WakePhraseNormalizer.normalize("zara battery please"))
    }
    @Test fun wakePhraseAloneBecomesEmptyAndNormalTextIsPreserved() {
        assertEquals("", WakePhraseNormalizer.normalize("Hey Jarvis"))
        assertEquals("", WakePhraseNormalizer.normalize("Suno Jarvis"))
        assertEquals("explain discrete mathematics", WakePhraseNormalizer.normalize("Explain discrete mathematics"))
    }
}
