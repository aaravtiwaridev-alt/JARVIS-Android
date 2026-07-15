package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.services.JarvisForegroundService
import com.example.ui.JarvisApp
import com.example.ui.JarvisViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.voice.JarvisTtsManager
import com.example.voice.JarvisVoiceEngine
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: JarvisViewModel by viewModels()
    private lateinit var ttsManager: JarvisTtsManager
    private lateinit var voiceEngine: JarvisVoiceEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize voice and speech engines
        ttsManager = JarvisTtsManager(this) { success ->
            if (success) {
                viewModel.setTtsManager(ttsManager)
            }
        }
        
        voiceEngine = JarvisVoiceEngine(this).apply {
            viewModel.setVoiceEngine(this)
        }

        // Monitor background service state preference
        lifecycleScope.launch {
            viewModel.backgroundServiceEnabled.collect { enabled ->
                val serviceIntent = Intent(this@MainActivity, JarvisForegroundService::class.java)
                try {
                    if (enabled) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            startForegroundService(serviceIntent)
                        } else {
                            startService(serviceIntent)
                        }
                    } else {
                        stopService(serviceIntent)
                    }
                } catch (e: Exception) {
                    // Handle start/stop exceptions gracefully
                }
            }
        }

        setContent {
            MyApplicationTheme {
                JarvisApp(viewModel = viewModel, modifier = Modifier.fillMaxSize())
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsManager.destroy()
        voiceEngine.destroy()
    }
}
