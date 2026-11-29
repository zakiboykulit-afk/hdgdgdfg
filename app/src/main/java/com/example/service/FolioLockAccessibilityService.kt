package com.example.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.example.LockScreenActivity
import com.example.data.prefs.LauncherPreferences
import com.example.ui.customization.CustomizationConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

class FolioLockAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var serviceScope: CoroutineScope? = null
    private var screenReceiver: BroadcastReceiver? = null

    @Volatile
    private var latestCustomization: CustomizationConfig = CustomizationConfig.DEFAULT

    @Volatile
    private var lastAutoWakeLaunchedAtMs: Long = 0L

    private val autoWakeRunnable = Runnable {
        wakeScreenIntoAod()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)

        serviceScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        serviceScope = scope
        val prefs = LauncherPreferences(applicationContext)
        scope.launch {
            prefs.settings.collectLatest { settings ->
                latestCustomization = settings.customization
            }
        }

        registerScreenStateReceiver()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally empty: we do not inspect or log window content.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(autoWakeRunnable)
        unregisterScreenStateReceiver()
        serviceScope?.cancel()
        serviceScope = null
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        super.onDestroy()
    }

    private fun registerScreenStateReceiver() {
        if (screenReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> handleScreenOff()
                    Intent.ACTION_SCREEN_ON -> handleScreenOn()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(receiver, filter)
        }
        screenReceiver = receiver
    }

    private fun unregisterScreenStateReceiver() {
        val receiver = screenReceiver ?: return
        screenReceiver = null
        try {
            unregisterReceiver(receiver)
        } catch (_: Throwable) {
        }
    }

    private fun handleScreenOff() {
        mainHandler.removeCallbacks(autoWakeRunnable)
        val now = System.currentTimeMillis()
        val explicitAutoWake = now < pendingAutoWakeAodUntilMs
        val cfg = latestCustomization
        val powerOffAutoAod = cfg.powerButtonLockScreen && cfg.aodEnabled && cfg.autoAodOnPowerButtonOff

        if (explicitAutoWake || (powerOffAutoAod && cfg.realScreenOffAutoAod)) {
            pendingAutoWakeAodUntilMs = 0L
            mainHandler.postDelayed(autoWakeRunnable, 360L)
        }
    }

    private fun handleScreenOn() {
        val now = System.currentTimeMillis()
        // If our own auto-wake AOD just woke the screen, don't override AOD with Lock Screen
        if (now - lastAutoWakeLaunchedAtMs < 1500L) {
            return
        }
        val cfg = latestCustomization
        if (cfg.powerButtonLockScreen) {
            launchLockScreenActivity(startInAod = false)
        }
    }

    @Suppress("DEPRECATION")
    private fun wakeScreenIntoAod() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm != null && !pm.isInteractive) {
                val flags = PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE
                val wl = pm.newWakeLock(flags, "FolioHome:AutoWakeAod")
                wl.acquire(1500L)
            }
        } catch (_: Throwable) {
        }
        lastAutoWakeLaunchedAtMs = System.currentTimeMillis()
        launchLockScreenActivity(startInAod = true)
    }

    private fun launchLockScreenActivity(startInAod: Boolean) {
        try {
            val intent = LockScreenActivity.createIntent(applicationContext, startInAod = startInAod)
            startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    fun performLockScreen(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    fun performExpandNotifications(): Boolean {
        return performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<FolioLockAccessibilityService>? = null

        @Volatile
        internal var pendingAutoWakeAodUntilMs: Long = 0L

        fun getInstance(): FolioLockAccessibilityService? = instanceRef?.get()

        fun isServiceEnabled(context: Context): Boolean {
            if (instanceRef?.get() != null) return true
            val expected = ComponentName(context, FolioLockAccessibilityService::class.java).flattenToString()
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
        }
    }
}

object SystemGestureHelper {

    fun lockScreen(context: Context): Boolean {
        val service = FolioLockAccessibilityService.getInstance()
        if (service != null && service.performLockScreen()) {
            return true
        }
        return false
    }

    fun lockScreenAndAutoWakeAod(context: Context): Boolean {
        val service = FolioLockAccessibilityService.getInstance() ?: return false
        FolioLockAccessibilityService.pendingAutoWakeAodUntilMs = System.currentTimeMillis() + 6000L
        val locked = service.performLockScreen()
        if (!locked) {
            FolioLockAccessibilityService.pendingAutoWakeAodUntilMs = 0L
        }
        return locked
    }

    fun openAccessibilitySettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotificationShade(context: Context): Boolean {
        try {
            val statusBarService = context.getSystemService("statusbar")
            if (statusBarService != null) {
                val statusBarManager = Class.forName("android.app.StatusBarManager")
                val method = statusBarManager.getMethod("expandNotificationsPanel")
                method.invoke(statusBarService)
                return true
            }
        } catch (_: Throwable) {
        }
        return FolioLockAccessibilityService.getInstance()?.performExpandNotifications() == true
    }

    private val setWallpaperZoomMethod by lazy {
        try {
            WallpaperManager::class.java.getMethod(
                "setWallpaperZoomOut",
                IBinder::class.java,
                Float::class.javaPrimitiveType
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun setWallpaperZoom(context: Context, windowToken: IBinder?, zoom: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || windowToken == null) return
        val method = setWallpaperZoomMethod ?: return
        try {
            val wm = WallpaperManager.getInstance(context)
            method.invoke(wm, windowToken, zoom.coerceIn(0f, 1f))
        } catch (_: Throwable) {
        }
    }
}
