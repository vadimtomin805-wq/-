
package com.example.darkglassschool

import android.content.Context
import java.util.Base64
import java.util.Calendar

data class WidgetLesson(
    val subject: String,
    val start: String,
    val end: String,
    val room: String,
    val homework: String
)

object SchoolWidgetData {

    fun today(): Int =
        (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7

    fun nowMinutes(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 +
                c.get(Calendar.MINUTE)
    }

    fun minutes(value: String): Int? {
        return try {
            val p = value.split(":")
            val h = p[0].toInt()
            val m = p[1].toInt()
            if (h !in 0..23 || m !in 0..59) null
            else h * 60 + m
        } catch (_: Exception) {
            null
        }
    }

    fun format(value: Int): String {
        val m = value.coerceAtLeast(0)
        return "%02d:%02d".format(m / 60, m % 60)
    }

    fun lessons(context: Context): List<WidgetLesson> {
        val prefs = context.getSharedPreferences(
            "school", Context.MODE_PRIVATE
        )
        val day = today()

        val modern = prefs.getString("lessons_v2_$day", null)

        if (modern != null) {
            return modern.lines().mapNotNull { line ->
                try {
                    val p = line.split(";")
                    if (p.size != 6) return@mapNotNull null

                    fun decode(s: String) =
                        String(
                            Base64.getDecoder().decode(s),
                            Charsets.UTF_8
                        )

                    WidgetLesson(
                        decode(p[1]),
                        decode(p[2]),
                        decode(p[3]),
                        decode(p[4]),
                        decode(p[5])
                    )
                } catch (_: Exception) {
                    null
                }
            }.sortedBy { minutes(it.start) ?: 0 }
        }

        val old = prefs.getString("lessons_$day", "") ?: ""
        return old.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 3) null
            else WidgetLesson(
                p[0], p[1], p[2],
                p.getOrElse(3) { "" },
                ""
            )
        }.sortedBy { minutes(it.start) ?: 0 }
    }
}
