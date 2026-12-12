package com.example.darkglassschool

import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import java.util.Calendar

class MainActivity : Activity() {
    private val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    private lateinit var daySpinner: Spinner
    private lateinit var subjectInput: EditText
    private lateinit var startInput: EditText
    private lateinit var endInput: EditText
    private lateinit var roomInput: EditText
    private lateinit var homeworkInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 24)
            setBackgroundColor(0xFF101722.toInt())
        }
        fun label(s: String) = TextView(this).apply {
            text = s; textSize = 14f; setTextColor(0xFFDCE8F5.toInt())
            setPadding(0, 12, 0, 5)
        }
        fun field(hint: String): EditText = EditText(this).apply {
            this.hint = hint; textSize = 15f; setSingleLine(true)
            setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFF91A3B8.toInt())
            setPadding(14, 8, 14, 8)
            setBackgroundColor(0xFF202D3D.toInt())
        }
        root.addView(TextView(this).apply {
            text = "Dark Glass School"; textSize = 25f; setTextColor(0xFF8FCBFF.toInt())
            setPadding(0, 0, 0, 8)
        })
        root.addView(label("День недели"))
        daySpinner = Spinner(this)
        daySpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, days)
        root.addView(daySpinner)
        root.addView(label("Название предмета"))
        subjectInput = field("Например, Математика"); root.addView(subjectInput)
        root.addView(label("Начало урока (ЧЧ:ММ)"))
        startInput = field("08:00"); root.addView(startInput)
        root.addView(label("Конец урока (ЧЧ:ММ)"))
        endInput = field("08:45"); root.addView(endInput)
        root.addView(label("Кабинет (необязательно)"))
        roomInput = field("12"); root.addView(roomInput)
        root.addView(label("Домашнее задание на выбранный день"))
        homeworkInput = field("Напиши ДЗ здесь"); root.addView(homeworkInput)
        val save = Button(this).apply { text = "Сохранить урок и ДЗ" }
        root.addView(save)
        val hint = TextView(this).apply {
            text = "Добавляй уроки по одному. Для другого урока выбери день и сохрани ещё раз. Виджет сам покажет урок, перемену или ДЗ."
            textSize = 12f; setTextColor(0xFFAAB9CC.toInt()); setPadding(0, 12, 0, 8)
        }
        root.addView(hint)
        val scroll = ScrollView(this); scroll.addView(root); setContentView(scroll)

        val prefs = getSharedPreferences("school", Context.MODE_PRIVATE)
        daySpinner.setSelection(Calendar.getInstance().get(Calendar.DAY_OF_WEEK).let { ((it + 5) % 7) })
        save.setOnClickListener {
            val day = daySpinner.selectedItemPosition
            val subject = subjectInput.text.toString().trim()
            val start = startInput.text.toString().trim()
            val end = endInput.text.toString().trim()
            if (subject.isNotEmpty() && validTime(start) && validTime(end)) {
                val key = "lessons_$day"
                val old = prefs.getString(key, "") ?: ""
                val item = listOf(subject, start, end, roomInput.text.toString().trim()).joinToString("|")
                prefs.edit().putString(key, ((old.split("\n").filter { it.isNotBlank() } + item).joinToString("\n"))).apply()
            }
            prefs.edit().putString("homework_$day", homeworkInput.text.toString()).apply()
            SchoolWidgetProvider.updateAll(this)
            Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show()
            scheduleRefresh()
        }
        scheduleRefresh()
    }

    private fun validTime(s: String): Boolean = Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$").matches(s)

    private fun scheduleRefresh() {
        val am = getSystemService(ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, SchoolWidgetProvider::class.java).setAction("com.example.darkglassschool.UPDATE_WIDGET")
        val pi = PendingIntent.getBroadcast(this, 77, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (Build.VERSION.SDK_INT >= 23) {
            am.setAndAllowWhileIdle(AlarmManager.RTC, System.currentTimeMillis() + 60_000, pi)
        } else {
            am.set(AlarmManager.RTC, System.currentTimeMillis() + 60_000, pi)
        }
    }
}
