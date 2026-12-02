package com.example.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs
import kotlin.math.sin

class SteveOverlayView(
    context: Context,
    private val onTap: () -> Unit,
    private val onLongPress: () -> Unit,
    private val onDragDelta: (dx: Int, dy: Int) -> Unit
) : View(context) {

    private val density = resources.displayMetrics.density

    // Exact 70:110 proportion scaled cleanly for high-DPI touch screens
    val targetWidthPx = (70f * density).toInt()
    val targetHeightPx = (110f * density).toInt()

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f * density
        color = Color.parseColor("#2ECC71")
    }
    private val micDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF3B30")
    }

    private var animTick = 0f
    private var jumpOffset = 0f
    private var jumpVelocity = 0f
    private var isBlinking = false
    private var isSpeaking = false
    private var isGlowing = false
    private var isListeningMic = false
    private var walkPhase = 0f
    private var walkDirection = 1f

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var isDragging = false
    private var longPressTriggered = false
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val handler = Handler(Looper.getMainLooper())
    private val longPressRunnable = Runnable {
        if (!isDragging) {
            longPressTriggered = true
            onLongPress()
        }
    }

    private val frameRunnable = object : Runnable {
        override fun run() {
            animTick += 0.08f
            walkPhase += 0.14f * walkDirection

            // Blink every ~3.2s
            val cycle = (animTick * 12f) % 100f
            isBlinking = cycle > 93f

            // Jump physics
            if (jumpOffset < 0f || jumpVelocity < 0f) {
                jumpOffset += jumpVelocity
                jumpVelocity += 1.4f * density
                if (jumpOffset >= 0f) {
                    jumpOffset = 0f
                    jumpVelocity = 0f
                }
            }

            invalidate()
            handler.postDelayed(this, 33L)
        }
    }

    init {
        handler.post(frameRunnable)
    }

    fun triggerJump() {
        jumpVelocity = -11f * density
        jumpOffset = -1f
    }

    fun setSteveState(speaking: Boolean, glowing: Boolean, listening: Boolean) {
        isSpeaking = speaking
        isGlowing = glowing
        isListeningMic = listening
    }

    fun destroy() {
        handler.removeCallbacksAndMessages(null)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(targetWidthPx, targetHeightPx)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                isDragging = false
                longPressTriggered = false
                handler.postDelayed(longPressRunnable, 520L)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val totalDx = event.rawX - downRawX
                val totalDy = event.rawY - downRawY
                if (!isDragging && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                    isDragging = true
                    handler.removeCallbacks(longPressRunnable)
                }
                if (isDragging) {
                    val dx = (event.rawX - lastRawX).toInt()
                    val dy = (event.rawY - lastRawY).toInt()
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    onDragDelta(dx, dy)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (!isDragging && !longPressTriggered && event.actionMasked == MotionEvent.ACTION_UP) {
                    triggerJump()
                    onTap()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        // Horizontal subtle patrol sway
        val swayX = sin(animTick.toDouble()).toFloat() * (w * 0.05f)
        val bobY = abs(sin((animTick * 1.7f).toDouble())).toFloat() * (h * 0.025f)
        val totalYOffset = jumpOffset - bobY

        canvas.save()
        canvas.translate(swayX, totalYOffset)

        val unit = (w * 0.8f) / 16f
        val startX = (w - unit * 16f) / 2f
        val startY = h * 0.16f

        if (isGlowing) {
            glowPaint.alpha = (160 + (sin((animTick * 4f).toDouble()) * 80)).toInt().coerceIn(80, 255)
            canvas.drawRoundRect(
                RectF(startX - 4f, startY - 4f, startX + unit * 16f + 4f, startY + unit * 22f + 4f),
                8f * density,
                8f * density,
                glowPaint
            )
        }

        // Shadow
        paint.color = Color.argb(60, 0, 0, 0)
        canvas.drawOval(
            startX + unit * 3f,
            startY + unit * 21.3f,
            startX + unit * 13f,
            startY + unit * 22.8f,
            paint
        )

        // Leg Swing
        val swing = sin(walkPhase.toDouble()).toFloat() * (unit * 1.1f)

        // Left & Right Legs (Blue Pants)
        paint.color = Color.parseColor("#2B3A8C")
        canvas.drawRect(startX + unit * 4f, startY + unit * 15f, startX + unit * 7.8f, startY + unit * 21.5f + swing * 0.5f, paint)
        paint.color = Color.parseColor("#222E73")
        canvas.drawRect(startX + unit * 8.2f, startY + unit * 15f, startX + unit * 12f, startY + unit * 21.5f - swing * 0.5f, paint)

        // Shoes
        paint.color = Color.parseColor("#4A4A52")
        canvas.drawRect(startX + unit * 4f, startY + unit * 20.3f + swing * 0.5f, startX + unit * 7.8f, startY + unit * 21.5f + swing * 0.5f, paint)
        canvas.drawRect(startX + unit * 8.2f, startY + unit * 20.3f - swing * 0.5f, startX + unit * 12f, startY + unit * 21.5f - swing * 0.5f, paint)

        // Arms (Skin + Cyan Sleeves)
        paint.color = Color.parseColor("#00B4D8")
        canvas.drawRect(startX + unit * 1.4f, startY + unit * 8.2f, startX + unit * 4f, startY + unit * 11.2f, paint)
        canvas.drawRect(startX + unit * 12f, startY + unit * 8.2f, startX + unit * 14.6f, startY + unit * 11.2f, paint)
        paint.color = Color.parseColor("#D89C7A")
        canvas.drawRect(startX + unit * 1.4f, startY + unit * 11.2f, startX + unit * 4f, startY + unit * 14.8f - swing * 0.4f, paint)
        canvas.drawRect(startX + unit * 12f, startY + unit * 11.2f, startX + unit * 14.6f, startY + unit * 14.8f + swing * 0.4f, paint)

        // Torso (Cyan T-Shirt)
        paint.color = Color.parseColor("#00B4D8")
        canvas.drawRect(startX + unit * 4f, startY + unit * 8.2f, startX + unit * 12f, startY + unit * 15.2f, paint)
        paint.color = Color.parseColor("#008CA8")
        canvas.drawRect(startX + unit * 6.5f, startY + unit * 8.2f, startX + unit * 9.5f, startY + unit * 9.3f, paint)

        // Head (Skin)
        val headL = startX + unit * 3.5f
        val headT = startY
        val headR = startX + unit * 12.5f
        val headB = startY + unit * 8.2f
        paint.color = Color.parseColor("#D89C7A")
        canvas.drawRect(headL, headT, headR, headB, paint)

        // Hair (Brown)
        paint.color = Color.parseColor("#4A2E1B")
        canvas.drawRect(headL, headT, headR, headT + unit * 2.4f, paint)
        canvas.drawRect(headL, headT + unit * 2.2f, headL + unit * 1.2f, headT + unit * 3.6f, paint)
        canvas.drawRect(headR - unit * 1.2f, headT + unit * 2.2f, headR, headT + unit * 3.6f, paint)

        // Eyes (White + Blue pupils, blink support)
        val eyeY = headT + unit * 4.2f
        if (isBlinking) {
            paint.color = Color.parseColor("#4A2E1B")
            canvas.drawRect(headL + unit * 1.4f, eyeY + unit * 0.4f, headL + unit * 3.4f, eyeY + unit * 0.9f, paint)
            canvas.drawRect(headR - unit * 3.4f, eyeY + unit * 0.4f, headR - unit * 1.4f, eyeY + unit * 0.9f, paint)
        } else {
            paint.color = Color.WHITE
            canvas.drawRect(headL + unit * 1.4f, eyeY, headL + unit * 2.5f, eyeY + unit * 1.1f, paint)
            canvas.drawRect(headR - unit * 2.5f, eyeY, headR - unit * 1.4f, eyeY + unit * 1.1f, paint)
            paint.color = Color.parseColor("#3B4CCA")
            canvas.drawRect(headL + unit * 2.4f, eyeY, headL + unit * 3.5f, eyeY + unit * 1.1f, paint)
            canvas.drawRect(headR - unit * 3.5f, eyeY, headR - unit * 2.4f, eyeY + unit * 1.1f, paint)
        }

        // Nose
        paint.color = Color.parseColor("#B67856")
        canvas.drawRect(headL + unit * 3.7f, eyeY + unit * 1.2f, headR - unit * 3.7f, eyeY + unit * 2.0f, paint)

        // Mouth (Animates open/close when speaking)
        val mouthOpen = if (isSpeaking) abs(sin((animTick * 6f).toDouble())).toFloat() * unit * 1.0f else 0f
        paint.color = Color.parseColor("#5C2D1B")
        canvas.drawRect(
            headL + unit * 2.8f,
            headB - unit * 1.6f,
            headR - unit * 2.8f,
            headB - unit * 0.7f + mouthOpen,
            paint
        )

        canvas.restore()

        // Small pulsing mic dot when listening
        if (isListeningMic) {
            micDotPaint.alpha = (140 + (sin((animTick * 5f).toDouble()) * 100)).toInt().coerceIn(80, 255)
            canvas.drawCircle(w - 10f * density, 10f * density, 5.5f * density, micDotPaint)
        }
    }
}
