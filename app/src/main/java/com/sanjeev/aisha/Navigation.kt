package com.sanjeev.aisha.code

import androidx.compose.runtime.Composable
import com.sanjeev.aisha.code.ui.chat.ChatScreen
import com.sanjeev.aisha.code.ui.chat.ChatViewModel

@Composable
fun MainNavigation(viewModel: ChatViewModel? = null) {
    if (viewModel != null) {
        ChatScreen(viewModel = viewModel)
    } else {
        ChatScreen()
    }
}
