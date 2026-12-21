package com.example.myapplication

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Сквозные UI-проверки на устройстве/эмуляторе: ввод с клавиатуры калькулятора,
 * живой результат, история и обработка ошибок.
 */
@RunWith(AndroidJUnit4::class)
class CalculatorUiTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun pressClear() {
        rule.onNodeWithContentDescription("Очистить всё").performClick()
    }

    private fun press(key: String) {
        rule.onNodeWithContentDescription(key).performClick()
    }

    private fun pressDigit(vararg digits: Int) {
        digits.forEach { press("Цифра $it") }
    }

    @Test
    fun arithmeticWithPrecedenceAndHistory() {
        pressClear()
        pressDigit(1)
        press("Плюс")
        pressDigit(2)
        press("Умножить")
        pressDigit(7)

        rule.onNodeWithText("1 + 2 × 7").assertIsDisplayed()
        rule.onNodeWithText("15").assertIsDisplayed()

        press("Равно")
        rule.onNodeWithText("15").assertIsDisplayed()
        rule.onNodeWithText("РЕЗУЛЬТАТ").assertIsDisplayed()

        rule.onNodeWithContentDescription("История вычислений", substring = true).performClick()
        rule.onNodeWithText("История").assertIsDisplayed()
        rule.onNodeWithText("Последние вычисления").assertIsDisplayed()
        // Выражение есть и на дисплее под панелью, и в списке истории.
        rule.onAllNodesWithText("1 + 2 × 7")[0].assertIsDisplayed()
    }

    @Test
    fun contextualPercent() {
        pressClear()
        pressDigit(2, 0, 0)
        press("Плюс")
        pressDigit(1, 0)
        press("Процент")

        rule.onNodeWithText("200 + 10%").assertIsDisplayed()
        rule.onNodeWithText("220").assertIsDisplayed()

        press("Равно")
        rule.onNodeWithText("220").assertIsDisplayed()
        rule.onNodeWithText("РЕЗУЛЬТАТ").assertIsDisplayed()
    }

    @Test
    fun divisionByZeroShowsRussianError() {
        pressClear()
        pressDigit(5)
        press("Разделить")
        pressDigit(0)
        press("Равно")

        rule.onNodeWithText("5 ÷ 0").assertIsDisplayed()
        rule.onNodeWithText("Деление на ноль").assertIsDisplayed()
        rule.onNodeWithText("ОШИБКА").assertIsDisplayed()
    }

    @Test
    fun parenthesesAndAutoMultiplication() {
        pressClear()
        pressDigit(2)
        press("Скобки")
        pressDigit(3)
        press("Плюс")
        pressDigit(4)
        press("Скобки")

        // 2 × (3 + 4): незакрытая скобка закрывается автоматически.
        rule.onAllNodesWithText("14")[0].assertIsDisplayed()
        press("Равно")
        rule.onAllNodesWithText("14")[0].assertIsDisplayed()
    }

    @Test
    fun decimalCommaAndBackspace() {
        pressClear()
        pressDigit(1)
        press("Десятичная запятая")
        pressDigit(5)
        press("Плюс")
        pressDigit(2)
        press("Равно")

        rule.onAllNodesWithText("3,5")[0].assertIsDisplayed()
        rule.onNodeWithText("1,5 + 2").assertIsDisplayed()

        pressClear()
        pressDigit(9, 9)
        rule.onNodeWithContentDescription("Удалить последний символ").performClick()
        rule.onAllNodesWithText("9")[0].assertIsDisplayed()
    }

    @Test
    fun themeToggleKeepsCalculatorWorking() {
        pressClear()
        pressDigit(6)
        press("Умножить")
        pressDigit(7)
        press("Равно")
        rule.onAllNodesWithText("42")[0].assertIsDisplayed()

        press("Переключить тему")
        rule.onNodeWithText("Калькулятор").assertIsDisplayed()
        rule.onAllNodesWithText("42")[0].assertIsDisplayed()

        // Возвращаем исходную тему, чтобы не влиять на следующие запуски.
        press("Переключить тему")
    }
}
