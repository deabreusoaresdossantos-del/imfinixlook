package com.imfinix.look

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.widget.RemoteViews
import java.util.Locale

/** Widget de monitoramento: memória (RAM), armazenamento e bateria. Toque no widget para atualizar. */
class MonitorWidgetProvider : AppWidgetProvider() {

    private fun gb(bytes: Long): String =
        String.format(Locale.getDefault(), "%.1f GB", bytes / 1073741824.0)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val ramTotal = mi.totalMem
        val ramUsed = ramTotal - mi.availMem
        val ramPct = if (ramTotal > 0) (ramUsed * 100 / ramTotal).toInt() else 0

        val stat = StatFs(Environment.getDataDirectory().path)
        val diskTotal = stat.blockCountLong * stat.blockSizeLong
        val diskUsed = diskTotal - stat.availableBlocksLong * stat.blockSizeLong
        val diskPct = if (diskTotal > 0) (diskUsed * 100 / diskTotal).toInt() else 0

        val st: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = st?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = st?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batPct = if (level >= 0 && scale > 0) level * 100 / scale else 0
        val temp = (st?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        val status = st?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val refresh = Intent(context, MonitorWidgetProvider::class.java)
        refresh.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        refresh.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
        val pi = PendingIntent.getBroadcast(
            context, 931, refresh, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (id in appWidgetIds) {
            val v = RemoteViews(context.packageName, R.layout.widget_monitor)
            v.setProgressBar(R.id.mon_ram_bar, 100, ramPct, false)
            v.setTextViewText(R.id.mon_ram_txt, "$ramPct%  ${gb(ramUsed)} de ${gb(ramTotal)}")
            v.setProgressBar(R.id.mon_disk_bar, 100, diskPct, false)
            v.setTextViewText(R.id.mon_disk_txt, "$diskPct%  ${gb(diskUsed)} de ${gb(diskTotal)}")
            v.setProgressBar(R.id.mon_bat_bar, 100, batPct, false)
            val tempTxt = String.format(Locale.getDefault(), "%.1f °C", temp)
            v.setTextViewText(R.id.mon_bat_txt, "$batPct%  " + (if (charging) "carregando  " else "") + tempTxt)
            v.setOnClickPendingIntent(R.id.mon_root, pi)
            appWidgetManager.updateAppWidget(id, v)
        }
    }
}