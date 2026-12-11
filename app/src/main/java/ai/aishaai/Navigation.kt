package ai.aishaai

import androidx.compose.runtime.Composable
import ai.aishaai.ui.chat.ChatScreen
import ai.aishaai.ui.chat.ChatViewModel

@Composable
fun MainNavigation(viewModel: ChatViewModel? = null) {
    if (viewModel != null) {
        ChatScreen(viewModel = viewModel)
    } else {
        ChatScreen()
    }
}
