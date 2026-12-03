package com.p4mindset.tutorials.utils

import android.content.Context
import androidx.lifecycle.MutableLiveData
import com.p4mindset.tutorials.AppDatabase
import com.p4mindset.tutorials.AppSetting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.util.Calendar

/**
 * The academic year (April - March, e.g. "2026-2027") the whole app is currently showing.
 * Kept in SharedPreferences for the UI and mirrored into the app_settings table so DAO queries
 * can filter on it with a sub-select.
 */
object AcademicYear {
    const val DEFAULT = "2026-2027"
    const val SETTING_KEY = "academic_year"
    private const val PREFS = "academic_year_prefs"

    @Volatile
    var selected: String = DEFAULT
        private set

    /** Fires when the user picks a different year, so visible screens reload. */
    val changed = MutableLiveData<String>()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun currentLabel(): String {
        val cal = Calendar.getInstance()
        val start = if (cal.get(Calendar.MONTH) >= Calendar.APRIL) cal.get(Calendar.YEAR) else cal.get(Calendar.YEAR) - 1
        return "$start-${start + 1}"
    }

    /** Call once from Application.onCreate (blocks for a few ms so the first query already sees the year). */
    fun init(context: Context) {
        selected = prefs(context).getString("selected", null) ?: currentLabel()
        writeToDb(context, selected)
    }

    fun select(context: Context, label: String) {
        if (label == selected) return
        prefs(context).edit().putString("selected", label).apply()
        selected = label
        writeToDb(context, label)
        changed.postValue(label)
    }

    private fun writeToDb(context: Context, label: String) {
        runBlocking(Dispatchers.IO) {
            AppDatabase.getDatabase(context).appDao().putSetting(AppSetting(SETTING_KEY, label))
        }
    }

    /** Years offered in the picker: the server's list when we have it, otherwise 2024-2025 .. next year. */
    fun allYears(context: Context): List<String> {
        val cached = prefs(context).getString("years", null)?.split(",")?.filter { it.isNotBlank() }
        if (!cached.isNullOrEmpty()) return cached.sorted()
        val last = currentLabel().substring(0, 4).toInt() + 1
        return (2024..last).map { "$it-${it + 1}" }
    }

    fun cacheYears(context: Context, labels: List<String>) {
        if (labels.isNotEmpty()) prefs(context).edit().putString("years", labels.joinToString(",")).apply()
    }

    /** "2026-2027" -> "2026-27" (fits the toolbar). */
    fun short(label: String): String = if (label.length == 9) label.substring(0, 5) + label.substring(7) else label

    /** First and last millisecond of the academic year, for date-range defaults. */
    fun range(label: String): Pair<Long, Long> {
        val start = label.substring(0, 4).toInt()
        val from = Calendar.getInstance().apply { clear(); set(start, Calendar.APRIL, 1, 0, 0, 0) }
        val to = Calendar.getInstance().apply { clear(); set(start + 1, Calendar.MARCH, 31, 23, 59, 59) }
        return from.timeInMillis to to.timeInMillis
    }
}
