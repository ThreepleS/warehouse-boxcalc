package com.warehouse.boxcalc.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BoxCalculatorTest {

  @Test
  fun calculate_twoBoxLevels_breaksDownExactAndRemainder() {
    val product =
      Product(
        id = "p1",
        name = "Тон 120",
        levels =
          listOf(
            PackagingLevel("big", "Большая коробка", 12),
            PackagingLevel("small", "Маленькая коробка", 6),
          ),
      )

    val result = BoxCalculator.calculate(product, 1600L)

    assertEquals(1600L, result.targetPieces)
    assertEquals(2, result.levels.size)
    assertEquals(22L, result.levels[0].count)
    assertEquals(72L, result.levels[0].piecesPerUnit)
    assertEquals(1584L, result.levels[0].totalPieces)
    assertEquals(2L, result.levels[1].count)
    assertEquals(6L, result.levels[1].piecesPerUnit)
    assertEquals(12L, result.levels[1].totalPieces)
    assertEquals(4L, result.loosePieces)
  }

  @Test
  fun calculate_singleBoxLevel_worksProperly() {
    val product =
      Product(
        id = "p2",
        name = "Товар Б",
        levels = listOf(PackagingLevel("box", "Коробка", 24)),
      )

    val result = BoxCalculator.calculate(product, 100L)

    assertEquals(4L, result.levels[0].count)
    assertEquals(96L, result.levels[0].totalPieces)
    assertEquals(4L, result.loosePieces)
  }

  @Test
  fun calculate_threeBoxLevels_palletBigSmall() {
    val product =
      Product(
        id = "p3",
        name = "Паллетный товар",
        levels =
          listOf(
            PackagingLevel("pallet", "Паллета", 10),
            PackagingLevel("big", "Большая коробка", 12),
            PackagingLevel("small", "Маленькая коробка", 6),
          ),
      )

    val result = BoxCalculator.calculate(product, 1500L)

    assertEquals(2L, result.levels[0].count) // 2 * 720 = 1440
    assertEquals(0L, result.levels[1].count) // 60 < 72
    assertEquals(10L, result.levels[2].count) // 10 * 6 = 60
    assertEquals(0L, result.loosePieces)
  }

  @Test
  fun calculate_zeroOrNoLevels_handlesGracefully() {
    val product = Product(id = "p4", name = "Россыпь", levels = emptyList())
    val result = BoxCalculator.calculate(product, 35L)

    assertEquals(0, result.levels.size)
    assertEquals(35L, result.loosePieces)

    val zeroResult = BoxCalculator.calculate(product, 0L)
    assertEquals(0L, zeroResult.loosePieces)
  }

  @Test
  fun expressionEvaluator_sumsAndHandlesTrailingPlus() {
    assertEquals(0L, ExpressionEvaluator.evaluate(""))
    assertEquals(1600L, ExpressionEvaluator.evaluate("1600"))
    assertEquals(1600L, ExpressionEvaluator.evaluate("800+800"))
    assertEquals(800L, ExpressionEvaluator.evaluate("800+"))
  }

  @Test
  fun formatNumber_addsThousandsSpaces() {
    assertEquals("0", formatNumber(0))
    assertEquals("72", formatNumber(72))
    assertEquals("1 600", formatNumber(1600))
    assertEquals("1 234 567", formatNumber(1234567))
  }
}

