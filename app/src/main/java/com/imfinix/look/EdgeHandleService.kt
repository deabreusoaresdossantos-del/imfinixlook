package com.imfinix.look

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

class EdgeHandleService : Service() {

    private val handles = ArrayList<View>()
    private lateinit var wm: WindowManager

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        goForeground()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        show()
    }

    private fun goForeground() {
        val channelId = "edge_handle"
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(channelId) == null) {
            val ch = NotificationChannel(channelId, "Alça de Borda", NotificationManager.IMPORTANCE_MIN)
            ch.description = "Mantém a alça de borda flutuante ativa"
            ch.setShowBadge(false)
            nm.createNotificationChannel(ch)
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, GesturesActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n: Notification = Notification.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("Alça de Borda ativa")
            .setContentText("Toque para configurar ou desativar")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun show() {
        if (handles.isNotEmpty()) return
        val side = EdgeActions.prefs(this).getString("side", "right") ?: "right"
        if (side == "right" || side == "both") addHandle("r")
        if (side == "left" || side == "both") addHandle("l")
        if (handles.isEmpty()) stopSelf()
    }

    /** side: "r" = alça na borda direita, "l" = alça na borda esquerda. */
    private fun addHandle(side: String) {
        val isLeft = side == "l"
        val v = View(this)
        val bg = GradientDrawable()
        bg.setColor(Ui.accent(this))
        bg.cornerRadius = Ui.dp(this, 12).toFloat()
        bg.alpha = 160
        v.background = bg

        val params = WindowManager.LayoutParams(
            Ui.dp(this, 10), Ui.dp(this, 120),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = (if (isLeft) Gravity.START else Gravity.END) or Gravity.CENTER_VERTICAL
        params.y = EdgeActions.prefs(this).getInt("y_$side", 0)

        var downY = 0f
        var downX = 0f
        var startY = 0
        var moved = false
        var done = false
        val slop = Ui.dp(this, 6)
        v.setOnTouchListener { view, ev ->
            val actionMode = (EdgeActions.prefs(this).getString("vmode", "move") ?: "move") == "action"
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downY = ev.rawY
                    downX = ev.rawX
                    startY = params.y
                    moved = false
                    done = false
                    view.animate().alpha(1f).setDuration(120).start()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.rawX - downX
                    val dy = ev.rawY - downY
                    if (Math.abs(dx) > slop || Math.abs(dy) > slop) moved = true
                    val inward = if (isLeft) dx else -dx
                    if (!done) {
                        if (inward > Ui.dp(this, 56) && inward > Math.abs(dy) * 1.4f) {
                            done = true
                            EdgeActions.run(this, EdgeActions.get(this, side, "in"))
                        } else if (actionMode) {
                            if (Math.abs(dy) > Ui.dp(this, 48) && Math.abs(dy) > Math.abs(dx) * 1.4f) {
                                done = true
                                EdgeActions.run(this, EdgeActions.get(this, side, if (dy < 0) "up" else "down"))
                            }
                        } else {
                            params.y = (startY + dy).toInt()
                            try {
                                wm.updateViewLayout(view, params)
                            } catch (_: Exception) {
                            }
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    view.animate().alpha(0.65f).setDuration(200).start()
                    if (!moved && !done) {
                        EdgeActions.run(this, EdgeActions.get(this, side, "tap"))
                    } else if (moved && !done && !actionMode) {
                        EdgeActions.prefs(this).edit().putInt("y_$side", params.y).apply()
                    }
                    true
                }
                else -> false
            }
        }
        v.alpha = 0.65f

        try {
            wm.addView(v, params)
            handles.add(v)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        for (h in handles) {
            try {
                wm.removeView(h)
            } catch (_: Exception) {
            }
        }
        handles.clear()
        super.onDestroy()
    }

    companion object {
        private const val NOTIF_ID = 41

        fun start(c: android.content.Context) {
            val i = Intent(c, EdgeHandleService::class.java)
            c.startForegroundService(i)
        }

        fun stop(c: android.content.Context) {
            c.stopService(Intent(c, EdgeHandleService::class.java))
        }

        fun restart(c: android.content.Context) {
            stop(c)
            start(c)
        }
    }
}