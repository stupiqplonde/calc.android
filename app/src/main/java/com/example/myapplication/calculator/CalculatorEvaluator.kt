package com.example.myapplication.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Символы, которые используются во внутреннем представлении выражения.
 * Внутри выражения хранятся без пробелов, например: 12×(−3,5) — десятичная
 * точка внутри всегда ".", а отображается как запятая.
 */
object CalculatorSymbols {
    const val MINUS = '−'
    const val TIMES = '×'
    const val DIVIDE = '÷'
    const val GROUP_SPACE = '\u00A0'

    fun isOperator(c: Char): Boolean =
        c == '+' || c == MINUS || c == '-' || c == TIMES || c == DIVIDE || c == '*' || c == '/'

    fun isBinaryOperator(c: Char): Boolean =
        c == '+' || c == MINUS || c == TIMES || c == DIVIDE

    /** Приводит операторы к каноническому виду. */
    fun canonicalize(expression: String): String = buildString(expression.length) {
        for (c in expression) {
            append(
                when (c) {
                    '-' -> MINUS
                    '*' -> TIMES
                    '/' -> DIVIDE
                    else -> c
                }
            )
        }
    }
}

sealed class EvaluationResult {
    data class Success(
        val value: Double,
        val displayResult: String,
        val rawResult: String,
        val normalizedExpression: String
    ) : EvaluationResult()

    data class Failure(val message: String) : EvaluationResult()
}

/**
 * Вычислитель выражений без зависимостей от Android.
 *
 * Поддерживает: +, −, ×, ÷, скобки, унарный минус, проценты и числа
 * в экспоненциальной записи (1.5E−12).
 *
 * Проценты работают как в обычном калькуляторе:
 *  - 200 + 10%  = 220
 *  - 200 − 10%  = 180
 *  - 200 × 10%  = 20
 *  - 50%        = 0,5
 */
object CalculatorEvaluator {

    private const val PRECISION = 12
    private val MATH_CONTEXT = MathContext(PRECISION, RoundingMode.HALF_UP)
    private val SCIENTIFIC_UPPER_BOUND = BigDecimal("10000000000000") // 1e13
    private val SCIENTIFIC_LOWER_BOUND = BigDecimal("0.000000001") // 1e-9

    private const val ERROR_DIVISION_BY_ZERO = "Деление на ноль"
    private const val ERROR_OVERFLOW = "Слишком большое число"
    private const val ERROR_SYNTAX = "Неверное выражение"

    fun evaluate(expression: String): EvaluationResult {
        val prepared = prepareExpression(expression)
            ?: return EvaluationResult.Failure(ERROR_SYNTAX)

        return try {
            val tokens = tokenize(prepared)
            val root = Parser(tokens).parse()
            val value = evaluateNode(root)
            when {
                value.isNaN() -> EvaluationResult.Failure(ERROR_SYNTAX)
                value.isInfinite() -> EvaluationResult.Failure(ERROR_OVERFLOW)
                else -> {
                    val raw = formatRaw(value)
                    EvaluationResult.Success(
                        value = value,
                        displayResult = rawToDisplay(raw),
                        rawResult = raw,
                        normalizedExpression = prepared
                    )
                }
            }
        } catch (error: CalculatorError) {
            EvaluationResult.Failure(error.message ?: ERROR_SYNTAX)
        }
    }

    /**
     * Убирает незавершённые операторы в конце, дописывает недостающие закрывающие
     * скобки и возвращает выражение, готовое к разбору. Для пустого выражения
     * возвращает пустую строку (результат 0).
     */
    fun prepareExpression(expression: String): String? {
        var result = CalculatorSymbols.canonicalize(expression.trim())

        while (result.isNotEmpty()) {
            val last = result.last()
            if (last == '.' || last == '(' || CalculatorSymbols.isBinaryOperator(last)) {
                result = result.dropLast(1)
            } else {
                break
            }
        }

        var balance = 0
        for (c in result) {
            when (c) {
                '(' -> balance++
                ')' -> {
                    balance--
                    if (balance < 0) return null
                }
            }
        }
        if (balance > 0) result += ")".repeat(balance)
        return result
    }

    /** Форматирует число для крупного цифрового дисплея. */
    fun rawToDisplay(raw: String): String {
        var body = raw
        var sign = ""
        if (body.startsWith(CalculatorSymbols.MINUS) || body.startsWith('-')) {
            sign = CalculatorSymbols.MINUS.toString()
            body = body.substring(1)
        }
        val eIndex = body.indexOfFirst { it == 'E' || it == 'e' }
        if (eIndex >= 0) {
            val mantissa = body.substring(0, eIndex).replace('.', ',')
            val exponent = body.substring(eIndex + 1)
                .replace('-', CalculatorSymbols.MINUS)
                .replace("+", "")
            return sign + mantissa + " × 10" + toSuperscript(exponent)
        }
        return sign + formatPlainNumber(body)
    }

    /**
     * Форматирует выражение для строки над результатом: добавляет пробелы
     * вокруг операторов, разделяет разряды и заменяет точку на запятую.
     */
    fun formatExpression(expression: String): String {
        if (expression.isEmpty()) return ""
        val output = StringBuilder(expression.length + 8)
        val number = StringBuilder()

        fun flushNumber() {
            if (number.isEmpty()) return
            val text = number.toString()
            number.setLength(0)
            val eIndex = text.indexOfFirst { it == 'E' || it == 'e' }
            if (eIndex >= 0) {
                val mantissa = text.substring(0, eIndex)
                val exponent = text.substring(eIndex + 1)
                    .replace('-', CalculatorSymbols.MINUS)
                output.append(formatPlainNumber(mantissa))
                    .append(" × 10")
                    .append(toSuperscript(exponent))
            } else {
                output.append(formatPlainNumber(text))
            }
        }

        fun previousNonSpace(index: Int): Char? {
            var i = index - 1
            while (i >= 0 && expression[i].isWhitespace()) i--
            return if (i >= 0) expression[i] else null
        }

        for (i in expression.indices) {
            val c = expression[i]
            when {
                c.isDigit() || c == '.' || c == 'E' || c == 'e' -> number.append(c)
                c == '+' || c == '-' || c == CalculatorSymbols.MINUS -> {
                    if (number.isNotEmpty() && (number.last() == 'E' || number.last() == 'e')) {
                        number.append(c)
                    } else {
                        flushNumber()
                        val prev = previousNonSpace(i)
                        val symbol = if (c == '+') '+' else CalculatorSymbols.MINUS
                        val isUnary = c != '+' && (prev == null || prev == '(' ||
                            CalculatorSymbols.isOperator(prev))
                        if (isUnary) {
                            output.append(symbol)
                        } else {
                            output.append(' ').append(symbol).append(' ')
                        }
                    }
                }
                c == CalculatorSymbols.TIMES || c == '*' -> {
                    flushNumber()
                    output.append(' ').append(CalculatorSymbols.TIMES).append(' ')
                }
                c == CalculatorSymbols.DIVIDE || c == '/' -> {
                    flushNumber()
                    output.append(' ').append(CalculatorSymbols.DIVIDE).append(' ')
                }
                c == '(' || c == ')' || c == '%' -> {
                    flushNumber()
                    output.append(c)
                }
                c.isWhitespace() -> Unit
                else -> {
                    flushNumber()
                    output.append(c)
                }
            }
        }
        flushNumber()
        return output.toString().trimEnd()
    }

    // ---------------------------------------------------------------------
    // Форматирование чисел
    // ---------------------------------------------------------------------

    private fun formatRaw(value: Double): String {
        val rounded = BigDecimal.valueOf(value).round(MATH_CONTEXT)
        if (rounded.compareTo(BigDecimal.ZERO) == 0) return "0"

        val stripped = rounded.stripTrailingZeros()
        val absolute = stripped.abs()
        return if (absolute >= SCIENTIFIC_UPPER_BOUND || absolute < SCIENTIFIC_LOWER_BOUND) {
            val exponent = stripped.precision() - stripped.scale() - 1
            val digits = stripped.unscaledValue().abs().toString()
            val mantissa = if (digits.length == 1) {
                digits
            } else {
                digits.substring(0, 1) + "." + digits.substring(1)
            }
            val sign = if (stripped.signum() < 0) CalculatorSymbols.MINUS.toString() else ""
            val exponentSign = if (exponent < 0) CalculatorSymbols.MINUS.toString() else ""
            sign + mantissa + "E" + exponentSign + kotlin.math.abs(exponent)
        } else {
            stripped.toPlainString().replace('-', CalculatorSymbols.MINUS)
        }
    }

    private fun formatPlainNumber(text: String): String {
        val dotIndex = text.indexOf('.')
        val rawInteger = if (dotIndex >= 0) text.substring(0, dotIndex) else text
        val fraction = if (dotIndex >= 0) text.substring(dotIndex) else ""
        val integer = if (rawInteger.isEmpty()) "0" else rawInteger
        return groupDigits(integer) + fraction.replace('.', ',')
    }

    private fun groupDigits(digits: String): String {
        if (digits.length <= 3) return digits
        val builder = StringBuilder(digits.length + digits.length / 3)
        val firstGroup = digits.length % 3
        var index = 0
        if (firstGroup > 0) {
            builder.append(digits, 0, firstGroup)
            index = firstGroup
        }
        while (index < digits.length) {
            if (builder.isNotEmpty()) builder.append(CalculatorSymbols.GROUP_SPACE)
            builder.append(digits, index, index + 3)
            index += 3
        }
        return builder.toString()
    }

    private fun toSuperscript(text: String): String = buildString(text.length) {
        for (c in text) {
            append(
                when (c) {
                    '0' -> '⁰'
                    '1' -> '¹'
                    '2' -> '²'
                    '3' -> '³'
                    '4' -> '⁴'
                    '5' -> '⁵'
                    '6' -> '⁶'
                    '7' -> '⁷'
                    '8' -> '⁸'
                    '9' -> '⁹'
                    '-', CalculatorSymbols.MINUS -> '⁻'
                    '+' -> '⁺'
                    else -> c
                }
            )
        }
    }

    // ---------------------------------------------------------------------
    // Лексер и парсер
    // ---------------------------------------------------------------------

    private enum class TokenType { NUMBER, OPERATOR, LPAREN, RPAREN, PERCENT }

    private data class Token(
        val type: TokenType,
        val text: String = "",
        val value: Double = 0.0
    )

    private class CalculatorError(message: String) : Exception(message)

    private fun tokenize(expression: String): List<Token> {
        val tokens = ArrayList<Token>()
        var i = 0
        while (i < expression.length) {
            val c = expression[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    var seenDot = false
                    while (i < expression.length && (expression[i].isDigit() || expression[i] == '.')) {
                        if (expression[i] == '.') {
                            if (seenDot) throw CalculatorError(ERROR_SYNTAX)
                            seenDot = true
                        }
                        i++
                    }
                    // Экспоненциальная запись: 1.5E−12
                    if (i < expression.length && (expression[i] == 'E' || expression[i] == 'e')) {
                        val ePosition = i
                        i++
                        if (i < expression.length && (expression[i] == '+' ||
                                expression[i] == '-' || expression[i] == CalculatorSymbols.MINUS)
                        ) {
                            i++
                        }
                        val exponentDigitsStart = i
                        while (i < expression.length && expression[i].isDigit()) i++
                        if (i == exponentDigitsStart) i = ePosition
                    }
                    val text = expression.substring(start, i).replace(CalculatorSymbols.MINUS, '-')
                    val value = text.toDoubleOrNull() ?: throw CalculatorError(ERROR_SYNTAX)
                    if (value.isInfinite()) throw CalculatorError(ERROR_OVERFLOW)
                    tokens.add(Token(TokenType.NUMBER, text, value))
                }
                c == '+' -> {
                    tokens.add(Token(TokenType.OPERATOR, "+"))
                    i++
                }
                c == '-' || c == CalculatorSymbols.MINUS -> {
                    tokens.add(Token(TokenType.OPERATOR, CalculatorSymbols.MINUS.toString()))
                    i++
                }
                c == '*' || c == CalculatorSymbols.TIMES -> {
                    tokens.add(Token(TokenType.OPERATOR, CalculatorSymbols.TIMES.toString()))
                    i++
                }
                c == '/' || c == CalculatorSymbols.DIVIDE -> {
                    tokens.add(Token(TokenType.OPERATOR, CalculatorSymbols.DIVIDE.toString()))
                    i++
                }
                c == '(' -> {
                    tokens.add(Token(TokenType.LPAREN))
                    i++
                }
                c == ')' -> {
                    tokens.add(Token(TokenType.RPAREN))
                    i++
                }
                c == '%' -> {
                    tokens.add(Token(TokenType.PERCENT))
                    i++
                }
                else -> throw CalculatorError(ERROR_SYNTAX)
            }
        }
        return tokens
    }

    private sealed class Node
    private data class NumberNode(val value: Double) : Node()
    private data class UnaryNode(val op: Char, val operand: Node) : Node()
    private data class PercentNode(val operand: Node) : Node()
    private data class BinaryNode(val op: Char, val left: Node, val right: Node) : Node()

    private class Parser(private val tokens: List<Token>) {
        private var position = 0

        fun parse(): Node {
            if (tokens.isEmpty()) return NumberNode(0.0)
            val node = parseExpression()
            if (position != tokens.size) throw CalculatorError(ERROR_SYNTAX)
            return node
        }

        private fun peek(): Token? = tokens.getOrNull(position)

        private fun peekOperator(): Char? {
            val token = peek() ?: return null
            return if (token.type == TokenType.OPERATOR) token.text[0] else null
        }

        private fun parseExpression(): Node {
            var left = parseTerm()
            while (true) {
                val op = peekOperator()
                if (op != '+' && op != CalculatorSymbols.MINUS) break
                position++
                val right = parseTerm()
                left = BinaryNode(op, left, right)
            }
            return left
        }

        private fun parseTerm(): Node {
            var left = parseUnary()
            while (true) {
                val op = peekOperator()
                if (op != CalculatorSymbols.TIMES && op != CalculatorSymbols.DIVIDE) break
                position++
                val right = parseUnary()
                left = BinaryNode(op, left, right)
            }
            return left
        }

        private fun parseUnary(): Node {
            val op = peekOperator()
            if (op == '+' || op == CalculatorSymbols.MINUS) {
                position++
                val operand = parseUnary()
                return if (op == '+') operand else UnaryNode(CalculatorSymbols.MINUS, operand)
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Node {
            var node = parsePrimary()
            while (peek()?.type == TokenType.PERCENT) {
                position++
                node = PercentNode(node)
            }
            return node
        }

        private fun parsePrimary(): Node {
            val token = peek() ?: throw CalculatorError(ERROR_SYNTAX)
            return when (token.type) {
                TokenType.NUMBER -> {
                    position++
                    NumberNode(token.value)
                }
                TokenType.LPAREN -> {
                    position++
                    val node = parseExpression()
                    if (peek()?.type != TokenType.RPAREN) throw CalculatorError(ERROR_SYNTAX)
                    position++
                    node
                }
                else -> throw CalculatorError(ERROR_SYNTAX)
            }
        }
    }

    private fun evaluateNode(node: Node): Double = when (node) {
        is NumberNode -> node.value
        is UnaryNode -> -evaluateNode(node.operand)
        is PercentNode -> evaluateNode(node.operand) / 100.0
        is BinaryNode -> when (node.op) {
            '+' -> {
                val left = evaluateNode(node.left)
                val percent = percentFraction(node.right)
                if (percent != null) left + left * percent else left + evaluateNode(node.right)
            }
            CalculatorSymbols.MINUS -> {
                val left = evaluateNode(node.left)
                val percent = percentFraction(node.right)
                if (percent != null) left - left * percent else left - evaluateNode(node.right)
            }
            CalculatorSymbols.TIMES -> evaluateNode(node.left) * evaluateNode(node.right)
            CalculatorSymbols.DIVIDE -> {
                val divisor = evaluateNode(node.right)
                if (divisor == 0.0) throw CalculatorError(ERROR_DIVISION_BY_ZERO)
                evaluateNode(node.left) / divisor
            }
            else -> throw CalculatorError(ERROR_SYNTAX)
        }
    }

    /**
     * Если узел является процентным выражением, возвращает его долю (0.1 для 10%).
     * Знак перед процентом учитывается: −10% — это −0.1.
     * Для 200 + 10% это даёт 200 + 200 × 0.1.
     */
    private fun percentFraction(node: Node): Double? = when (node) {
        is PercentNode -> evaluateNode(node.operand) / 100.0
        is UnaryNode -> percentFraction(node.operand)?.let { if (node.op == CalculatorSymbols.MINUS) -it else it }
        else -> null
    }
}
