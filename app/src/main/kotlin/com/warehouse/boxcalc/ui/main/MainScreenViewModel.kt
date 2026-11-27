package com.warehouse.boxcalc.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.warehouse.boxcalc.data.DefaultProductRepository
import com.warehouse.boxcalc.data.ProductRepository
import com.warehouse.boxcalc.domain.BoxCalculator
import com.warehouse.boxcalc.domain.CalculationResult
import com.warehouse.boxcalc.domain.ExpressionEvaluator
import com.warehouse.boxcalc.domain.PackagingLevel
import com.warehouse.boxcalc.domain.Product
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class PackagingLevelDraft(
  val id: String,
  val name: String,
  val countPerUnitText: String,
)

data class MainScreenUiState(
  val products: List<Product> = emptyList(),
  val selectedProduct: Product? = null,
  val expression: String = "",
  val targetPieces: Long = 0L,
  val calculation: CalculationResult? = null,
)

class MainScreenViewModel(
  private val repository: ProductRepository,
) : ViewModel() {

  private val expressionFlow = MutableStateFlow("")

  val uiState: StateFlow<MainScreenUiState> =
    combine(
      repository.products,
      repository.selectedProductId,
      expressionFlow,
    ) { products, selectedId, expression ->
      val selected = products.firstOrNull { it.id == selectedId } ?: products.firstOrNull()
      val targetPieces = ExpressionEvaluator.evaluate(expression)
      val calculation = selected?.let { BoxCalculator.calculate(it, targetPieces) }
      MainScreenUiState(
        products = products,
        selectedProduct = selected,
        expression = expression,
        targetPieces = targetPieces,
        calculation = calculation,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = MainScreenUiState(),
    )

  fun onDigit(digit: String) {
    val current = expressionFlow.value
    val lastPlus = current.lastIndexOf('+')
    val currentSegment = if (lastPlus >= 0) current.substring(lastPlus + 1) else current
    val prefix = if (lastPlus >= 0) current.substring(0, lastPlus + 1) else ""

    val updatedSegment =
      when (digit) {
        "00" -> {
          when {
            currentSegment.isEmpty() || currentSegment == "0" -> "0"
            currentSegment.length + 2 <= MAX_SEGMENT_DIGITS -> "${currentSegment}00"
            else -> currentSegment
          }
        }
        else -> {
          when {
            currentSegment == "0" -> digit
            currentSegment.length < MAX_SEGMENT_DIGITS -> "$currentSegment$digit"
            else -> currentSegment
          }
        }
      }
    expressionFlow.value = "$prefix$updatedSegment"
  }

  fun onPlus() {
    val current = expressionFlow.value
    if (current.isNotEmpty() && !current.endsWith('+')) {
      expressionFlow.value = "$current+"
    }
  }

  fun onBackspace() {
    val current = expressionFlow.value
    if (current.isNotEmpty()) {
      expressionFlow.value = current.dropLast(1)
    }
  }

  fun onClear() {
    expressionFlow.value = ""
  }

  fun onEquals() {
    val current = expressionFlow.value
    if (!current.contains('+')) return
    val total = ExpressionEvaluator.evaluate(current)
    expressionFlow.value = if (total > 0L) total.toString() else ""
  }

  fun onSelectProduct(productId: String) {
    repository.selectProduct(productId)
  }

  fun onSaveProduct(
    editingProductId: String?,
    name: String,
    levels: List<PackagingLevelDraft>,
  ) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return

    val validLevels =
      levels.mapNotNull { draft ->
        val levelName = draft.name.trim()
        val count = draft.countPerUnitText.toIntOrNull()
        if (levelName.isEmpty() || count == null || count < 1) {
          null
        } else {
          PackagingLevel(
            id = draft.id,
            name = levelName,
            countPerUnit = count,
          )
        }
      }

    val product =
      Product(
        id = editingProductId ?: DefaultProductRepository.newId(),
        name = cleanName,
        levels = validLevels,
      )
    repository.upsertProduct(product)
  }

  fun onDeleteProduct(productId: String) {
    repository.deleteProduct(productId)
  }

  private companion object {
    const val MAX_SEGMENT_DIGITS = 7
  }
}
