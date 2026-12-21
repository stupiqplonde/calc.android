package com.example.myapplication

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.myapplication.calculator.CalculatorKey
import com.example.myapplication.calculator.CalculatorSession
import com.example.myapplication.calculator.CalculatorState
import com.example.myapplication.calculator.HistoryEntry
import org.json.JSONArray
import org.json.JSONObject

/**
 * Хранит состояние калькулятора между поворотами экрана и перезапусками
 * приложения. История, текущее выражение и выбранная тема сохраняются
 * в SharedPreferences.
 */
class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = application.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val session = CalculatorSession()

    var state by mutableStateOf(CalculatorState())
        private set

    /** null — использовать системную тему, иначе явный выбор пользователя. */
    var darkTheme by mutableStateOf<Boolean?>(null)
        private set

    init {
        darkTheme = if (preferences.contains(KEY_DARK_THEME)) {
            preferences.getBoolean(KEY_DARK_THEME, false)
        } else {
            null
        }
        session.restore(
            expression = preferences.getString(KEY_EXPRESSION, "").orEmpty(),
            isEvaluated = preferences.getBoolean(KEY_IS_EVALUATED, false),
            history = loadHistory()
        )
        state = session.state
    }

    fun onKey(key: CalculatorKey) {
        session.press(key)
        publishState()
    }

    fun onHistoryEntry(entry: HistoryEntry) {
        session.useHistoryEntry(entry)
        publishState()
    }

    fun onClearHistory() {
        session.clearHistory()
        publishState()
    }

    fun onToggleTheme(currentlyDark: Boolean) {
        val newValue = !currentlyDark
        darkTheme = newValue
        preferences.edit().putBoolean(KEY_DARK_THEME, newValue).apply()
    }

    private fun publishState() {
        state = session.state
        saveState()
    }

    private fun saveState() {
        val historyJson = JSONArray()
        for (entry in state.history) {
            historyJson.put(
                JSONObject()
                    .put(FIELD_EXPRESSION, entry.expression)
                    .put(FIELD_RESULT_DISPLAY, entry.resultDisplay)
                    .put(FIELD_RAW_RESULT, entry.rawResult)
            )
        }
        preferences.edit()
            .putString(KEY_EXPRESSION, state.expression)
            .putBoolean(KEY_IS_EVALUATED, state.isEvaluated)
            .putString(KEY_HISTORY, historyJson.toString())
            .apply()
    }

    private fun loadHistory(): List<HistoryEntry> {
        val raw = preferences.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val entries = ArrayList<HistoryEntry>(array.length())
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val expression = item.optString(FIELD_EXPRESSION)
                val display = item.optString(FIELD_RESULT_DISPLAY)
                val rawResult = item.optString(FIELD_RAW_RESULT)
                if (expression.isNotEmpty() && display.isNotEmpty() && rawResult.isNotEmpty()) {
                    entries.add(HistoryEntry(expression, display, rawResult))
                }
            }
            entries.take(CalculatorSession.MAX_HISTORY)
        } catch (error: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "calculator_preferences"
        const val KEY_EXPRESSION = "expression"
        const val KEY_IS_EVALUATED = "is_evaluated"
        const val KEY_HISTORY = "history"
        const val KEY_DARK_THEME = "dark_theme"

        const val FIELD_EXPRESSION = "expression"
        const val FIELD_RESULT_DISPLAY = "result_display"
        const val FIELD_RAW_RESULT = "raw_result"
    }
}
