package com.example.data.system

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.view.MotionEvent
import android.view.ViewConfiguration
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

class LauncherAppWidgetHostView(context: Context) : AppWidgetHostView(context) {
    var onWidgetLongPress: (() -> Unit)? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()
    private val handler = Handler(Looper.getMainLooper())
    private var downX = 0f
    private var downY = 0f
    private var hasTriggeredLongPress = false

    private val longPressRunnable = Runnable {
        hasTriggeredLongPress = true
        onWidgetLongPress?.invoke()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                hasTriggeredLongPress = false
                downX = ev.x
                downY = ev.y
                handler.removeCallbacks(longPressRunnable)
                handler.postDelayed(longPressRunnable, longPressTimeout)
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(ev.x - downX) > touchSlop || abs(ev.y - downY) > touchSlop) {
                    handler.removeCallbacks(longPressRunnable)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
            }
        }
        return hasTriggeredLongPress || super.onInterceptTouchEvent(ev)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(longPressRunnable)
        super.onDetachedFromWindow()
    }
}

class LauncherWidgetHostManager(context: Context) {
    companion object {
        const val APPWIDGET_HOST_ID = 1024
        const val REQUEST_CONFIGURE_APPWIDGET = 9002
    }

    private val appContext = context.applicationContext
    private val appWidgetManager = AppWidgetManager.getInstance(appContext)
    private val host = object : AppWidgetHost(appContext, APPWIDGET_HOST_ID) {
        override fun onCreateView(
            context: Context,
            appWidgetId: Int,
            appWidget: AppWidgetProviderInfo?
        ): AppWidgetHostView {
            return LauncherAppWidgetHostView(context)
        }
    }

    private val viewCache = ConcurrentHashMap<Int, LauncherAppWidgetHostView>()
    private var isListening = false

    fun startListening() {
        if (isListening) return
        try {
            host.startListening()
            isListening = true
        } catch (_: Throwable) {
        }
    }

    fun stopListening() {
        if (!isListening) return
        try {
            host.stopListening()
        } catch (_: Throwable) {
        } finally {
            isListening = false
        }
    }

    fun allocateAppWidgetId(): Int = host.allocateAppWidgetId()

    fun deleteAppWidgetId(appWidgetId: Int) {
        viewCache.remove(appWidgetId)
        try {
            host.deleteAppWidgetId(appWidgetId)
        } catch (_: Throwable) {
        }
    }

    fun bindAppWidgetIdIfAllowed(
        appWidgetId: Int,
        profile: UserHandle,
        provider: ComponentName
    ): Boolean {
        return try {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, profile, provider, null)
        } catch (_: Throwable) {
            false
        }
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return try {
            appWidgetManager.getAppWidgetInfo(appWidgetId)
        } catch (_: Throwable) {
            null
        }
    }

    fun startConfigureActivity(activity: Activity, appWidgetId: Int) {
        host.startAppWidgetConfigureActivityForResult(
            activity,
            appWidgetId,
            0,
            REQUEST_CONFIGURE_APPWIDGET,
            null
        )
    }

    fun getOrCreateHostView(
        context: Context,
        appWidgetId: Int,
        providerInfo: AppWidgetProviderInfo,
        widthDp: Int,
        heightDp: Int,
        onLongPress: () -> Unit
    ): LauncherAppWidgetHostView {
        val view = viewCache.getOrPut(appWidgetId) {
            (host.createView(context, appWidgetId, providerInfo) as LauncherAppWidgetHostView).apply {
                setAppWidget(appWidgetId, providerInfo)
            }
        }
        view.onWidgetLongPress = onLongPress
        try {
            view.updateAppWidgetSize(Bundle.EMPTY, widthDp, heightDp, widthDp, heightDp)
        } catch (_: Throwable) {
        }
        return view
    }
}
