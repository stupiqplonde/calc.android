package com.example.myapplication.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEvaluatorTest {

    private fun success(expression: String): EvaluationResult.Success {
        val result = CalculatorEvaluator.evaluate(expression)
        assertTrue("Ожидалось успешное вычисление: $expression, получено $result", result is EvaluationResult.Success)
        return result as EvaluationResult.Success
    }

    private fun failure(expression: String): EvaluationResult.Failure {
        val result = CalculatorEvaluator.evaluate(expression)
        assertTrue("Ожидалась ошибка: $expression, получено $result", result is EvaluationResult.Failure)
        return result as EvaluationResult.Failure
    }

    @Test
    fun basicArithmetic() {
        assertEquals("8", success("5+3").rawResult)
        assertEquals("2", success("5−3").rawResult)
        assertEquals("15", success("5×3").rawResult)
        assertEquals("2.5", success("5÷2").rawResult)
        assertEquals("12", success("2+5×3−10÷2−5+5").rawResult)
    }

    @Test
    fun operatorPrecedence() {
        assertEquals("14", success("2+3×4").rawResult)
        assertEquals("20", success("(2+3)×4").rawResult)
        assertEquals("1", success("10÷2−4").rawResult)
        assertEquals("20", success("100÷5×1").rawResult)
        assertEquals("18", success("2×(3+(4−1)×2)").rawResult)
    }

    @Test
    fun unaryMinusAndNegativeNumbers() {
        assertEquals("−8", success("−5−3").rawResult)
        assertEquals("15", success("−5×−3").rawResult)
        assertEquals("2", success("5×−3+17").rawResult)
        assertEquals("−7", success("−(3+4)").rawResult)
        assertEquals("−0.5", success("−50%").rawResult)
    }

    @Test
    fun percentBehavesLikeRegularCalculator() {
        assertEquals("220", success("200+10%").rawResult)
        assertEquals("180", success("200−10%").rawResult)
        assertEquals("20", success("200×10%").rawResult)
        assertEquals("2000", success("200÷10%").rawResult)
        assertEquals("0.5", success("50%").rawResult)
        assertEquals("121", success("100+10%+10%").rawResult)
        assertEquals("4.5", success("5−10%").rawResult)
        assertEquals("90", success("100+−10%").rawResult)
        assertEquals("220", success("200+(10%)").rawResult)
    }

    @Test
    fun precisionAndFloatingPointFormatting() {
        assertEquals("0.3", success("0.1+0.2").rawResult)
        assertEquals("0,3", success("0.1+0.2").displayResult)
        assertEquals("0.333333333333", success("1÷3").rawResult)
        assertEquals("0.666666666667", success("2÷3").rawResult)
        assertEquals("1\u00A0234\u00A0567,89", success("1234567.89").displayResult)
        assertEquals("−1\u00A0234\u00A0567,89", success("−1234567.89").displayResult)
        assertEquals("0", success("5−5").rawResult)
        assertEquals("0", success("−0").rawResult)
    }

    @Test
    fun scientificNotationForVeryLargeAndSmallNumbers() {
        val large = success("9999999999999×1000")
        assertEquals("1E16", large.rawResult)
        assertEquals("1 × 10¹⁶", large.displayResult)

        val small = success("1÷10000000000")
        assertEquals("1E−10", small.rawResult)
        assertEquals("1 × 10⁻¹⁰", small.displayResult)

        val fractional = success("12345678901234÷100000")
        assertEquals("123456789.012", fractional.rawResult)

        val back = success("1.5E−3×1000")
        assertEquals("1.5", back.rawResult)
    }

    @Test
    fun divisionByZero() {
        assertEquals("Деление на ноль", failure("5÷0").message)
        assertEquals("Деление на ноль", failure("5÷(3−3)").message)
        assertEquals("Деление на ноль", failure("0÷0").message)
    }

    @Test
    fun overflow() {
        assertEquals("Слишком большое число", failure("9E307×10").message)
    }

    @Test
    fun invalidExpressions() {
        assertEquals("Неверное выражение", failure("5××2").message)
        assertEquals("Неверное выражение", failure("2×(3+4))").message)
        assertEquals("Неверное выражение", failure("5×(3−)").message)
        assertEquals("Неверное выражение", failure("()").message)
    }

    @Test
    fun incompleteExpressionsAreCompleted() {
        assertEquals("5", success("5+").normalizedExpression)
        assertEquals("5", success("5+").rawResult)
        assertEquals("14", success("2×(3+4").rawResult)
        assertEquals("2+(3)", success("2+(3+").normalizedExpression)
        assertEquals("0", success("").rawResult)
        assertEquals("0", success("−").rawResult)
        assertEquals("5", success("5×(").rawResult)
    }

    @Test
    fun expressionFormatting() {
        assertEquals("12 × 4", CalculatorEvaluator.formatExpression("12×4"))
        assertEquals("1\u00A0234 + 5,5", CalculatorEvaluator.formatExpression("1234+5.5"))
        assertEquals("−5 × (−3)", CalculatorEvaluator.formatExpression("−5×(−3)"))
        assertEquals("12 ×", CalculatorEvaluator.formatExpression("12×"))
        assertEquals("15%", CalculatorEvaluator.formatExpression("15%"))
        assertEquals("1,5 × 10⁻¹² + 2", CalculatorEvaluator.formatExpression("1.5E−12+2"))
    }

    @Test
    fun rawDisplayForScientificNumbers() {
        assertEquals("1,5 × 10⁻¹²", CalculatorEvaluator.rawToDisplay("1.5E−12"))
        assertEquals("−2,25 × 10¹⁵", CalculatorEvaluator.rawToDisplay("−2.25E15"))
    }
}

class CalculatorSessionTest {

    private val session = CalculatorSession()

    private fun type(text: String) {
        for (c in text) {
            when (c) {
                in '0'..'9' -> session.press(CalculatorKey.Digit(c - '0'))
                '.' -> session.press(CalculatorKey.Decimal)
                '+', '−', '×', '÷' -> session.press(CalculatorKey.Operator(c))
                '%' -> session.press(CalculatorKey.Percent)
                '(' , ')' -> session.press(CalculatorKey.Parenthesis)
                '=' -> session.press(CalculatorKey.Equals)
                '<' -> session.press(CalculatorKey.Backspace)
                'A' -> session.press(CalculatorKey.Clear)
                '~' -> session.press(CalculatorKey.ToggleSign)
                else -> error("Неизвестный символ: $c")
            }
        }
    }

    @Test
    fun simpleCalculationAndHistory() {
        type("12+3×4=")
        assertEquals("24", session.state.resultDisplay)
        assertEquals("12+3×4", session.state.expression)
        assertTrue(session.state.isEvaluated)
        assertEquals(1, session.state.history.size)
        assertEquals("12+3×4", session.state.history.first().expression)
        assertEquals("24", session.state.history.first().resultDisplay)
    }

    @Test
    fun justANumberIsNotAddedToHistory() {
        type("42=")
        assertEquals("42", session.state.resultDisplay)
        assertTrue(session.state.history.isEmpty())
    }

    @Test
    fun operatorAfterEqualsContinuesFromResult() {
        type("2+3=×4=")
        assertEquals("20", session.state.resultDisplay)
        assertEquals("5×4", session.state.expression)
        assertEquals(2, session.state.history.size)
        assertEquals("5×4", session.state.history.first().expression)
    }

    @Test
    fun digitAfterEqualsStartsNewExpression() {
        type("2+3=7")
        assertEquals("7", session.state.expression)
        assertEquals("7", session.state.resultDisplay)
        assertFalse(session.state.isEvaluated)
    }

    @Test
    fun livePreviewUpdatesWhileTyping() {
        type("10+5")
        assertEquals("15", session.state.resultDisplay)
        assertFalse(session.state.isEvaluated)
        type("×2")
        assertEquals("20", session.state.resultDisplay)
        assertEquals("10+5×2", session.state.expression)
    }

    @Test
    fun leadingZeroIsReplaced() {
        type("0005")
        assertEquals("5", session.state.expression)
        type(".5")
        assertEquals("5.5", session.state.expression)
        type("..") // повторные точки игнорируются
        assertEquals("5.5", session.state.expression)
    }

    @Test
    fun decimalAfterOperatorInsertsZero() {
        type("5+.5")
        assertEquals("5+0.5", session.state.expression)
        assertEquals("5,5", session.state.resultDisplay)
    }

    @Test
    fun operatorsReplaceEachOther() {
        type("5+×÷−")
        assertEquals("5−", session.state.expression)
        type("3")
        assertEquals("2", session.state.resultDisplay)
    }

    @Test
    fun unaryMinusAndToggleSign() {
        type("~5=")
        assertEquals("−5", session.state.resultDisplay)
        type("A")
        type("5×~3=")
        assertEquals("−15", session.state.resultDisplay)
        type("A")
        type("7~")
        assertEquals("−7", session.state.expression)
        type("~")
        assertEquals("7", session.state.expression)
    }

    @Test
    fun toggleSignAfterEvaluatedResult() {
        type("2−10=~")
        assertEquals("8", session.state.expression)
        assertEquals("8", session.state.resultDisplay)
        assertFalse(session.state.isEvaluated)
    }

    @Test
    fun percentInputAndCalculation() {
        type("200+10%=")
        assertEquals("220", session.state.resultDisplay)
        assertEquals("200+10%", session.state.expression)
    }

    @Test
    fun smartParentheses() {
        type("(2+3")
        assertEquals("(2+3", session.state.expression)
        type(")")
        assertEquals("(2+3)", session.state.expression)
        assertEquals("5", session.state.resultDisplay)
        type("×2=")
        assertEquals("10", session.state.resultDisplay)
        type("A")
        type("2(")
        assertEquals("2×(", session.state.expression)
        type("3+4=")
        assertEquals("14", session.state.resultDisplay)
        assertEquals("2×(3+4)", session.state.expression)
    }

    @Test
    fun missingClosingParenthesesAreAddedOnEquals() {
        type("2×(3+4=")
        assertEquals("2×(3+4)", session.state.expression)
        assertEquals("14", session.state.resultDisplay)
    }

    @Test
    fun percentAfterParenthesisInsertsMultiplication() {
        type("(2+3)%")
        assertEquals("(2+3)%", session.state.expression)
        assertEquals("0,05", session.state.resultDisplay)
        type("5")
        assertEquals("(2+3)%×5", session.state.expression)
        assertEquals("0,25", session.state.resultDisplay)
    }

    @Test
    fun backspaceEditsExpression() {
        type("123<")
        assertEquals("12", session.state.expression)
        type("<")
        assertEquals("1", session.state.expression)
        type("<")
        assertEquals("", session.state.expression)
        assertEquals("0", session.state.resultDisplay)
    }

    @Test
    fun backspaceAfterEqualsStartsEditingResult() {
        type("2+3=<")
        assertEquals("", session.state.expression)
        assertFalse(session.state.isEvaluated)
        type("A")
        type("10+5=<")
        assertEquals("1", session.state.expression)
        assertEquals("1", session.state.resultDisplay)
    }

    @Test
    fun clearResetsExpressionButKeepsHistory() {
        type("2+3=A")
        assertEquals("", session.state.expression)
        assertEquals("0", session.state.resultDisplay)
        assertEquals(1, session.state.history.size)
    }

    @Test
    fun divisionByZeroLiveAndFinal() {
        type("5÷0")
        assertEquals("Деление на ноль", session.state.errorMessage)
        assertEquals("Деление на ноль", session.state.resultDisplay)
        type("<")
        assertEquals("5÷", session.state.expression)
        assertEquals("5", session.state.resultDisplay)
        type("0=")
        assertEquals("Деление на ноль", session.state.errorMessage)
        assertEquals(0, session.state.history.size)
    }

    @Test
    fun digitAfterErrorStartsNewExpression() {
        type("5÷0")
        type("7")
        assertEquals("7", session.state.expression)
        assertEquals("7", session.state.resultDisplay)
    }

    @Test
    fun digitsLimitPerNumber() {
        type("1234567890123")
        assertEquals("123456789012", session.state.expression)
    }

    @Test
    fun historyLimitIsRespected() {
        for (i in 1..60) {
            type("A$i+1=")
        }
        assertEquals(CalculatorSession.MAX_HISTORY, session.state.history.size)
        assertEquals("60+1", session.state.history.first().expression)
    }

    @Test
    fun historyEntryCanBeReused() {
        type("2+3=")
        type("A10+7=")
        session.useHistoryEntry(session.state.history.last())
        assertEquals("2+3", session.state.expression)
        assertEquals("5", session.state.resultDisplay)
        assertTrue(session.state.isEvaluated)
    }

    @Test
    fun stateCanBeRestored() {
        type("12+3")
        val savedExpression = session.state.expression
        val fresh = CalculatorSession()
        fresh.restore(savedExpression, isEvaluated = false, history = emptyList())
        assertEquals("12+3", fresh.state.expression)
        assertEquals("15", fresh.state.resultDisplay)

        val evaluated = CalculatorSession()
        evaluated.restore("12+3", isEvaluated = true, history = emptyList())
        assertEquals("12+3", evaluated.state.expression)
        assertEquals("15", evaluated.state.resultDisplay)
        assertTrue(evaluated.state.isEvaluated)
    }
}
