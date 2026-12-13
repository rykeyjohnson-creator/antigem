package ai.aishaai.data.routing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartTaskClassifierTest {

    @Test
    fun summaryAndShortQaAreLight() {
        assertEquals(TaskComplexity.LIGHT, SmartTaskClassifier.classify("Summarize how login works").complexity)
        assertEquals(TaskComplexity.LIGHT, SmartTaskClassifier.classify("What does SettingsDialog do?").complexity)
        assertEquals(TaskComplexity.LIGHT, SmartTaskClassifier.classify("Explain the purpose of ChatViewModel").complexity)
    }

    @Test
    fun smallSingleFileEditIsLight() {
        val cls = SmartTaskClassifier.classify("Small edit in README.md to fix a typo")
        assertEquals(TaskComplexity.LIGHT, cls.complexity)
    }

    @Test
    fun multiFileBuildTerminalPackageAreAlwaysHeavy() {
        assertEquals(TaskComplexity.HEAVY, SmartTaskClassifier.classify("Update ChatScreen.kt and ChatViewModel.kt together").complexity)
        assertEquals(TaskComplexity.HEAVY, SmartTaskClassifier.classify("Fix this gradle build error in the app").complexity)
        assertEquals(TaskComplexity.HEAVY, SmartTaskClassifier.classify("Run bash script in terminal to inspect logs").complexity)
        assertEquals(TaskComplexity.HEAVY, SmartTaskClassifier.classify("Add a new npm package dependency").complexity)
        assertEquals(TaskComplexity.HEAVY, SmartTaskClassifier.classify("Check this screenshot", attachmentCount = 1).complexity)
    }

    @Test
    fun uncertainPromptDefaultsConservativelyToHeavy() {
        val cls = SmartTaskClassifier.classify("Improve performance and fix edge cases")
        assertEquals(TaskComplexity.HEAVY, cls.complexity)
        assertTrue(cls.reason.contains("heavy"))
    }
}
