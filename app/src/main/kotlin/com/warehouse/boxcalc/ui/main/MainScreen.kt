package com.warehouse.boxcalc.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.warehouse.boxcalc.domain.BoxCalculator
import com.warehouse.boxcalc.domain.CalculationResult
import com.warehouse.boxcalc.domain.LevelBreakdown
import com.warehouse.boxcalc.domain.PackagingLevel
import com.warehouse.boxcalc.domain.Product
import com.warehouse.boxcalc.domain.formatNumber
import com.warehouse.boxcalc.ui.theme.BoxCalcTheme
import com.warehouse.boxcalc.ui.theme.NothingBlack
import com.warehouse.boxcalc.ui.theme.NothingBorder
import com.warehouse.boxcalc.ui.theme.NothingBorderActive
import com.warehouse.boxcalc.ui.theme.NothingRed
import com.warehouse.boxcalc.ui.theme.NothingRedContainer
import com.warehouse.boxcalc.ui.theme.NothingSurface
import com.warehouse.boxcalc.ui.theme.NothingSurfaceElevated
import com.warehouse.boxcalc.ui.theme.NothingSurfaceKey
import com.warehouse.boxcalc.ui.theme.NothingSurfaceKeyAction
import com.warehouse.boxcalc.ui.theme.NothingTextMuted
import com.warehouse.boxcalc.ui.theme.NothingTextSecondary
import com.warehouse.boxcalc.ui.theme.NothingWhite

@Composable
fun MainScreen(
  viewModel: MainScreenViewModel,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  var showProductList by remember { mutableStateOf(false) }
  var showEditor by remember { mutableStateOf(false) }
  var editingProduct by remember { mutableStateOf<Product?>(null) }

  MainScreenContent(
    uiState = uiState,
    onSelectProduct = { viewModel.onSelectProduct(it.id) },
    onOpenProductList = { showProductList = true },
    onOpenAddProduct = {
      editingProduct = null
      showEditor = true
    },
    onOpenEditProduct = { product ->
      editingProduct = product
      showEditor = true
    },
    onDigit = viewModel::onDigit,
    onPlus = viewModel::onPlus,
    onBackspace = viewModel::onBackspace,
    onClear = viewModel::onClear,
    onEquals = viewModel::onEquals,
    modifier = modifier,
  )

  if (showProductList) {
    ProductListSheet(
      products = uiState.products,
      selectedProductId = uiState.selectedProduct?.id,
      onSelect = { product ->
        viewModel.onSelectProduct(product.id)
        showProductList = false
      },
      onAddNew = {
        showProductList = false
        editingProduct = null
        showEditor = true
      },
      onEdit = { product ->
        showProductList = false
        editingProduct = product
        showEditor = true
      },
      onDelete = { product -> viewModel.onDeleteProduct(product.id) },
      onDismiss = { showProductList = false },
    )
  }

  if (showEditor) {
    ProductEditorSheet(
      editingProduct = editingProduct,
      onSave = { name, levels ->
        viewModel.onSaveProduct(
          editingProductId = editingProduct?.id,
          name = name,
          levels = levels,
        )
        showEditor = false
      },
      onDelete =
        editingProduct?.let { target ->
          {
            viewModel.onDeleteProduct(target.id)
            showEditor = false
          }
        },
      onDismiss = { showEditor = false },
    )
  }
}

@Composable
internal fun MainScreenContent(
  uiState: MainScreenUiState,
  onSelectProduct: (Product) -> Unit,
  onOpenProductList: () -> Unit,
  onOpenAddProduct: () -> Unit,
  onOpenEditProduct: (Product) -> Unit,
  onDigit: (String) -> Unit,
  onPlus: () -> Unit,
  onBackspace: () -> Unit,
  onClear: () -> Unit,
  onEquals: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(NothingBlack)
        .safeDrawingPadding()
        .padding(horizontal = 16.dp)
        .padding(top = 8.dp, bottom = 12.dp),
  ) {
    TopHeader(
      productCount = uiState.products.size,
      onOpenProductList = onOpenProductList,
      onOpenAddProduct = onOpenAddProduct,
    )

    if (uiState.products.isNotEmpty()) {
      Spacer(Modifier.height(10.dp))
      ProductChipStrip(
        products = uiState.products,
        selectedProductId = uiState.selectedProduct?.id,
        onSelectProduct = onSelectProduct,
      )
    }

    Spacer(Modifier.height(12.dp))

    val selected = uiState.selectedProduct
    if (selected == null) {
      EmptyCatalogState(
        onAddFirstProduct = onOpenAddProduct,
        modifier = Modifier.weight(1f),
      )
    } else {
      InputQuantityCard(
        product = selected,
        expression = uiState.expression,
        targetPieces = uiState.targetPieces,
        onEditProduct = { onOpenEditProduct(selected) },
        onOpenList = onOpenProductList,
      )

      Spacer(Modifier.height(10.dp))

      BreakdownSection(
        result = uiState.calculation ?: BoxCalculator.calculate(selected, 0L),
        modifier = Modifier.weight(1f),
      )

      Spacer(Modifier.height(10.dp))

      WarehouseKeypad(
        hasExpression = uiState.expression.contains('+'),
        onDigit = onDigit,
        onPlus = onPlus,
        onBackspace = onBackspace,
        onClear = onClear,
        onEquals = onEquals,
      )
    }
  }
}

@Composable
private fun TopHeader(
  productCount: Int,
  onOpenProductList: () -> Unit,
  onOpenAddProduct: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column {
      Text(
        text = "СКЛАД // ФАСОВКА",
        style = MaterialTheme.typography.labelMedium,
        color = NothingRed,
      )
      Text(
        text = "Калькулятор",
        style = MaterialTheme.typography.titleLarge,
        color = NothingWhite,
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Surface(
        modifier =
          Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenProductList),
        color = NothingSurface,
        border = BorderStroke(1.dp, NothingBorder),
        shape = RoundedCornerShape(12.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Товары ($productCount)",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = NothingWhite,
          )
          Spacer(Modifier.width(2.dp))
          Icon(
            Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = NothingTextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Surface(
        modifier =
          Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenAddProduct),
        color = NothingRed,
        shape = RoundedCornerShape(12.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            Icons.Rounded.Add,
            contentDescription = "Добавить товар",
            tint = NothingWhite,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = "Товар",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = NothingWhite,
          )
        }
      }
    }
  }
}

@Composable
private fun ProductChipStrip(
  products: List<Product>,
  selectedProductId: String?,
  onSelectProduct: (Product) -> Unit,
) {
  val splitIndex = (products.size + 1) / 2
  val topRow = products.take(splitIndex)
  val bottomRow = products.drop(splitIndex)

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.padding(end = 4.dp),
    ) {
      topRow.forEach { product ->
        ProductChip(
          product = product,
          isSelected = product.id == selectedProductId,
          onClick = { onSelectProduct(product) },
        )
      }
    }

    if (bottomRow.isNotEmpty()) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(end = 4.dp),
      ) {
        bottomRow.forEach { product ->
          ProductChip(
            product = product,
            isSelected = product.id == selectedProductId,
            onClick = { onSelectProduct(product) },
          )
        }
      }
    }
  }
}

@Composable
private fun ProductChip(
  product: Product,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val topPieces = BoxCalculator.totalPiecesPerTopLevel(product)
  val chipSubtitle =
    if (product.levels.isEmpty()) "шт" else "${formatNumber(topPieces)} шт"

  Surface(
    modifier =
      Modifier
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick),
    color = if (isSelected) NothingSurfaceElevated else NothingSurface,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (isSelected) NothingWhite else NothingBorder,
      ),
    shape = RoundedCornerShape(12.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isSelected) {
        Box(
          modifier =
            Modifier
              .size(6.dp)
              .clip(CircleShape)
              .background(NothingRed),
        )
        Spacer(Modifier.width(8.dp))
      }
      Text(
        text = product.name,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
        color = if (isSelected) NothingWhite else NothingTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = chipSubtitle,
        style = MaterialTheme.typography.labelMedium,
        color = if (isSelected) NothingTextSecondary else NothingTextMuted,
      )
    }
  }
}

@Composable
private fun InputQuantityCard(
  product: Product,
  expression: String,
  targetPieces: Long,
  onEditProduct: () -> Unit,
  onOpenList: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    color = NothingSurface,
    border = BorderStroke(1.dp, NothingBorder),
    shape = RoundedCornerShape(18.dp),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .clickable(onClick = onOpenList),
        ) {
          Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = NothingWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = BoxCalculator.formatPackagingSummary(product),
            style = MaterialTheme.typography.labelMedium,
            color = NothingTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = onEditProduct,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            Icons.Rounded.Edit,
            contentDescription = "Настроить товар",
            tint = NothingTextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      if (expression.contains('+')) {
        Text(
          text = "${expression.replace("+", " + ")} =",
          style = MaterialTheme.typography.labelMedium,
          fontSize = 14.sp,
          color = NothingTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Text(
          text = if (expression.isEmpty()) "Введите заявку" else "Количество",
          style = MaterialTheme.typography.bodyMedium,
          color = NothingTextMuted,
          modifier = Modifier.padding(bottom = 6.dp),
        )
        Row(verticalAlignment = Alignment.Bottom) {
          Text(
            text = formatNumber(targetPieces),
            style =
              MaterialTheme.typography.headlineLarge.copy(
                fontSize = 42.sp,
                lineHeight = 46.sp,
                fontFamily = FontFamily.SansSerif,
              ),
            color = if (targetPieces > 0L) NothingWhite else NothingTextMuted,
            maxLines = 1,
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = "шт",
            style = MaterialTheme.typography.titleMedium,
            color = NothingTextSecondary,
            modifier = Modifier.padding(bottom = 6.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun BreakdownSection(
  result: CalculationResult,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    result.levels.forEach { level ->
      BreakdownRowCard(
        count = level.count,
        title = level.name,
        subtitle = "по ${formatNumber(level.piecesPerUnit)} шт • итого ${formatNumber(level.totalPieces)} шт",
        isHighlighted = level.count > 0L,
      )
    }

    BreakdownRowCard(
      count = result.loosePieces,
      title = if (result.levels.isEmpty()) "Штуки" else "Штуки россыпью",
      subtitle = if (result.levels.isEmpty()) "поштучный учёт" else "остаток поштучно",
      isHighlighted = result.loosePieces > 0L,
    )
  }
}

@Composable
private fun BreakdownRowCard(
  count: Long,
  title: String,
  subtitle: String,
  isHighlighted: Boolean,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    color = if (isHighlighted) NothingSurfaceElevated else NothingSurface,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (isHighlighted) NothingBorderActive else NothingBorder,
      ),
    shape = RoundedCornerShape(16.dp),
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (isHighlighted) {
            Box(
              modifier =
                Modifier
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(NothingRed),
            )
            Spacer(Modifier.width(8.dp))
          }
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isHighlighted) NothingWhite else NothingTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          fontSize = 13.sp,
          color = if (isHighlighted) NothingTextSecondary else NothingTextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(Modifier.width(12.dp))

      Text(
        text = formatNumber(count),
        style =
          MaterialTheme.typography.headlineLarge.copy(
            fontSize = 34.sp,
            lineHeight = 38.sp,
          ),
        color = if (isHighlighted) NothingWhite else NothingTextMuted,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun WarehouseKeypad(
  hasExpression: Boolean,
  onDigit: (String) -> Unit,
  onPlus: () -> Unit,
  onBackspace: () -> Unit,
  onClear: () -> Unit,
  onEquals: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      KeypadDigitButton("7", Modifier.weight(1f)) { onDigit("7") }
      KeypadDigitButton("8", Modifier.weight(1f)) { onDigit("8") }
      KeypadDigitButton("9", Modifier.weight(1f)) { onDigit("9") }
      KeypadIconButton(
        modifier = Modifier.weight(1f),
        containerColor = NothingSurfaceKeyAction,
        onClick = onBackspace,
      ) {
        Icon(
          Icons.AutoMirrored.Rounded.Backspace,
          contentDescription = "Стереть",
          tint = NothingWhite,
          modifier = Modifier.size(22.dp),
        )
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      KeypadDigitButton("4", Modifier.weight(1f)) { onDigit("4") }
      KeypadDigitButton("5", Modifier.weight(1f)) { onDigit("5") }
      KeypadDigitButton("6", Modifier.weight(1f)) { onDigit("6") }
      KeypadActionButton(
        label = "+",
        modifier = Modifier.weight(1f),
        containerColor = NothingSurfaceKeyAction,
        contentColor = NothingWhite,
        onClick = onPlus,
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      KeypadDigitButton("1", Modifier.weight(1f)) { onDigit("1") }
      KeypadDigitButton("2", Modifier.weight(1f)) { onDigit("2") }
      KeypadDigitButton("3", Modifier.weight(1f)) { onDigit("3") }
      KeypadActionButton(
        label = "C",
        modifier = Modifier.weight(1f),
        containerColor = NothingRedContainer,
        contentColor = NothingRed,
        borderColor = NothingRed.copy(alpha = 0.45f),
        onClick = onClear,
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      KeypadDigitButton("0", Modifier.weight(2f)) { onDigit("0") }
      KeypadDigitButton("00", Modifier.weight(1f)) { onDigit("00") }
      KeypadActionButton(
        label = "=",
        modifier = Modifier.weight(1f),
        containerColor = if (hasExpression) NothingRed else NothingSurfaceKeyAction,
        contentColor = NothingWhite,
        onClick = onEquals,
      )
    }
  }
}

@Composable
private fun KeypadDigitButton(
  label: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  KeypadActionButton(
    label = label,
    modifier = modifier,
    containerColor = NothingSurfaceKey,
    contentColor = NothingWhite,
    onClick = onClick,
  )
}

@Composable
private fun KeypadActionButton(
  label: String,
  modifier: Modifier = Modifier,
  containerColor: Color,
  contentColor: Color,
  borderColor: Color = NothingBorder,
  onClick: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  Surface(
    modifier =
      modifier
        .height(58.dp)
        .clip(RoundedCornerShape(16.dp))
        .clickable {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onClick()
        },
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
    shape = RoundedCornerShape(16.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = contentColor,
      )
    }
  }
}

@Composable
private fun KeypadIconButton(
  modifier: Modifier = Modifier,
  containerColor: Color,
  onClick: () -> Unit,
  content: @Composable () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  Surface(
    modifier =
      modifier
        .height(58.dp)
        .clip(RoundedCornerShape(16.dp))
        .clickable {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onClick()
        },
    color = containerColor,
    border = BorderStroke(1.dp, NothingBorder),
    shape = RoundedCornerShape(16.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      content()
    }
  }
}

@Composable
private fun EmptyCatalogState(
  onAddFirstProduct: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(24.dp),
    ) {
      Text(
        text = "Нет добавленных товаров",
        style = MaterialTheme.typography.titleLarge,
        color = NothingWhite,
      )
      Spacer(Modifier.height(8.dp))
      Text(
        text = "Добавьте товар и укажите, сколько коробок и штук в упаковке.",
        style = MaterialTheme.typography.bodyMedium,
        color = NothingTextSecondary,
      )
      Spacer(Modifier.height(20.dp))
      Button(
        onClick = onAddFirstProduct,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = NothingRed,
            contentColor = NothingWhite,
          ),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Добавить товар", fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun MainScreenPreview() {
  val sample =
    Product(
      id = "1",
      name = "Тон 120",
      levels =
        listOf(
          PackagingLevel("1", "Большая коробка", 12),
          PackagingLevel("2", "Маленькая коробка", 6),
        ),
    )
  BoxCalcTheme {
    MainScreenContent(
      uiState =
        MainScreenUiState(
          products = listOf(sample),
          selectedProduct = sample,
          expression = "1600",
          targetPieces = 1600L,
          calculation =
            CalculationResult(
              targetPieces = 1600L,
              levels =
                listOf(
                  LevelBreakdown("1", "Большая коробка", 22L, 72L, 1584L),
                  LevelBreakdown("2", "Маленькая коробка", 2L, 6L, 12L),
                ),
              loosePieces = 4L,
            ),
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
