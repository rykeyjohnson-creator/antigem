package ai.aishaai.data.receiver

import ai.aishaai.SafeActivity
import android.os.Bundle

open class TermuxOpenActivity : SafeActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            intent?.let {
                TermuxOpenReceiver.handleOpen(this, it)
            }
        } finally {
            finish()
        }
    }
}
