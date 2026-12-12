
package com.example.darkglassschool

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Context
import android.text.InputType
import java.util.Calendar
import java.util.Base64
import java.util.UUID

data class SchoolLesson(
    val id: String,
    val subject: String,
    val start: String,
    val end: String,
    val room: String,
    val homework: String
)

data class SchoolEvent(
    val id: String,
    val title: String,
    val date: String
)

class MainActivity : Activity() {

    private val days = listOf("Понедельник", "Вторник", "Среда",
        "Четверг", "Пятница", "Суббота", "Воскресенье")

    private val shortDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var prefs: android.content.SharedPreferences

    private var selectedDay = currentDay()
    private var currentTab = "today"

    private val bg = Color.rgb(10, 15, 27)
    private val panel = Color.rgb(23, 32, 49)
    private val muted = Color.rgb(145, 162, 186)
    private var accent = Color.rgb(105, 183, 255)

    private fun currentDay(): Int =
        (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("school", Context.MODE_PRIVATE)

        accent = when (prefs.getString("theme", "blue")) {
            "purple" -> Color.rgb(174, 139, 255)
            "pink" -> Color.rgb(255, 135, 190)
            "green" -> Color.rgb(105, 220, 170)
            "orange" -> Color.rgb(255, 176, 100)
            else -> Color.rgb(105, 183, 255)
        }

        showApp()
    }

    private fun showApp() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(12))
        }

        header.addView(label("DARK GLASS SCHOOL", 11, accent, true))
        header.addView(label(
            when (currentTab) {
                "today" -> "Сегодня"
                "schedule" -> "Расписание"
                "homework" -> "Домашние задания"
                "calendar" -> "Календарь"
                else -> "Ещё"
            }, 30, Color.WHITE, true
        ))

        root.addView(header)

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(4), dp(18), dp(24))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(
            -1, 0, 1f
        ))

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(9), dp(5), dp(12))
            background = rounded(panel, 28)
        }

        val tabs = listOf(
            Triple("today", "⌂", "Сегодня"),
            Triple("schedule", "▦", "Уроки"),
            Triple("homework", "✓", "ДЗ"),
            Triple("calendar", "▣", "Календарь"),
            Triple("more", "•••", "Ещё")
        )

        tabs.forEach { tab ->
            val active = currentTab == tab.first
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(5), dp(4), dp(5))
                setOnClickListener {
                    currentTab = tab.first
                    showApp()
                }
            }
            item.addView(label(
                tab.second, 21,
                if (active) accent else muted, true
            ).apply { gravity = Gravity.CENTER })
            item.addView(label(
                tab.third, 10,
                if (active) accent else muted, active
            ).apply { gravity = Gravity.CENTER })

            nav.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
        }

        val navHolder = LinearLayout(this).apply {
            setPadding(dp(12), dp(5), dp(12), dp(8))
            addView(nav)
        }
        root.addView(navHolder)

        setContentView(root)

        when (currentTab) {
            "today" -> showToday()
            "schedule" -> showSchedule()
            "homework" -> showHomework()
            "calendar" -> showCalendar()
            else -> showMore()
        }
    }

    private fun label(
        text: String,
        size: Int,
        color: Int = Color.WHITE,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(3), 0, dp(3))
        }
    }

    private fun rounded(color: Int, radius: Int = 22): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.argb(25, 255, 255, 255))
        }
    }

    private fun card(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(15), dp(17), dp(15))
            background = rounded(panel)
        }
    }

    private fun addCard(view: View) {
        val p = LinearLayout.LayoutParams(-1, -2)
        p.bottomMargin = dp(12)
        content.addView(view, p)
    }

    private fun button(text: String, action: () -> Unit): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(16), dp(13), dp(16), dp(13))
            background = rounded(accent, 16)
            setOnClickListener { action() }
        }
    }

    private fun currentMinutes(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    private fun minutes(time: String): Int? {
        return try {
            val p = time.split(":")
            p[0].toInt() * 60 + p[1].toInt()
        } catch (_: Exception) {
            null
        }
    }

    private fun timeLeft(value: Int): String {
        val m = value.coerceAtLeast(0)
        return if (m >= 60) "${m / 60} ч ${m % 60} мин"
        else "$m мин"
    }

    private fun getLessons(day: Int): MutableList<SchoolLesson> {
        val key = "lessons_v2_$day"
        val saved = prefs.getString(key, null)

        if (saved != null) {
            return saved.lines().mapNotNull { decodeLesson(it) }
                .sortedBy { minutes(it.start) ?: 0 }
                .toMutableList()
        }

        // Поддержка старого формата расписания.
        val old = prefs.getString("lessons_$day", "") ?: ""
        val homework = prefs.getString("homework_$day", "") ?: ""

        val migrated = old.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 3) null
            else SchoolLesson(
                UUID.randomUUID().toString(),
                p[0], p[1], p[2],
                p.getOrElse(3) { "" },
                homework
            )
        }.toMutableList()

        if (migrated.isNotEmpty()) saveLessons(day, migrated)
        return migrated
    }

    private fun encodeLesson(l: SchoolLesson): String {
        fun enc(s: String): String =
            Base64.getEncoder().encodeToString(s.toByteArray(Charsets.UTF_8))

        return listOf(l.id, l.subject, l.start, l.end, l.room, l.homework)
            .joinToString(";") { enc(it) }
    }

    private fun decodeLesson(line: String): SchoolLesson? {
        return try {
            fun dec(s: String) = String(
                Base64.getDecoder().decode(s), Charsets.UTF_8
            )
            val p = line.split(";")
            if (p.size != 6) return null
            SchoolLesson(
                dec(p[0]), dec(p[1]), dec(p[2]),
                dec(p[3]), dec(p[4]), dec(p[5])
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun saveLessons(day: Int, lessons: List<SchoolLesson>) {
        val sorted = lessons.sortedBy { minutes(it.start) ?: 0 }

        // Новый формат.
        val encoded = sorted.joinToString("\n") { encodeLesson(it) }

        // Старый формат сохраняется для совместимости с текущим виджетом.
        val legacy = sorted.joinToString("\n") {
            listOf(it.subject, it.start, it.end, it.room).joinToString("|")
        }

        val homework = sorted.map { it.homework }
            .filter { it.isNotBlank() }.distinct().joinToString(" • ")

        prefs.edit()
            .putString("lessons_v2_$day", encoded)
            .putString("lessons_$day", legacy)
            .putString("homework_$day", homework)
            .apply()

        refreshWidgets()
    }

    private fun refreshWidgets() {
        try {
            SchoolWidgetProvider.updateAll(this)
        } catch (_: Exception) {
            // Виджеты будут обновлены при следующем запуске.
        }
    }

    private fun showToday() {
        val day = currentDay()
        val lessons = getLessons(day)
        val now = currentMinutes()

        content.addView(label(
            "${days[day]} • ${Calendar.getInstance().get(Calendar.DAY_OF_MONTH)}",
            14, muted
        ))

        val current = lessons.firstOrNull {
            val s = minutes(it.start) ?: 0
            val e = minutes(it.end) ?: 0
            now in s until e
        }

        val next = lessons.firstOrNull {
            (minutes(it.start) ?: 0) > now
        }

        val hero = card()
        hero.addView(label(
            when {
                current != null -> "СЕЙЧАС ИДЁТ УРОК"
                next != null -> "СЛЕДУЮЩИЙ УРОК"
                else -> "ТВОЙ ШКОЛЬНЫЙ ДЕНЬ"
            }, 11, accent, true
        ))

        hero.addView(label(
            current?.subject ?: next?.subject ?: "Занятий больше нет",
            25, Color.WHITE, true
        ))

        val timer = when {
            current != null -> {
                val end = minutes(current.end) ?: now
                "До конца: ${timeLeft(end - now)}"
            }
            next != null -> {
                val start = minutes(next.start) ?: now
                "До начала: ${timeLeft(start - now)}"
            }
            else -> "Можно отдыхать ☁"
        }

        hero.addView(label(timer, 16, accent, true))

        val details = current ?: next
        if (details != null) {
            hero.addView(label(
                "${details.start} – ${details.end}" +
                    if (details.room.isNotBlank()) " • Кабинет ${details.room}" else "",
                13, muted
            ))
        }
        addCard(hero)

        val title = card()
        title.addView(label("Расписание на сегодня", 18, Color.WHITE, true))
        title.addView(label(
            "Всего уроков: ${lessons.size}", 13, muted
        ))
        title.addView(button("Открыть расписание  →") {
            selectedDay = day
            currentTab = "schedule"
            showApp()
        })
        addCard(title)

        val homework = lessons.filter { it.homework.isNotBlank() }
        if (homework.isNotEmpty()) {
            val hw = card()
            hw.addView(label("Домашнее задание", 18, Color.WHITE, true))
            homework.forEach {
                hw.addView(label("• ${it.subject}: ${it.homework}", 14, muted))
            }
            addCard(hw)
        }

        lessons.forEachIndexed { index, lesson ->
            val c = card()
            c.addView(label(
                "${index + 1}. ${lesson.subject}",
                16, Color.WHITE, true
            ))
            c.addView(label(
                "${lesson.start} – ${lesson.end}" +
                    if (lesson.room.isNotBlank()) " • ${lesson.room}" else "",
                13, muted
            ))
            addCard(c)
        }

        if (lessons.isEmpty()) {
            addCard(card().apply {
                addView(label("Расписание пока пустое", 17, Color.WHITE, true))
                addView(label("Добавь свои уроки во вкладке «Уроки».", 13, muted))
            })
        }
    }

    private fun showSchedule() {
        content.addView(label("Твоя неделя", 14, muted))

        val dayRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        shortDays.forEachIndexed { index, day ->
            val selected = selectedDay == index
            val v = TextView(this).apply {
                text = day
                gravity = Gravity.CENTER
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (selected) Color.WHITE else muted)
                background = rounded(if (selected) accent else panel, 14)
                setPadding(dp(7), dp(12), dp(7), dp(12))
                setOnClickListener {
                    selectedDay = index
                    showApp()
                }
            }
            val p = LinearLayout.LayoutParams(0, -2, 1f)
            p.setMargins(dp(2), 0, dp(2), dp(8))
            dayRow.addView(v, p)
        }

        content.addView(dayRow)

        val lessons = getLessons(selectedDay)
        content.addView(label(days[selectedDay], 22, Color.WHITE, true))
        content.addView(label("${lessons.size} уроков", 13, muted))

        lessons.forEach { lesson ->
            val c = card()
            c.addView(label(lesson.subject, 17, Color.WHITE, true))
            c.addView(label(
                "${lesson.start} – ${lesson.end}" +
                    if (lesson.room.isNotBlank()) " • Кабинет ${lesson.room}" else "",
                13, accent
            ))
            if (lesson.homework.isNotBlank()) {
                c.addView(label("ДЗ: ${lesson.homework}", 13, muted))
            }

            val actions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
            }
            actions.addView(button("Изменить") { editLesson(selectedDay, lesson) })
            actions.addView(Space(this), LinearLayout.LayoutParams(dp(8), 1))
            actions.addView(button("Удалить") {
                AlertDialog.Builder(this)
                    .setTitle("Удалить урок?")
                    .setMessage(lesson.subject)
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Удалить") { _, _ ->
                        saveLessons(selectedDay,
                            getLessons(selectedDay).filter { it.id != lesson.id })
                        showApp()
                    }.show()
            })
            c.addView(actions)
            addCard(c)
        }

        addCard(card().apply {
            addView(button("+ Добавить урок") {
                editLesson(selectedDay, null)
            })
        })
    }

    private fun editLesson(day: Int, old: SchoolLesson?) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }

        fun field(hint: String, value: String = ""): EditText {
            return EditText(this).apply {
                this.hint = hint
                setText(value)
                setTextColor(Color.WHITE)
                setHintTextColor(muted)
                textSize = 15f
                setSingleLine(true)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = rounded(panel, 12)
            }
        }

        val subject = field("Название предмета", old?.subject.orEmpty())
        val start = field("Начало, например 08:00", old?.start ?: "08:00")
        val end = field("Конец, например 08:45", old?.end ?: "08:45")
        val room = field("Кабинет (необязательно)", old?.room.orEmpty())
        val homework = field("Домашнее задание", old?.homework.orEmpty())

        listOf(subject, start, end, room, homework).forEach {
            val p = LinearLayout.LayoutParams(-1, -2)
            p.bottomMargin = dp(9)
            box.addView(it, p)
        }

        AlertDialog.Builder(this)
            .setTitle(if (old == null) "Новый урок" else "Редактирование")
            .setView(box)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                val name = subject.text.toString().trim()
                val s = start.text.toString().trim()
                val e = end.text.toString().trim()

                if (name.isBlank() || minutes(s) == null ||
                    minutes(e) == null || minutes(e)!! <= minutes(s)!!) {
                    Toast.makeText(this,
                        "Проверь название и время урока", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }

                val lesson = SchoolLesson(
                    old?.id ?: UUID.randomUUID().toString(),
                    name, s, e,
                    room.text.toString().trim(),
                    homework.text.toString().trim()
                )

                val list = getLessons(day)
                if (old == null) list.add(lesson)
                else {
                    val i = list.indexOfFirst { it.id == old.id }
                    if (i >= 0) list[i] = lesson
                }

                saveLessons(day, list)
                showApp()
            }.show()
    }

    private fun showHomework() {
        var count = 0
        var completed = 0

        val done = prefs.getStringSet("homework_done", emptySet())
            ?.toMutableSet() ?: mutableSetOf()

        days.indices.forEach { day ->
            getLessons(day).filter { it.homework.isNotBlank() }.forEach { lesson ->
                count++
                val checked = done.contains(lesson.id)
                if (checked) completed++

                val c = card()
                c.addView(label(
                    "${if (checked) "✓" else "○"}  ${lesson.subject}",
                    17, if (checked) accent else Color.WHITE, true
                ))
                c.addView(label(
                    "${days[day]} • ${lesson.homework}",
                    13, muted
                ))
                c.addView(button(
                    if (checked) "Отменить выполнение" else "Отметить выполненным"
                ) {
                    if (checked) done.remove(lesson.id)
                    else done.add(lesson.id)

                    prefs.edit().putStringSet("homework_done", done).apply()
                    showApp()
                })
                addCard(c)
            }
        }

        val summary = card()
        summary.addView(label("Твои задания", 18, Color.WHITE, true))
        summary.addView(label("$completed из $count выполнено", 15, accent))
        addCard(summary)

        if (count == 0) {
            addCard(card().apply {
                addView(label("Пока нет домашних заданий", 17, Color.WHITE, true))
                addView(label("Добавь ДЗ при создании или редактировании урока.", 13, muted))
            })
        }
    }

    private fun getEvents(): MutableList<SchoolEvent> {
        val saved = prefs.getString("events_v1", "") ?: ""
        return saved.lines().mapNotNull {
            try {
                val p = it.split(";")
                SchoolEvent(p[0], p[1], p[2])
            } catch (_: Exception) {
                null
            }
        }.toMutableList()
    }

    private fun saveEvents(events: List<SchoolEvent>) {
        prefs.edit().putString(
            "events_v1",
            events.joinToString("\n") { "${it.id};${it.title};${it.date}" }
        ).apply()
    }

    private fun showCalendar() {
        val c = card()
        c.addView(label("Школьные события", 18, Color.WHITE, true))
        c.addView(label("Контрольные, мероприятия и важные даты", 13, muted))
        c.addView(button("+ Добавить событие") {
            addEvent()
        })
        addCard(c)

        getEvents().sortedBy { it.date }.forEach { event ->
            val item = card()
            item.addView(label(event.title, 17, Color.WHITE, true))
            item.addView(label(event.date, 14, accent))
            item.addView(button("Удалить") {
                saveEvents(getEvents().filter { it.id != event.id })
                showApp()
            })
            addCard(item)
        }

        if (getEvents().isEmpty()) {
            addCard(card().apply {
                addView(label("Календарь пока пуст", 16, Color.WHITE, true))
                addView(label("Здесь будут твои контрольные и события.", 13, muted))
            })
        }
    }

    private fun addEvent() {
        val input = EditText(this).apply {
            hint = "Например, Контрольная по математике"
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
        }

        var date = Calendar.getInstance()
        DatePickerDialog(this, { _, y, m, d ->
            date.set(y, m, d)
            val formatted = "%04d-%02d-%02d".format(y, m + 1, d)

            AlertDialog.Builder(this)
                .setTitle("Название события")
                .setView(input)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить") { _, _ ->
                    val title = input.text.toString().trim()
                    if (title.isNotBlank()) {
                        val events = getEvents()
                        events.add(SchoolEvent(
                            UUID.randomUUID().toString(), title, formatted
                        ))
                        saveEvents(events)
                        showApp()
                    }
                }.show()
        }, date.get(Calendar.YEAR), date.get(Calendar.MONTH),
            date.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun showMore() {
        val stats = card()
        stats.addView(label("Твоя статистика", 19, Color.WHITE, true))

        val total = days.indices.sumOf { getLessons(it).size }
        val hw = days.indices.sumOf {
            getLessons(it).count { l -> l.homework.isNotBlank() }
        }
        val done = prefs.getStringSet("homework_done", emptySet())?.size ?: 0

        stats.addView(label("Уроков в неделю: $total", 15, accent))
        stats.addView(label("Заданий с ДЗ: $hw", 14, muted))
        stats.addView(label("Выполнено заданий: $done", 14, muted))
        addCard(stats)

        val theme = card()
        theme.addView(label("Оформление", 19, Color.WHITE, true))
        theme.addView(label("Выбери цвет интерфейса", 13, muted))

        listOf(
            "blue" to "Голубой",
            "purple" to "Фиолетовый",
            "pink" to "Розовый",
            "green" to "Мятный",
            "orange" to "Оранжевый"
        ).forEach { (key, name) ->
            theme.addView(button(name) {
                prefs.edit().putString("theme", key).apply()
                accent = when (key) {
                    "purple" -> Color.rgb(174, 139, 255)
                    "pink" -> Color.rgb(255, 135, 190)
                    "green" -> Color.rgb(105, 220, 170)
                    "orange" -> Color.rgb(255, 176, 100)
                    else -> Color.rgb(105, 183, 255)
                }
                showApp()
            })
        }
        addCard(theme)

        val widget = card()
        widget.addView(label("Виджеты", 19, Color.WHITE, true))
        widget.addView(label(
            "Настройки внешнего вида виджетов будут доступны после обновления их компонентов.",
            13, muted
        ))
        addCard(widget)

        val about = card()
        about.addView(label("Dark Glass School", 18, Color.WHITE, true))
        about.addView(label("Твоё школьное расписание в одном месте.", 13, muted))
        about.addView(label("Версия 2.0 • Dark Glass Edition", 12, accent))
        addCard(about)
    }
}
