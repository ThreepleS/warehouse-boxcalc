package com.warehouse.boxcalc.domain

import kotlinx.serialization.Serializable

/**
 * One container level in a product's packaging hierarchy, ordered from largest to smallest.
 * [countPerUnit] specifies how many items of the next smaller level (or pieces for the last level)
 * fit inside one unit of this level.
 */
@Serializable
data class PackagingLevel(
  val id: String,
  val name: String,
  val countPerUnit: Int,
)

@Serializable
data class Product(
  val id: String,
  val name: String,
  val levels: List<PackagingLevel>,
)

data class LevelBreakdown(
  val levelId: String,
  val name: String,
  val count: Long,
  val piecesPerUnit: Long,
  val totalPieces: Long,
)

data class CalculationResult(
  val targetPieces: Long,
  val levels: List<LevelBreakdown>,
  val loosePieces: Long,
)

object BoxCalculator {
  /**
   * Computes how many base pieces correspond to 1 unit of each level in [levels].
   * Index i in the returned list matches index i in [levels].
   */
  fun piecesPerLevel(levels: List<PackagingLevel>): List<Long> {
    if (levels.isEmpty()) return emptyList()
    val result = LongArray(levels.size)
    var multiplier = 1L
    for (i in levels.lastIndex downTo 0) {
      val count = levels[i].countPerUnit.coerceAtLeast(1).toLong()
      multiplier = safeMultiply(multiplier, count)
      result[i] = multiplier
    }
    return result.toList()
  }

  fun totalPiecesPerTopLevel(product: Product): Long {
    return piecesPerLevel(product.levels).firstOrNull() ?: 1L
  }

  fun calculate(product: Product, targetPieces: Long): CalculationResult {
    val safeTarget = targetPieces.coerceAtLeast(0L)
    val levelPieceSizes = piecesPerLevel(product.levels)
    var remaining = safeTarget
    val breakdown = product.levels.mapIndexed { index, level ->
      val unitPieces = levelPieceSizes[index]
      val count = if (unitPieces > 0L) remaining / unitPieces else 0L
      val total = count * unitPieces
      remaining -= total
      LevelBreakdown(
        levelId = level.id,
        name = level.name,
        count = count,
        piecesPerUnit = unitPieces,
        totalPieces = total,
      )
    }
    return CalculationResult(
      targetPieces = safeTarget,
      levels = breakdown,
      loosePieces = remaining,
    )
  }

  fun formatPackagingSummary(product: Product): String {
    if (product.levels.isEmpty()) return "поштучно"
    val topPieces = totalPiecesPerTopLevel(product)
    if (product.levels.size == 1) {
      return "${formatNumber(topPieces)} шт"
    }
    val multipliers = product.levels.joinToString(" × ") { it.countPerUnit.toString() }
    return "$multipliers = ${formatNumber(topPieces)} шт"
  }

  private fun safeMultiply(a: Long, b: Long): Long {
    if (a == 0L || b == 0L) return 0L
    return if (a > Long.MAX_VALUE / b) Long.MAX_VALUE else a * b
  }
}

object ExpressionEvaluator {
  fun evaluate(expression: String): Long {
    if (expression.isBlank()) return 0L
    val parts = expression.split('+')
    var sum = 0L
    for (part in parts) {
      val trimmed = part.trim()
      if (trimmed.isEmpty()) continue
      val value = trimmed.toLongOrNull() ?: continue
      sum = if (sum > Long.MAX_VALUE - value) Long.MAX_VALUE else sum + value
    }
    return sum
  }
}

fun formatNumber(value: Long): String {
  val digits = value.toString()
  if (digits.length <= 3) return digits
  val sb = StringBuilder(digits.length + digits.length / 3)
  var count = 0
  for (i in digits.lastIndex downTo 0) {
    if (count > 0 && count % 3 == 0 && digits[i] != '-') {
      sb.append(' ')
    }
    sb.append(digits[i])
    count++
  }
  return sb.reverse().toString()
}

