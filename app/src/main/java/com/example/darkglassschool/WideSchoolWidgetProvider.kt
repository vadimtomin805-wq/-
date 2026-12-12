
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
        ids.forEach { update(context, manager, it) }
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

            val current = lessons.firstOrNull {
                val s = SchoolWidgetData.minutes(it.start) ?: return@firstOrNull false
                val e = SchoolWidgetData.minutes(it.end) ?: return@firstOrNull false
                now in s until e
            }

            val upcoming = lessons.filter {
                (SchoolWidgetData.minutes(it.start) ?: 0) > now
            }.take(2)

            if (current != null) {
                val end = SchoolWidgetData.minutes(current.end) ?: now

                views.setTextViewText(R.id.wide_status, "СЕЙЧАС")
                views.setTextViewText(R.id.wide_subject, current.subject)
                views.setTextViewText(
                    R.id.wide_countdown,
                    "До звонка ${SchoolWidgetData.format(end - now)}"
                )
                views.setTextViewText(
                    R.id.wide_subtitle,
                    "${current.start} – ${current.end}" +
                            if (current.room.isNotBlank())
                                " · Кабинет ${current.room}"
                            else ""
                )
            } else {
                views.setTextViewText(
                    R.id.wide_status,
                    if (upcoming.isNotEmpty()) "ПЕРЕМЕНА" else "СВОБОДНО"
                )

                views.setTextViewText(
                    R.id.wide_subject,
                    if (upcoming.isNotEmpty())
                        "Следующий: ${upcoming[0].subject}"
                    else "На сегодня всё!"
                )

                val start = upcoming.firstOrNull()?.start
                val startMinutes = start?.let {
                    SchoolWidgetData.minutes(it)
                }

                views.setTextViewText(
                    R.id.wide_countdown,
                    if (startMinutes != null)
                        "До начала ${SchoolWidgetData.format(startMinutes - now)}"
                    else "Можно отдыхать ☁"
                )

                views.setTextViewText(
                    R.id.wide_subtitle,
                    if (start != null) "Начало в $start"
                    else "Домашние задания ждут в приложении"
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

            val open = PendingIntent.getActivity(
                context,
                1,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(R.id.wide_root, open)
            manager.updateAppWidget(id, views)
        }
    }
}
