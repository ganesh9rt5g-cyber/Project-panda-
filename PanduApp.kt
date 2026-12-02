package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.ai.AiRouterEngine
import com.example.ai.AutonomousAgentEngine
import com.example.ai.OfflineBrain
import com.example.data.local.PanduDatabase
import com.example.data.local.PanduRepository
import com.example.data.local.SettingsRepository
import com.example.voice.VoiceEngine

class PanduApp : Application() {

    lateinit var database: PanduDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var panduRepository: PanduRepository
        private set
    lateinit var aiRouterEngine: AiRouterEngine
        private set
    lateinit var offlineBrain: OfflineBrain
        private set
    lateinit var agentEngine: AutonomousAgentEngine
        private set
    lateinit var voiceEngine: VoiceEngine
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        database = PanduDatabase.getInstance(this)
        settingsRepository = SettingsRepository(this)
        panduRepository = PanduRepository(database.panduDao())
        aiRouterEngine = AiRouterEngine()
        offlineBrain = OfflineBrain(this, panduRepository)
        agentEngine = AutonomousAgentEngine(this, aiRouterEngine, offlineBrain, panduRepository)
        voiceEngine = VoiceEngine(this, settingsRepository)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val floatingChannel = NotificationChannel(
                CHANNEL_FLOATING_AGENT,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps Floating Steve active on screen"
            }
            val visionChannel = NotificationChannel(
                CHANNEL_SCREEN_VISION,
                getString(R.string.vision_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active while Pandu is analyzing screen context"
            }
            manager?.createNotificationChannel(floatingChannel)
            manager?.createNotificationChannel(visionChannel)
        }
    }

    companion object {
        const val CHANNEL_FLOATING_AGENT = "pandu_floating_agent"
        const val CHANNEL_SCREEN_VISION = "pandu_screen_vision"
    }
}
