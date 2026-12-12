
package com.example.darkglassschool

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class WideSchoolWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray
    ) {
        for (id in ids) {
            update(context, manager, id)
        }
    }

    companion object {

        fun update(
            context: Context,
            manager: AppWidgetManager,
            id: Int
        ) {
            val views = RemoteViews(
                context.packageName,
                R.layout.school_widget_wide
            )

            val lessons = SchoolWidgetData.lessons(context)
            val now = SchoolWidgetData.nowMinutes()

            val current = lessons.firstOrNull { lesson ->
                val start = SchoolWidgetData.minutes(lesson.start)
                val end = SchoolWidgetData.minutes(lesson.end)

                start != null && end != null &&
                    now >= start && now < end
            }

            val upcoming = lessons.filter { lesson ->
                val start = SchoolWidgetData.minutes(lesson.start)
                start != null && start > now
            }.take(2)

            if (current != null) {
                val end = SchoolWidgetData.minutes(current.end) ?: now

                views.setTextViewText(
                    R.id.wide_status,
                    "СЕЙЧАС ИДЁТ УРОК"
                )

                views.setTextViewText(
                    R.id.wide_subject,
                    current.subject
                )

                views.setTextViewText(
                    R.id.wide_countdown,
                    "До звонка: ${SchoolWidgetData.format(end - now)}"
                )

                views.setTextViewText(
                    R.id.wide_subtitle,
                    "${current.start} – ${current.end} " +
                        if (current.room.isNotBlank())
                            "· Кабинет ${current.room}"
                        else ""
                )
            } else {
                views.setTextViewText(
                    R.id.wide_status,
                    if (upcoming.isNotEmpty()) "ПЕРЕМЕНА" else "СВОБОДНО"
                )

                views.setTextViewText(
                    R.id.wide_subject,
                    upcoming.firstOrNull()?.subject ?: "На сегодня всё!"
                )

                val nextStart = upcoming.firstOrNull()?.start
                val nextMinutes = nextStart?.let {
                    SchoolWidgetData.minutes(it)
                }

                views.setTextViewText(
                    R.id.wide_countdown,
                    if (nextMinutes != null)
                        "До начала: ${SchoolWidgetData.format(nextMinutes - now)}"
                    else
                        "Можно отдыхать ☁"
                )

                views.setTextViewText(
                    R.id.wide_subtitle,
                    if (nextStart != null) "Начало в $nextStart"
                    else "Загляни в приложение"
                )
            }

            views.setTextViewText(
                R.id.wide_next_one,
                upcoming.getOrNull(0)?.let {
                    "${it.start}  ${it.subject}"
                } ?: "Больше уроков нет"
            )

            views.setTextViewText(
                R.id.wide_next_two,
                upcoming.getOrNull(1)?.let {
                    "${it.start}  ${it.subject}"
                } ?: ""
            )

            val openApp = PendingIntent.getActivity(
                context,
                1,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(
                R.id.wide_root,
                openApp
            )

            manager.updateAppWidget(id, views)
        }
    }
}
