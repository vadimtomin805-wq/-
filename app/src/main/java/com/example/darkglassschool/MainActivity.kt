
package com.example.darkglassschool

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.util.Base64
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Context
import java.util.Calendar
import java.util.UUID

data class SchoolLesson(
    val id: String,
    val subject: String,
    val start: String,
    val end: String,
    val room: String,
    val homework: String
)

class MainActivity : Activity() {

    private val days = listOf(
        "Понедельник", "Вторник", "Среда",
        "Четверг", "Пятница", "Суббота", "Воскресенье"
    )

    private val shortDays = listOf(
        "ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС"
    )

    private val prefs by lazy {
        getSharedPreferences("school", Context.MODE_PRIVATE)
    }

    private var selectedDay = 0
    private var showingDay = false

    private val bg = Color.rgb(13, 20, 31)
    private val panel = Color.rgb(25, 37, 53)
    private val accent = Color.rgb(116, 190, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(157, 176, 199)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedDay = ((Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7)
        showHome()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun background(color: Int, radius: Int = 20): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.rgb(55, 76, 101))
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int = white,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    }

    private fun button(
        value: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = value
            textSize = 13f
            setTextColor(white)
            setOnClickListener { action() }
        }
    }

    private fun page(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(24))
            setBackgroundColor(bg)
        }
    }

    private fun card(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = background(panel)
        }
    }

    private fun showHome() {
        showingDay = false

        val root = page()

        root.addView(
            text("DARK GLASS", 12f, accent, true)
        )

        root.addView(
            text("School", 32f, white, true).apply {
                setPadding(0, dp(3), 0, dp(5))
            }
        )

        root.addView(
            text("Твоё расписание на неделю", 14f, muted)
        )

        val today = Calendar.getInstance()
        val todayIndex = (today.get(Calendar.DAY_OF_WEEK) + 5) % 7

        val todayCard = card()
        todayCard.setPadding(dp(17), dp(15), dp(17), dp(15))

        todayCard.addView(text("СЕГОДНЯ", 11f, accent, true))
        todayCard.addView(
            text(days[todayIndex], 21f, white, true).apply {
                setPadding(0, dp(5), 0, 0)
            }
        )

        root.addView(
            todayCard,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(22)
                bottomMargin = dp(20)
            }
        )

        root.addView(text("ДНИ НЕДЕЛИ", 12f, muted, true))

        days.forEachIndexed { index, day ->
            val lessons = loadLessons(index)

            val item = card()
            item.orientation = LinearLayout.HORIZONTAL
            item.gravity = Gravity.CENTER_VERTICAL

            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }

            info.addView(
                text(shortDays[index], 12f, accent, true)
            )

            info.addView(
                text(day, 17f, white, true).apply {
                    setPadding(0, dp(4), 0, 0)
                }
            )

            info.addView(
                text(
                    if (lessons.isEmpty()) "Уроки не добавлены"
                    else "${lessons.size} уроков",
                    12f,
                    muted
                ).apply {
                    setPadding(0, dp(3), 0, 0)
                }
            )

            item.addView(
                info,
                LinearLayout.LayoutParams(0, -2, 1f)
            )

            item.addView(text("›", 30f, accent))

            item.setOnClickListener {
                selectedDay = index
                showDay()
            }

            root.addView(
                item,
                LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = dp(10)
                }
            )
        }

        root.addView(
            text("Dark Glass School · 1.1", 11f, muted).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(25), 0, 0)
            }
        )

        setContentView(ScrollView(this).apply {
            setBackgroundColor(bg)
            addView(root)
        })
    }

    private fun showDay() {
        showingDay = true

        val root = page()

        root.addView(button("‹  Все дни") {
            showHome()
        })

        root.addView(
            text(days[selectedDay], 29f, white, true).apply {
                setPadding(0, dp(14), 0, dp(5))
            }
        )

        root.addView(
            text("Расписание и домашние задания", 13f, muted)
        )

        val add = button("+  Добавить урок") {
            showEditor(null)
        }

        root.addView(
            add,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(20)
                bottomMargin = dp(15)
            }
        )

        val lessons = loadLessons(selectedDay)

        if (lessons.isEmpty()) {
            val empty = card()
            empty.gravity = Gravity.CENTER
            empty.addView(text("Пока здесь пусто", 18f, white, true))
            empty.addView(
                text("Нажми «Добавить урок», чтобы создать расписание.", 13f, muted)
            )

            root.addView(
                empty,
                LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = dp(10)
                }
            )
        } else {
            lessons.sortedBy { toMinutes(it.start) ?: 0 }
                .forEachIndexed { index, lesson ->

                    val item = card()

                    item.addView(
                        text("УРОК ${index + 1}", 11f, accent, true)
                    )

                    item.addView(
                        text(lesson.subject, 20f, white, true).apply {
                            setPadding(0, dp(5), 0, dp(5))
                        }
                    )

                    item.addView(
                        text(
                            "${lesson.start} — ${lesson.end}",
                            15f,
                            accent,
                            true
                        )
                    )

                    if (lesson.room.isNotBlank()) {
                        item.addView(
                            text("Кабинет: ${lesson.room}", 12f, muted)
                                .apply { setPadding(0, dp(5), 0, 0) }
                        )
                    }

                    item.addView(
                        text(
                            if (lesson.homework.isBlank())
                                "Домашнее задание не указано"
                            else "ДЗ: ${lesson.homework}",
                            13f,
                            muted
                        ).apply {
                            setPadding(0, dp(10), 0, dp(5))
                        }
                    )

                    val actions = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.END
                    }

                    actions.addView(button("✎ Изменить") {
                        showEditor(lesson)
                    })

                    actions.addView(button("Удалить") {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("Удалить урок?")
                            .setMessage("Урок «${lesson.subject}» будет удалён.")
                            .setNegativeButton("Отмена", null)
                            .setPositiveButton("Удалить") { _, _ ->
                                saveLessons(
                                    selectedDay,
                                    loadLessons(selectedDay).filter {
                                        it.id != lesson.id
                                    }
                                )
                                refreshWidgets()
                                showDay()
                            }
                            .show()
                    })

                    item.addView(actions)

                    root.addView(
                        item,
                        LinearLayout.LayoutParams(-1, -2).apply {
                            topMargin = dp(12)
                        }
                    )
                }
        }

        setContentView(ScrollView(this).apply {
            setBackgroundColor(bg)
            addView(root)
        })
    }

    private fun showEditor(existing: SchoolLesson?) {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(5))
        }

        fun field(hint: String, value: String = ""): EditText {
            return EditText(this).apply {
                this.hint = hint
                setText(value)
                setTextColor(white)
                setHintTextColor(muted)
                textSize = 15f
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = background(panel, 12)
            }
        }

        val subject = field("Название предмета", existing?.subject ?: "")
        val start = field("Начало, например 08:00", existing?.start ?: "")
        val end = field("Конец, например 08:45", existing?.end ?: "")
        val room = field("Кабинет (необязательно)", existing?.room ?: "")

        val homework = field("Домашнее задание", existing?.homework ?: "").apply {
            minLines = 3
            maxLines = 4
            gravity = Gravity.TOP
            setSingleLine(false)
        }

        listOf(
            "Предмет" to subject,
            "Начало урока" to start,
            "Конец урока" to end,
            "Кабинет" to room,
            "Домашнее задание" to homework
        ).forEach { (label, input) ->
            form.addView(text(label, 12f, muted, true))
            form.addView(
                input,
                LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = dp(5)
                    bottomMargin = dp(12)
                }
            )
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Новый урок" else "Изменить урок")
            .setView(form)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = subject.text.toString().trim()
                val from = start.text.toString().trim()
                val to = end.text.toString().trim()

                if (name.isBlank() || !validTime(from) || !validTime(to)) {
                    Toast.makeText(
                        this,
                        "Проверь название и время урока",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                val fromMinutes = toMinutes(from) ?: 0
                val toMinutes = toMinutes(to) ?: 0

                if (toMinutes <= fromMinutes) {
                    Toast.makeText(
                        this,
                        "Конец урока должен быть позже начала",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                val updated = SchoolLesson(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    subject = name,
                    start = from,
                    end = to,
                    room = room.text.toString().trim(),
                    homework = homework.text.toString().trim()
                )

                val list = loadLessons(selectedDay).toMutableList()

                if (existing == null) {
                    list.add(updated)
                } else {
                    val position = list.indexOfFirst { it.id == existing.id }
                    if (position >= 0) list[position] = updated
                    else list.add(updated)
                }

                saveLessons(selectedDay, list)
                refreshWidgets()
                dialog.dismiss()
                showDay()
            }
        }

        dialog.show()
    }

    private fun loadLessons(day: Int): List<SchoolLesson> {
        val key = "lessons_v2_$day"

        if (prefs.contains(key)) {
            return decodeLessons(prefs.getString(key, "") ?: "")
        }

        // Импорт старого формата, чтобы не потерять прежнее расписание.
        val old = prefs.getString("lessons_$day", "") ?: ""
        val legacyHomework = prefs.getString("homework_$day", "") ?: ""

        val imported = old.lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 3) return@mapNotNull null

            SchoolLesson(
                id = UUID.randomUUID().toString(),
                subject = parts[0],
                start = parts[1],
                end = parts[2],
                room = parts.getOrElse(3) { "" },
                homework = ""
            )
        }.toMutableList()

        if (imported.isNotEmpty() && legacyHomework.isNotBlank()) {
            imported[0] = imported[0].copy(homework = legacyHomework)
        }

        if (old.isNotBlank()) {
            saveLessons(day, imported)
        }

        return imported
    }

    private fun saveLessons(day: Int, lessons: List<SchoolLesson>) {
        val encoded = lessons.joinToString("\n") { lesson ->
            listOf(
                lesson.id,
                encode(lesson.subject),
                lesson.start,
                lesson.end,
                encode(lesson.room),
                encode(lesson.homework)
            ).joinToString("|")
        }

        prefs.edit()
            .putString("lessons_v2_$day", encoded)
            .apply()
    }

    private fun encode(value: String): String =
        Base64.encodeToString(
            value.toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP or Base64.URL_SAFE
        )

    private fun decode(value: String): String =
        try {
            String(
                Base64.decode(value, Base64.NO_WRAP or Base64.URL_SAFE),
                Charsets.UTF_8
            )
        } catch (_: Exception) {
            ""
        }

    private fun decodeLessons(data: String): List<SchoolLesson> {
        if (data.isBlank()) return emptyList()

        return data.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size != 6) return@mapNotNull null

            SchoolLesson(
                id = p[0],
                subject = decode(p[1]),
                start = p[2],
                end = p[3],
                room = decode(p[4]),
                homework = decode(p[5])
            )
        }
    }

    private fun validTime(value: String): Boolean {
        return Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$")
            .matches(value)
    }

    private fun toMinutes(value: String): Int? {
        return try {
            val parts = value.split(":")
            parts[0].toInt() * 60 + parts[1].toInt()
        } catch (_: Exception) {
            null
        }
    }

    private fun refreshWidgets() {
        SchoolWidgetProvider.updateAll(this)
    }
}

