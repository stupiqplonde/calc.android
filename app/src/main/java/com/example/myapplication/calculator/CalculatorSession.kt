package com.example.myapplication.calculator

/** Одна запись истории вычислений. */
data class HistoryEntry(
    val expression: String,
    val resultDisplay: String,
    val rawResult: String
)

/** Состояние калькулятора, необходимое для отрисовки интерфейса. */
data class CalculatorState(
    val expression: String = "",
    val resultDisplay: String = "0",
    val rawResult: String = "0",
    val isEvaluated: Boolean = false,
    val errorMessage: String? = null,
    val history: List<HistoryEntry> = emptyList()
)

/** Нажатия на клавиши калькулятора. */
sealed class CalculatorKey {
    data class Digit(val value: Int) : CalculatorKey()
    object Decimal : CalculatorKey()
    data class Operator(val symbol: Char) : CalculatorKey()
    object Percent : CalculatorKey()
    object Parenthesis : CalculatorKey()
    object ToggleSign : CalculatorKey()
    object Equals : CalculatorKey()
    object Clear : CalculatorKey()
    object Backspace : CalculatorKey()
}

/**
 * Чистая логика ввода калькулятора: не зависит от Android и Compose,
 * поэтому легко покрывается обычными JVM-тестами.
 */
class CalculatorSession {

    var state: CalculatorState = CalculatorState()
        private set

    fun press(key: CalculatorKey) {
        when (key) {
            is CalculatorKey.Digit -> inputDigit(key.value)
            CalculatorKey.Decimal -> inputDecimal()
            is CalculatorKey.Operator -> inputOperator(key.symbol)
            CalculatorKey.Percent -> inputPercent()
            CalculatorKey.Parenthesis -> inputParenthesis()
            CalculatorKey.ToggleSign -> toggleSign()
            CalculatorKey.Equals -> inputEquals()
            CalculatorKey.Clear -> clear()
            CalculatorKey.Backspace -> backspace()
        }
    }

    /** Восстанавливает сохранённое состояние (после перезапуска приложения). */
    fun restore(expression: String, isEvaluated: Boolean, history: List<HistoryEntry>) {
        val base = CalculatorState(history = history.take(MAX_HISTORY))
        if (expression.isEmpty()) {
            state = base
            return
        }
        if (!isEvaluated) {
            state = stateWithPreview(base, expression)
            return
        }
        when (val evaluation = CalculatorEvaluator.evaluate(expression)) {
            is EvaluationResult.Success -> {
                state = base.copy(
                    expression = evaluation.normalizedExpression,
                    resultDisplay = evaluation.displayResult,
                    rawResult = evaluation.rawResult,
                    isEvaluated = true,
                    errorMessage = null
                )
            }
            is EvaluationResult.Failure -> {
                state = base.copy(
                    expression = expression,
                    resultDisplay = evaluation.message,
                    rawResult = "0",
                    isEvaluated = true,
                    errorMessage = evaluation.message
                )
            }
        }
    }

    fun useHistoryEntry(entry: HistoryEntry) {
        state = state.copy(
            expression = entry.expression,
            resultDisplay = entry.resultDisplay,
            rawResult = entry.rawResult,
            isEvaluated = true,
            errorMessage = null
        )
    }

    fun clearHistory() {
        state = state.copy(history = emptyList())
    }

    // ------------------------------------------------------------------
    // Ввод цифр и запятой
    // ------------------------------------------------------------------

    private fun inputDigit(digit: Int) {
        val current = state
        if (current.isEvaluated || current.errorMessage != null) {
            updateExpression(digit.toString())
            return
        }
        val expr = current.expression
        if (expr.length >= MAX_EXPRESSION_LENGTH) return
        if (expr.isEmpty()) {
            updateExpression(digit.toString())
            return
        }

        val numberStart = currentNumberStart(expr)
        if (numberStart >= 0) {
            val numberText = expr.substring(numberStart)
            if (numberText == "0") {
                updateExpression(expr.dropLast(1) + digit)
                return
            }
            if (numberText.count { it.isDigit() } >= MAX_INPUT_DIGITS) return
            updateExpression(expr + digit)
            return
        }

        val last = expr.last()
        if (last == ')' || last == '%') {
            if (expr.length + 2 > MAX_EXPRESSION_LENGTH) return
            updateExpression(expr + CalculatorSymbols.TIMES + digit)
        } else {
            updateExpression(expr + digit)
        }
    }

    private fun inputDecimal() {
        val current = state
        if (current.isEvaluated || current.errorMessage != null) {
            updateExpression("0.")
            return
        }
        val expr = current.expression
        if (expr.length >= MAX_EXPRESSION_LENGTH) return
        if (expr.isEmpty()) {
            updateExpression("0.")
            return
        }

        val numberStart = currentNumberStart(expr)
        if (numberStart >= 0) {
            val numberText = expr.substring(numberStart)
            if (numberText.contains('.') || numberText.contains('E') || numberText.contains('e')) return
            updateExpression(expr + ".")
            return
        }

        val last = expr.last()
        if (last == ')' || last == '%') {
            if (expr.length + 3 > MAX_EXPRESSION_LENGTH) return
            updateExpression(expr + CalculatorSymbols.TIMES + "0.")
        } else {
            updateExpression(expr + "0.")
        }
    }

    // ------------------------------------------------------------------
    // Операторы, проценты, скобки, знак
    // ------------------------------------------------------------------

    private fun inputOperator(symbol: Char) {
        val operator = when (symbol) {
            '+' -> '+'
            '-', CalculatorSymbols.MINUS -> CalculatorSymbols.MINUS
            '*', CalculatorSymbols.TIMES -> CalculatorSymbols.TIMES
            '/', CalculatorSymbols.DIVIDE -> CalculatorSymbols.DIVIDE
            else -> return
        }

        val current = state
        if (current.errorMessage != null) {
            clear()
            if (operator == CalculatorSymbols.MINUS) updateExpression("−")
            return
        }

        if (current.isEvaluated) {
            val next = current.rawResult + operator
            if (next.length > MAX_EXPRESSION_LENGTH) return
            updateExpression(next)
            return
        }

        val expr = current.expression
        if (expr.isEmpty()) {
            if (operator == CalculatorSymbols.MINUS) updateExpression("−")
            return
        }

        val last = expr.last()
        if (CalculatorSymbols.isBinaryOperator(last)) {
            updateExpression(replaceTrailingOperator(expr, operator))
            return
        }

        if (expr.length >= MAX_EXPRESSION_LENGTH) return
        updateExpression(expr + operator)
    }

    /**
     * Заменяет оператор в конце выражения. Унарный минус (в начале, после
     * скобки или другого оператора) обрабатывается отдельно.
     */
    private fun replaceTrailingOperator(expr: String, operator: Char): String {
        val last = expr.last()
        val lastIsUnaryMinus = last == CalculatorSymbols.MINUS &&
            isUnaryMinusAt(expr, expr.length - 1)
        if (!lastIsUnaryMinus) return expr.dropLast(1) + operator

        val base = expr.dropLast(1)
        if (base.isEmpty()) return CalculatorSymbols.MINUS.toString()
        if (base.last() == '(') {
            return if (operator == CalculatorSymbols.MINUS) base + CalculatorSymbols.MINUS else base
        }
        if (CalculatorSymbols.isBinaryOperator(base.last())) {
            return base.dropLast(1) + operator
        }
        return base + operator
    }

    private fun inputPercent() {
        val current = state
        if (current.errorMessage != null) {
            clear()
            return
        }
        if (current.isEvaluated) {
            val next = current.rawResult + "%"
            if (next.length > MAX_EXPRESSION_LENGTH) return
            updateExpression(next)
            return
        }
        val expr = current.expression
        if (expr.isEmpty() || expr.length >= MAX_EXPRESSION_LENGTH) return
        val last = expr.last()
        if (last == '%' || last == '(' || last == '.' || CalculatorSymbols.isBinaryOperator(last)) return
        updateExpression(expr + "%")
    }

    private fun inputParenthesis() {
        val current = state
        if (current.isEvaluated || current.errorMessage != null) {
            updateExpression("(")
            return
        }
        val expr = current.expression
        if (expr.length >= MAX_EXPRESSION_LENGTH) return
        if (expr.isEmpty()) {
            updateExpression("(")
            return
        }

        val last = expr.last()
        val hasOpenParenthesis = unmatchedOpenParentheses(expr) > 0
        val endsWithOperand = last.isDigit() || last == ')' || last == '%'
        when {
            hasOpenParenthesis && endsWithOperand -> updateExpression(expr + ")")
            last == ')' || last == '%' || last.isDigit() -> {
                if (expr.length + 2 <= MAX_EXPRESSION_LENGTH) {
                    updateExpression(expr + CalculatorSymbols.TIMES + "(")
                }
            }
            last == '.' -> Unit
            else -> updateExpression(expr + "(")
        }
    }

    private fun toggleSign() {
        val current = state
        if (current.errorMessage != null) {
            clear()
            return
        }
        if (current.isEvaluated) {
            val raw = current.rawResult
            if (raw == "0") return
            val toggled = if (raw.startsWith(CalculatorSymbols.MINUS)) raw.substring(1) else "−$raw"
            if (toggled.length > MAX_EXPRESSION_LENGTH) return
            updateExpression(toggled)
            return
        }

        val expr = current.expression
        if (expr.isEmpty()) {
            updateExpression("−")
            return
        }
        val last = expr.last()
        if (last == ')' || last == '%') return

        if (last == '(' || CalculatorSymbols.isBinaryOperator(last)) {
            val isUnaryMinus = last == CalculatorSymbols.MINUS &&
                isUnaryMinusAt(expr, expr.length - 1)
            if (isUnaryMinus) {
                updateExpression(expr.dropLast(1))
            } else if (expr.length < MAX_EXPRESSION_LENGTH) {
                updateExpression(expr + "−")
            }
            return
        }

        val numberStart = currentNumberStart(expr)
        if (numberStart < 0) return
        if (numberStart > 0 && expr[numberStart - 1] == CalculatorSymbols.MINUS &&
            isUnaryMinusAt(expr, numberStart - 1)
        ) {
            updateExpression(expr.removeRange(numberStart - 1, numberStart))
        } else {
            if (expr.length >= MAX_EXPRESSION_LENGTH) return
            updateExpression(expr.substring(0, numberStart) + "−" + expr.substring(numberStart))
        }
    }

    // ------------------------------------------------------------------
    // Равно, очистка, удаление
    // ------------------------------------------------------------------

    private fun inputEquals() {
        val current = state
        if (current.expression.isEmpty() || current.isEvaluated) return

        when (val evaluation = CalculatorEvaluator.evaluate(current.expression)) {
            is EvaluationResult.Success -> {
                val normalized = evaluation.normalizedExpression
                val history = if (containsCalculation(normalized)) {
                    (listOf(
                        HistoryEntry(normalized, evaluation.displayResult, evaluation.rawResult)
                    ) + current.history).take(MAX_HISTORY)
                } else {
                    current.history
                }
                state = current.copy(
                    expression = normalized,
                    resultDisplay = evaluation.displayResult,
                    rawResult = evaluation.rawResult,
                    isEvaluated = true,
                    errorMessage = null,
                    history = history
                )
            }
            is EvaluationResult.Failure -> {
                state = current.copy(
                    resultDisplay = evaluation.message,
                    rawResult = "0",
                    isEvaluated = true,
                    errorMessage = evaluation.message
                )
            }
        }
    }

    private fun clear() {
        state = state.copy(
            expression = "",
            resultDisplay = "0",
            rawResult = "0",
            isEvaluated = false,
            errorMessage = null
        )
    }

    private fun backspace() {
        val current = state
        var expr = current.expression
        if (expr.isEmpty()) {
            if (current.isEvaluated || current.errorMessage != null) clear()
            return
        }
        // После успешного "=" редактируем уже результат, после ошибки — само выражение.
        if (current.isEvaluated && current.errorMessage == null) {
            expr = current.rawResult
        }
        updateExpression(if (expr.isEmpty()) "" else expr.dropLast(1))
    }

    // ------------------------------------------------------------------
    // Вспомогательные функции
    // ------------------------------------------------------------------

    private fun updateExpression(newExpression: String) {
        state = stateWithPreview(state, newExpression)
    }

    private fun stateWithPreview(base: CalculatorState, expression: String): CalculatorState {
        return when (val evaluation = CalculatorEvaluator.evaluate(expression)) {
            is EvaluationResult.Success -> base.copy(
                expression = expression,
                resultDisplay = evaluation.displayResult,
                rawResult = evaluation.rawResult,
                isEvaluated = false,
                errorMessage = null
            )
            is EvaluationResult.Failure -> base.copy(
                expression = expression,
                resultDisplay = evaluation.message,
                rawResult = "0",
                isEvaluated = false,
                errorMessage = evaluation.message
            )
        }
    }

    /**
     * Индекс начала числа в конце выражения или -1, если выражение
     * заканчивается не числом.
     */
    private fun currentNumberStart(expression: String): Int {
        if (expression.isEmpty()) return -1
        val last = expression.last()
        if (!(last.isDigit() || last == '.')) return -1

        var start = expression.length
        while (start > 0) {
            val c = expression[start - 1]
            when {
                c.isDigit() || c == '.' || c == 'E' || c == 'e' -> start--
                (c == CalculatorSymbols.MINUS || c == '-' || c == '+') &&
                    start > 1 && (expression[start - 2] == 'E' || expression[start - 2] == 'e') -> start--
                else -> return start
            }
        }
        return start
    }

    private fun isUnaryMinusAt(expression: String, index: Int): Boolean {
        if (expression.getOrNull(index) != CalculatorSymbols.MINUS) return false
        if (index == 0) return true
        val previous = expression[index - 1]
        return previous == '(' || CalculatorSymbols.isBinaryOperator(previous)
    }

    private fun unmatchedOpenParentheses(expression: String): Int {
        var count = 0
        for (c in expression) {
            when (c) {
                '(' -> count++
                ')' -> count--
            }
        }
        return count
    }

    private fun containsCalculation(expression: String): Boolean {
        for (index in expression.indices) {
            when (expression[index]) {
                CalculatorSymbols.TIMES, CalculatorSymbols.DIVIDE, '%', '(', ')' -> return true
                '+', CalculatorSymbols.MINUS -> {
                    // Минус в экспоненциальной записи (1E−10) не является вычислением.
                    val previous = if (index > 0) expression[index - 1] else null
                    if (index > 0 && previous != 'E' && previous != 'e') return true
                }
            }
        }
        return false
    }

    companion object {
        const val MAX_HISTORY = 50
        const val MAX_EXPRESSION_LENGTH = 42
        const val MAX_INPUT_DIGITS = 12
    }
}
