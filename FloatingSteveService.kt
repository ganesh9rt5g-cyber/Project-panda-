package com.example.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.PanduApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class FloatingAction {
    OPEN_CHAT,
    START_VOICE,
    OPEN_APPS
}

object FloatingSteveBus {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _isGlowing = MutableStateFlow(false)
    val isGlowing: StateFlow<Boolean> = _isGlowing.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _jumpEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val jumpEvents: SharedFlow<Unit> = _jumpEvents.asSharedFlow()

    private val _uiActions = MutableSharedFlow<FloatingAction>(extraBufferCapacity = 4)
    val uiActions: SharedFlow<FloatingAction> = _uiActions.asSharedFlow()

    fun setRunning(running: Boolean) {
        _isRunning.value = running
    }

    fun setGlowing(glow: Boolean) {
        _isGlowing.value = glow
    }

    fun setListening(listening: Boolean) {
        _isListening.value = listening
    }

    fun triggerJump() {
        _jumpEvents.tryEmit(Unit)
    }

    fun emitUiAction(action: FloatingAction) {
        _uiActions.tryEmit(action)
    }
}

class FloatingSteveService : Service() {

    private lateinit var windowManager: WindowManager
    private var steveView: SteveOverlayView? = null
    private var menuView: LinearLayout? = null
    private lateinit var steveParams: WindowManager.LayoutParams
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var isHidden = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundSafe()
        FloatingSteveBus.setRunning(true)

        if (Settings.canDrawOverlays(this)) {
            attachSteveOverlay()
            observeState()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SHOW -> {
                isHidden = false
                steveView?.visibility = View.VISIBLE
            }
            ACTION_HIDE -> {
                isHidden = true
                steveView?.visibility = View.GONE
                removeQuickMenu()
            }
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_STICKY
    }

    private fun startForegroundSafe() {
        val showIntent = Intent(this, FloatingSteveService::class.java).apply { action = ACTION_SHOW }
        val showPending = PendingIntent.getService(
            this, 101, showIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openIntent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val openPending = PendingIntent.getActivity(
            this, 102, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, PanduApp.CHANNEL_FLOATING_AGENT)
            .setContentTitle("PANDU MOBILE - Steve Active")
            .setContentText("Tap to open chat or tap Show Steve anytime")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openPending)
            .addAction(0, "Show Steve", showPending)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasMic = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasMic) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            }
            startForeground(NOTIFICATION_ID, notification, fgsType)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun attachSteveOverlay() {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val view = SteveOverlayView(
            context = this,
            onTap = {
                removeQuickMenu()
                launchMain(FloatingAction.OPEN_CHAT)
            },
            onLongPress = {
                showQuickMenu()
            },
            onDragDelta = { dx, dy ->
                removeQuickMenu()
                steveParams.x += dx
                steveParams.y += dy
                runCatching { windowManager.updateViewLayout(steveView, steveParams) }
            }
        )

        steveParams = WindowManager.LayoutParams(
            view.targetWidthPx,
            view.targetHeightPx,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 320
        }

        steveView = view
        runCatching { windowManager.addView(view, steveParams) }
    }

    private fun showQuickMenu() {
        removeQuickMenu()
        if (!Settings.canDrawOverlays(this)) return

        val density = resources.displayMetrics.density
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((10 * density).toInt(), (8 * density).toInt(), (10 * density).toInt(), (8 * density).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EE141B2D"))
                cornerRadius = 12f * density
                setStroke((2 * density).toInt(), Color.parseColor("#56B83B"))
            }
        }

        val items = listOf(
            "Bolo" to { launchMain(FloatingAction.START_VOICE) },
            "Apps" to { launchMain(FloatingAction.OPEN_APPS) },
            "Chhup Jao" to {
                isHidden = true
                steveView?.visibility = View.GONE
            },
            "Band Karo" to {
                stopSelf()
            }
        )

        items.forEach { (label, action) ->
            val btn = TextView(this).apply {
                text = label
                textSize = 14f
                setTextColor(Color.WHITE)
                setPadding((14 * density).toInt(), (10 * density).toInt(), (14 * density).toInt(), (10 * density).toInt())
                setOnClickListener {
                    removeQuickMenu()
                    action()
                }
            }
            container.addView(btn)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (steveParams.x + 80).coerceAtLeast(16)
            y = steveParams.y.coerceAtLeast(80)
        }

        menuView = container
        runCatching { windowManager.addView(container, params) }
    }

    private fun removeQuickMenu() {
        menuView?.let {
            runCatching { windowManager.removeView(it) }
        }
        menuView = null
    }

    private fun launchMain(action: FloatingAction) {
        FloatingSteveBus.emitUiAction(action)
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_FLOATING_ACTION, action.name)
        }
        startActivity(intent)
    }

    private fun observeState() {
        val app = application as PanduApp
        scope.launch {
            app.voiceEngine.isSpeaking.collect { speaking ->
                steveView?.setSteveState(
                    speaking = speaking,
                    glowing = FloatingSteveBus.isGlowing.value,
                    listening = FloatingSteveBus.isListening.value
                )
            }
        }
        scope.launch {
            FloatingSteveBus.isGlowing.collect { glowing ->
                steveView?.setSteveState(
                    speaking = app.voiceEngine.isSpeaking.value,
                    glowing = glowing,
                    listening = FloatingSteveBus.isListening.value
                )
            }
        }
        scope.launch {
            FloatingSteveBus.isListening.collect { listening ->
                steveView?.setSteveState(
                    speaking = app.voiceEngine.isSpeaking.value,
                    glowing = FloatingSteveBus.isGlowing.value,
                    listening = listening
                )
            }
        }
        scope.launch {
            FloatingSteveBus.jumpEvents.collect {
                if (!isHidden) {
                    steveView?.triggerJump()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        FloatingSteveBus.setRunning(false)
        removeQuickMenu()
        steveView?.let {
            it.destroy()
            runCatching { windowManager.removeView(it) }
        }
        steveView = null
    }

    companion object {
        private const val NOTIFICATION_ID = 7001
        const val ACTION_SHOW = "com.example.action.SHOW_STEVE"
        const val ACTION_HIDE = "com.example.action.HIDE_STEVE"
        const val ACTION_STOP = "com.example.action.STOP_STEVE"
        const val EXTRA_FLOATING_ACTION = "extra_floating_action"

        fun start(context: Context) {
            val intent = Intent(context, FloatingSteveService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingSteveService::class.java))
        }
    }
}
