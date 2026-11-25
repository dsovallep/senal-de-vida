package com.dsovallep.senaldevida

import android.os.Bundle
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.dsovallep.senaldevida.capture.TrialRecorder
import com.dsovallep.senaldevida.capture.TrialWriter
import com.dsovallep.senaldevida.ui.CaptureController
import com.dsovallep.senaldevida.ui.CaptureScreen
import java.io.File

class MainActivity : ComponentActivity() {
    private lateinit var controller: CaptureController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = File(getExternalFilesDir(null), "trials").apply { mkdirs() }
        controller = CaptureController(TrialRecorder(this), TrialWriter(root))

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // Feedback from the phone itself would shake it on every touch and fake the correlation.
        window.decorView.isHapticFeedbackEnabled = false
        window.decorView.isSoundEffectsEnabled = false

        setContent { CaptureScreen(controller) }
    }

    // Every touch passes through here before any button sees it.
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        controller.recorder.onTouch(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun onStop() {
        controller.onBackground()
        super.onStop()
    }
}
