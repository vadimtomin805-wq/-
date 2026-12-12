package com.example.darkglassschool

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SchoolWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
        scheduleNext(context)
    }
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.example.darkglassschool.UPDATE_WIDGET") updateAll(context)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SchoolWidgetProvider::class.java))
            ids.forEach { update(context, manager, it) }
            scheduleNext(context)
        }

        private fun scheduleNext(context: Context) {
            val i = Intent(context, SchoolWidgetProvider::class.java).setAction("com.example.darkglassschool.UPDATE_WIDGET")
            val p = android.app.PendingIntent.getBroadcast(context, 77, i,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
            val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            am.setAndAllowWhileIdle(android.app.AlarmManager.RTC, System.currentTimeMillis() + 60_000, p)
        }

        private fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val v = RemoteViews(context.packageName, R.layout.school_widget)
            val prefs = context.getSharedPreferences("school", Context.MODE_PRIVATE)
            val cal = Calendar.getInstance()
            val day = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
            val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val lessons = (prefs.getString("lessons_$day", "") ?: "").lines().mapNotNull { line ->
                val p = line.split("|")
                if (p.size < 3) null else {
                    val s = toMinutes(p[1]); val e = toMinutes(p[2])
                    if (s == null || e == null) null else Lesson(p[0], s, e, p.getOrElse(3) { "" })
                }
            }.sortedBy { it.start }
            val current = lessons.firstOrNull { now >= it.start && now < it.end }
            val next = lessons.firstOrNull { now < it.start }
            when {
                current != null -> {
                    v.setTextViewText(R.id.status, "УРОК")
                    v.setTextViewText(R.id.subject, current.name)
                    v.setTextViewText(R.id.countdown, format(current.end - now))
                    v.setTextViewText(R.id.subtitle, "До звонка" + if (current.room.isNotBlank()) " · ${current.room}" else "")
                }
                next != null -> {
                    v.setTextViewText(R.id.status, "ПЕРЕМЕНА")
                    v.setTextViewText(R.id.subject, "Далее: ${next.name}")
                    v.setTextViewText(R.id.countdown, format(next.start - now))
                    v.setTextViewText(R.id.subtitle, "До начала урока")
                }
                else -> {
                    v.setTextViewText(R.id.status, "ДОМА")
                    v.setTextViewText(R.id.subject, "Домашнее задание")
                    val hw = prefs.getString("homework_$day", "")?.trim().orEmpty()
                    v.setTextViewText(R.id.countdown, if (hw.isBlank()) "Пока пусто" else hw.take(24))
                    v.setTextViewText(R.id.subtitle, "Нажми, чтобы изменить")
                }
            }
            val open = android.app.PendingIntent.getActivity(context, 0,
                Intent(context, MainActivity::class.java), android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.widget_root, open)
            manager.updateAppWidget(id, v)
        }

        private fun toMinutes(s: String): Int? = try {
            val a = s.split(":"); a[0].toInt() * 60 + a[1].toInt()
        } catch (_: Exception) { null }
        private fun format(m: Int): String = "%02d:%02d".format(m.coerceAtLeast(0) / 60, m.coerceAtLeast(0) % 60)
    }
    data class Lesson(val name: String, val start: Int, val end: Int, val room: String)
}
