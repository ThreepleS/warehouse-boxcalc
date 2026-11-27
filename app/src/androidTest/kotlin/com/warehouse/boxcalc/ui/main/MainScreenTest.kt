package com.warehouse.boxcalc.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.warehouse.boxcalc.domain.BoxCalculator
import com.warehouse.boxcalc.domain.PackagingLevel
import com.warehouse.boxcalc.domain.Product
import com.warehouse.boxcalc.ui.theme.BoxCalcTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class MainScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Before
  fun setup() {
    val product =
      Product(
        id = "1",
        name = "Тон 120",
        levels =
          listOf(
            PackagingLevel("big", "Большая коробка", 12),
            PackagingLevel("small", "Маленькая коробка", 6),
          ),
      )
    composeTestRule.setContent {
      BoxCalcTheme {
        MainScreenContent(
          uiState =
            MainScreenUiState(
              products = listOf(product),
              selectedProduct = product,
              expression = "1600",
              targetPieces = 1600L,
              calculation = BoxCalculator.calculate(product, 1600L),
            ),
          onSelectProduct = {},
          onOpenProductList = {},
          onOpenAddProduct = {},
          onOpenEditProduct = {},
          onDigit = {},
          onPlus = {},
          onBackspace = {},
          onClear = {},
          onEquals = {},
        )
      }
    }
  }

  @Test
  fun breakdownValues_areDisplayed() {
    composeTestRule.onNodeWithText("Тон 120").assertExists()
    composeTestRule.onNodeWithText("22").assertExists()
    composeTestRule.onNodeWithText("2").assertExists()
    composeTestRule.onNodeWithText("4").assertExists()
  }
}
