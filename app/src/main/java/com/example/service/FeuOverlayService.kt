package com.example.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.FeuPreferences
import com.example.model.CREATOR_RESPONSE_BN
import com.example.voice.FeuTtsManager
import kotlin.math.abs
import kotlin.random.Random

class FeuOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: FeuPreferences
    private lateinit var ttsManager: FeuTtsManager
    private val handler = Handler(Looper.getMainLooper())

    private var rootContainer: LinearLayout? = null
    private var bubbleView: TextView? = null
    private var characterImage: ImageView? = null
    private var params: WindowManager.LayoutParams? = null

    private var screenWidth = 1080
    private var screenHeight = 2000
    private var charSizePx = 220

    private var lastInteractionTime = 0L
    private var isSleeping = false
    private var isDragging = false
    private var walkDirection = 1
    private var walkAnimator: ValueAnimator? = null
    private var bobAnimator: ValueAnimator? = null

    private val playfulQuips = listOf(
        "আরে বস! সুড়সুড়ি লাগে তো!",
        "বলো বস, কী ওপেন করবো?",
        "আমি কিন্তু $CREATOR_RESPONSE_BN!",
        "একটু দুষ্টুমি না করলে ভালো লাগে?",
        "হাহা! আমার স্টাইল দেখেছেন?",
        "ডাকলেই হাজির হবো বস!"
    )

    private val hideBubbleRunnable = Runnable {
        bubbleView?.animate()?.alpha(0f)?.setDuration(250)?.withEndAction {
            bubbleView?.visibility = View.GONE
        }?.start()
    }

    private val behaviorLoopRunnable = object : Runnable {
        override fun run() {
            val settings = prefs.load()
            val idleMs = System.currentTimeMillis() - lastInteractionTime
            val sleepThresholdMs = settings.idleSleepSeconds * 1000L

            if (!isDragging) {
                if (idleMs > sleepThresholdMs) {
                    enterSleepState()
                } else {
                    if (isSleeping) wakeUpState()
                    performRandomMischief()
                }
            }

            val nextDelay = when (settings.playfulFrequency) {
                1 -> Random.nextLong(6500, 9500)
                3 -> Random.nextLong(2800, 4600)
                else -> Random.nextLong(4200, 6800)
            }
            handler.postDelayed(this, nextDelay)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = FeuPreferences(this)
        ttsManager = FeuTtsManager(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        startForegroundNotification()
        readDisplayMetrics()
        buildOverlayView()
        lastInteractionTime = System.currentTimeMillis()
        FeuEventBus.setOverlayRunning(true)

        showBubble("হ্যালো বস! আমি চলে এসেছি!", 2600L)
        startIdleBobAnimation()
        handler.postDelayed(behaviorLoopRunnable, 3200L)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val speechBubble = intent?.getStringExtra(EXTRA_BUBBLE_TEXT)
        if (!speechBubble.isNullOrBlank()) {
            wakeUpState()
            lastInteractionTime = System.currentTimeMillis()
            showBubble(speechBubble, 3200L)
        }
        if (intent?.getBooleanExtra(EXTRA_ENTER_APP, false) == true) {
            playEnterAppAnimation()
        }
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val channelId = "feu_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.overlay_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            11,
            Intent(this, FeuOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.action_stop), stopIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun readDisplayMetrics() {
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay?.getRealMetrics(dm)
        screenWidth = if (dm.widthPixels > 0) dm.widthPixels else 1080
        screenHeight = if (dm.heightPixels > 0) dm.heightPixels else 2000
        val sizeDp = prefs.load().overlaySizeDp
        charSizePx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            sizeDp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildOverlayView() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            clipChildren = false
            clipToPadding = false
        }

        val bubble = TextView(this).apply {
            setTextColor(Color.parseColor("#F3F6FC"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxWidth = dp(180)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E6121726"))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.parseColor("#00E5FF"))
            }
            visibility = View.GONE
            alpha = 0f
        }

        val imageWrapper = FrameLayout(this).apply {
            clipChildren = false
        }

        val imageView = ImageView(this).apply {
            setImageResource(R.drawable.feu_character)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = getString(R.string.cd_feu_character)
        }

        val imgParams = FrameLayout.LayoutParams(charSizePx, (charSizePx * 1.45f).toInt()).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        }
        imageWrapper.addView(imageView, imgParams)

        container.addView(
            bubble,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(4)
            }
        )
        container.addView(
            imageWrapper,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = screenWidth - charSizePx - dp(16)
            y = (screenHeight * 0.56f).toInt()
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var lastTapTime = 0L

        container.setOnTouchListener { _, event ->
            val lp = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    walkAnimator?.cancel()
                    isDragging = true
                    lastInteractionTime = System.currentTimeMillis()
                    if (isSleeping) wakeUpState()
                    initialX = lp.x
                    initialY = lp.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    lp.x = (initialX + dx).coerceIn(-dp(18), screenWidth - charSizePx / 2)
                    lp.y = (initialY + dy).coerceIn(dp(40), screenHeight - (charSizePx * 1.4f).toInt())
                    safeUpdateLayout(container, lp)
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                    val moved = abs(event.rawX - touchX) + abs(event.rawY - touchY)
                    if (moved < dp(12)) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapTime < 340L) {
                            // Double tap opens Feu control hub
                            val openIntent = Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                            startActivity(openIntent)
                        } else {
                            // Single tap makes Feu react & talk!
                            val quip = playfulQuips.random()
                            showBubble(quip, 2600L)
                            playReactBounce()
                            ttsManager.speak(quip, forceSpeak = false)
                        }
                        lastTapTime = now
                    }
                    true
                }

                else -> false
            }
        }

        rootContainer = container
        bubbleView = bubble
        characterImage = imageView
        params = layoutParams

        try {
            windowManager.addView(container, layoutParams)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun performRandomMischief() {
        val lp = params ?: return
        val img = characterImage ?: return
        when (Random.nextInt(5)) {
            0, 1 -> walkAcrossScreen()
            2 -> {
                // Peek from nearest edge
                val peekLeft = lp.x < screenWidth / 2
                val targetX = if (peekLeft) -charSizePx / 3 else screenWidth - (charSizePx * 0.62f).toInt()
                img.scaleX = if (peekLeft) 1f else -1f
                animateXTo(targetX, 950L) {
                    img.animate().rotation(if (peekLeft) 14f else -14f).setDuration(300).start()
                    showBubble("👀 উঁকি দিচ্ছি!", 1800L)
                    handler.postDelayed({
                        img.animate().rotation(0f).setDuration(260).start()
                    }, 1500L)
                }
            }

            3 -> {
                // Funny mischievous jump & spin tilt
                playReactBounce()
                val funnyLine = listOf("হাহা! 😎", "বস, ফাটাফাটি!", "ফাইজলামি টাইম! 😂", "👑 বস মুড!").random()
                showBubble(funnyLine, 1900L)
            }

            else -> {
                // Quick stroll mid-screen
                val minX = dp(12)
                val maxX = (screenWidth - charSizePx - dp(12)).coerceAtLeast(minX + 10)
                val target = Random.nextInt(minX, maxX)
                img.scaleX = if (target > lp.x) 1f else -1f
                animateXTo(target, 1400L)
            }
        }
    }

    private fun walkAcrossScreen() {
        val lp = params ?: return
        val img = characterImage ?: return
        val minX = dp(8)
        val maxX = (screenWidth - charSizePx - dp(8)).coerceAtLeast(minX + 20)
        val targetX = if (lp.x > screenWidth / 2) {
            walkDirection = -1
            minX
        } else {
            walkDirection = 1
            maxX
        }
        img.scaleX = if (walkDirection >= 0) 1f else -1f
        animateXTo(targetX, 2400L)
    }

    private fun animateXTo(targetX: Int, durationMs: Long, onEnd: (() -> Unit)? = null) {
        val lp = params ?: return
        val container = rootContainer ?: return
        walkAnimator?.cancel()
        val startX = lp.x
        walkAnimator = ValueAnimator.ofInt(startX, targetX).apply {
            duration = durationMs
            addUpdateListener { anim ->
                lp.x = anim.animatedValue as Int
                safeUpdateLayout(container, lp)
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    onEnd?.invoke()
                }
            })
            start()
        }
    }

    private fun playReactBounce() {
        val img = characterImage ?: return
        img.animate()
            .scaleY(0.88f)
            .translationY(-dp(24).toFloat())
            .rotationBy(10f)
            .setDuration(140)
            .withEndAction {
                img.animate()
                    .scaleY(1f)
                    .translationY(0f)
                    .rotation(0f)
                    .setDuration(240)
                    .start()
            }
            .start()
    }

    private fun playEnterAppAnimation() {
        val img = characterImage ?: return
        showBubble("ঢুকে পড়ছি বস! 🚪", 1200L)
        img.animate()
            .scaleX(0.1f)
            .scaleY(0.1f)
            .rotationBy(360f)
            .alpha(0f)
            .setDuration(420)
            .withEndAction {
                handler.postDelayed({
                    img.scaleX = 1f
                    img.scaleY = 1f
                    img.rotation = 0f
                    img.animate().alpha(1f).setDuration(350).start()
                }, 1400L)
            }
            .start()
    }

    private fun enterSleepState() {
        if (isSleeping) return
        isSleeping = true
        val img = characterImage ?: return
        img.animate().alpha(0.68f).rotation(-14f).setDuration(400).start()
        showBubble("💤 Zzz...", 4000L)
    }

    private fun wakeUpState() {
        isSleeping = false
        val img = characterImage ?: return
        img.animate().alpha(1f).rotation(0f).setDuration(220).start()
    }

    private fun startIdleBobAnimation() {
        val img = characterImage ?: return
        bobAnimator = ValueAnimator.ofFloat(0f, -dp(7).toFloat(), 0f).apply {
            duration = 1400L
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { anim ->
                if (!isDragging && !isSleeping) {
                    img.translationY = anim.animatedValue as Float
                }
            }
            start()
        }
    }

    private fun showBubble(text: String, durationMs: Long) {
        val bubble = bubbleView ?: return
        handler.removeCallbacks(hideBubbleRunnable)
        bubble.text = text
        bubble.visibility = View.VISIBLE
        bubble.animate().alpha(1f).setDuration(180).start()
        handler.postDelayed(hideBubbleRunnable, durationMs)
    }

    private fun safeUpdateLayout(view: View, lp: WindowManager.LayoutParams) {
        try {
            if (view.isAttachedToWindow) {
                windowManager.updateViewLayout(view, lp)
            }
        } catch (_: Exception) {
        }
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        walkAnimator?.cancel()
        bobAnimator?.cancel()
        rootContainer?.let {
            try {
                if (it.isAttachedToWindow) windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        rootContainer = null
        ttsManager.shutdown()
        FeuEventBus.setOverlayRunning(false)
    }

    companion object {
        private const val NOTIFICATION_ID = 7001
        const val ACTION_STOP = "com.example.action.STOP_OVERLAY"
        const val EXTRA_BUBBLE_TEXT = "extra_bubble_text"
        const val EXTRA_ENTER_APP = "extra_enter_app"

        fun start(context: Context, bubbleText: String? = null) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FeuOverlayService::class.java).apply {
                if (bubbleText != null) putExtra(EXTRA_BUBBLE_TEXT, bubbleText)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun notifyBubble(context: Context, text: String, enterApp: Boolean = false) {
            if (!FeuEventBus.overlayRunning.value || !Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FeuOverlayService::class.java).apply {
                putExtra(EXTRA_BUBBLE_TEXT, text)
                putExtra(EXTRA_ENTER_APP, enterApp)
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FeuOverlayService::class.java))
        }
    }
}
