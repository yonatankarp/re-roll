package com.yonatankarp.reroll.importer.value

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * A finite [number] written in the fewest digits that read back as it: plainly from a millionth up to 10^21, with a
 * decimal point only where it has a fraction, and otherwise as one digit, the rest after a point, and a signed exponent
 * (`1e+21`, `1.5e-7`). Negative zero is written `0`.
 */
fun numberText(number: Double): String {
    require(number.isFinite()) { "Not a finite number: $number" }
    if (number == 0.0) return "0"
    if (number < 0) return "-" + numberText(-number)
    // The platform writes at least two digits, so where one reads back as the number too, that one.
    val written = BigDecimal(number.toString())
    val oneDigit = written.round(MathContext(1, RoundingMode.HALF_EVEN))
    val decimal = (if (oneDigit.toDouble() == number) oneDigit else written).stripTrailingZeros()
    val digits = decimal.unscaledValue().toString()
    val count = digits.length
    val point = count - decimal.scale()
    return when {
        point in count..21 -> digits + "0".repeat(point - count)
        point in 1..21 -> digits.substring(0, point) + "." + digits.substring(point)
        point in -5..0 -> "0." + "0".repeat(-point) + digits
        else -> {
            val exponent = point - 1
            val sign = if (exponent < 0) "-" else "+"
            val mantissa = if (count == 1) digits else digits[0] + "." + digits.substring(1)
            "${mantissa}e$sign${kotlin.math.abs(exponent)}"
        }
    }
}
