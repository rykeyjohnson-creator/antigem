package ai.aishaai.ui.chat

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM smoke check ensuring ChatScreenKt and ChatScreenSectionsKt load cleanly without bytecode
 * verification errors and expose the expected entry-point methods.
 */
class ChatScreenSmokeTest {

    @Test
    fun chatScreenAndSectionsClassesLoadCleanly() {
        val screenClass = Class.forName("ai.aishaai.ui.chat.ChatScreenKt")
        val sectionsClass = Class.forName("ai.aishaai.ui.chat.ChatScreenSectionsKt")
        val feedSectionsClass = Class.forName("ai.aishaai.ui.chat.ChatScreenFeedSectionsKt")
        val uiHolderClass = Class.forName("ai.aishaai.ui.chat.ChatFreeEngineUi")

        assertNotNull(screenClass)
        assertNotNull(sectionsClass)
        assertNotNull(feedSectionsClass)
        assertNotNull(uiHolderClass)

        val chatScreenMethods = screenClass.declaredMethods.filter { it.name == "ChatScreen" }
        assertTrue("Expected ChatScreen composable method in ChatScreenKt", chatScreenMethods.isNotEmpty())
        assertTrue(
            "Expected rememberChatFreeEngineUi in ChatScreenSectionsKt",
            sectionsClass.declaredMethods.any { it.name == "rememberChatFreeEngineUi" }
        )
        assertTrue(
            "Expected ChatFeedListSection in ChatScreenFeedSectionsKt",
            feedSectionsClass.declaredMethods.any { it.name == "ChatFeedListSection" }
        )
    }
}
