
package com.example.darkglassschool

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class SchoolWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray
    ) {
        updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        if (intent.action == ACTION_UPDATE) {
            updateAll(context)
        }
    }

    companion object {
        const val ACTION_UPDATE =
            "com.example.darkglassschool.UPDATE_WIDGET"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)

            val squareIds = manager.getAppWidgetIds(
                ComponentName(context, SchoolWidgetProvider::class.java)
            )

            squareIds.forEach {
                updateSquare(context, manager, it)
            }

            val wideIds = manager.getAppWidgetIds(
                ComponentName(context, WideSchoolWidgetProvider::class.java)
            )

            wideIds.forEach {
                WideSchoolWidgetProvider.update(context, manager, it)
            }

            scheduleNext(context)
        }

        private fun scheduleNext(context: Context) {
            val intent = Intent(context, SchoolWidgetProvider::class.java)
                .setAction(ACTION_UPDATE)

            val pending = PendingIntent.getBroadcast(
                context, 77, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

            val alarm = context.getSystemService(
                Context.ALARM_SERVICE
            ) as AlarmManager

            alarm.setAndAllowWhileIdle(
                AlarmManager.RTC,
                System.currentTimeMillis() + 60_000,
                pending
            )
        }

        private fun updateSquare(
            context: Context,
            manager: AppWidgetManager,
            id: Int
        ) {
            val views = RemoteViews(
                context.packageName,
                R.layout.school_widget
            )

            val lessons = SchoolWidgetData.lessons(context)
            val now = SchoolWidgetData.nowMinutes()

            val current = lessons.firstOrNull {
                val start = SchoolWidgetData.minutes(it.start) ?: return@firstOrNull false
                val end = SchoolWidgetData.minutes(it.end) ?: return@firstOrNull false
                now in start until end
            }

            val next = lessons.firstOrNull {
                (SchoolWidgetData.minutes(it.start) ?: 0) > now
            }

            when {
                current != null -> {
                    val end = SchoolWidgetData.minutes(current.end) ?: now

                    views.setTextViewText(R.id.status, "ИДЁТ УРОК")
                    views.setTextViewText(R.id.subject, current.subject)
                    views.setTextViewText(
                        R.id.countdown,
                        SchoolWidgetData.format(end - now)
                    )
                    views.setTextViewText(
                        R.id.subtitle,
                        "До звонка" +
                                if (current.room.isNotBlank())
                                    " · Кабинет ${current.room}"
                                else ""
                    )
                }

                next != null -> {
                    val start = SchoolWidgetData.minutes(next.start) ?: now

                    views.setTextViewText(R.id.status, "ПЕРЕМЕНА")
                    views.setTextViewText(
                        R.id.subject,
                        "Далее: ${next.subject}"
                    )
                    views.setTextViewText(
                        R.id.countdown,
                        SchoolWidgetData.format(start - now)
                    )
                    views.setTextViewText(
                        R.id.subtitle,
                        "До начала урока"
                    )
                }

                else -> {
                    views.setTextViewText(R.id.status, "СВОБОДНО")
                    views.setTextViewText(
                        R.id.subject,
                        "Школьный день завершён"
                    )

                    val homework = lessons
                        .filter { it.homework.isNotBlank() }
                        .joinToString(" • ") { it.homework }

                    views.setTextViewText(
                        R.id.countdown,
                        if (homework.isBlank()) "Отдыхай ☁"
                        else homework.take(24)
                    )

                    views.setTextViewText(
                        R.id.subtitle,
                        "Домашние задания"
                    )
                }
            }

            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(R.id.widget_root, open)
            manager.updateAppWidget(id, views)
        }
    }
}

