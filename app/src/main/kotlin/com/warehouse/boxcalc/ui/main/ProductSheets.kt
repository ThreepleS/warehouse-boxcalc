package com.warehouse.boxcalc.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warehouse.boxcalc.data.DefaultProductRepository
import com.warehouse.boxcalc.domain.BoxCalculator
import com.warehouse.boxcalc.domain.PackagingLevel
import com.warehouse.boxcalc.domain.Product
import com.warehouse.boxcalc.domain.formatNumber
import com.warehouse.boxcalc.ui.theme.NothingBlack
import com.warehouse.boxcalc.ui.theme.NothingBorder
import com.warehouse.boxcalc.ui.theme.NothingBorderActive
import com.warehouse.boxcalc.ui.theme.NothingRed
import com.warehouse.boxcalc.ui.theme.NothingRedContainer
import com.warehouse.boxcalc.ui.theme.NothingSurface
import com.warehouse.boxcalc.ui.theme.NothingSurfaceElevated
import com.warehouse.boxcalc.ui.theme.NothingTextMuted
import com.warehouse.boxcalc.ui.theme.NothingTextSecondary
import com.warehouse.boxcalc.ui.theme.NothingWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductListSheet(
  products: List<Product>,
  selectedProductId: String?,
  onSelect: (Product) -> Unit,
  onAddNew: () -> Unit,
  onEdit: (Product) -> Unit,
  onDelete: (Product) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }
  var pendingDelete by remember { mutableStateOf<Product?>(null) }

  val filtered =
    remember(products, query) {
      val trimmed = query.trim()
      if (trimmed.isEmpty()) products
      else products.filter { it.name.contains(trimmed, ignoreCase = true) }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = NothingSurface,
    contentColor = NothingWhite,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 20.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "ТОВАРЫ (${products.size})",
          style = MaterialTheme.typography.labelMedium,
          color = NothingTextSecondary,
        )
        Button(
          onClick = onAddNew,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = NothingRed,
              contentColor = NothingWhite,
            ),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Добавить", fontWeight = FontWeight.SemiBold)
        }
      }

      if (products.size > 4) {
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          modifier = Modifier.fillMaxWidth(),
          placeholder = { Text("Поиск по названию...", color = NothingTextMuted) },
          leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = NothingTextSecondary)
          },
          trailingIcon = {
            if (query.isNotEmpty()) {
              IconButton(onClick = { query = "" }) {
                Icon(Icons.Rounded.Close, contentDescription = "Очистить", tint = NothingTextSecondary)
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = nothingTextFieldColors(),
        )
      }

      Spacer(Modifier.height(12.dp))

      if (filtered.isEmpty()) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(vertical = 32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (products.isEmpty()) "Список товаров пуст" else "Ничего не найдено",
            color = NothingTextSecondary,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.heightIn(max = 420.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(filtered, key = { it.id }) { product ->
            val isSelected = product.id == selectedProductId
            Surface(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onSelect(product) },
              color = if (isSelected) NothingSurfaceElevated else NothingBlack,
              border =
                BorderStroke(
                  width = 1.dp,
                  color = if (isSelected) NothingWhite else NothingBorder,
                ),
              shape = RoundedCornerShape(14.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(8.dp)
                      .clip(CircleShape)
                      .background(if (isSelected) NothingRed else NothingBorderActive),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = NothingWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(Modifier.height(2.dp))
                  Text(
                    text = formatFullLevelDescription(product),
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 13.sp,
                    color = NothingTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(onClick = { onEdit(product) }) {
                  Icon(
                    Icons.Rounded.Edit,
                    contentDescription = "Редактировать",
                    tint = NothingTextSecondary,
                  )
                }
                IconButton(onClick = { pendingDelete = product }) {
                  Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Удалить",
                    tint = NothingRed,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  pendingDelete?.let { product ->
    DeleteConfirmationDialog(
      productName = product.name,
      onConfirm = {
        onDelete(product)
        pendingDelete = null
      },
      onDismiss = { pendingDelete = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorSheet(
  editingProduct: Product?,
  onSave: (name: String, levels: List<PackagingLevelDraft>) -> Unit,
  onDelete: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember(editingProduct?.id) {
    mutableStateOf(editingProduct?.name ?: "")
  }
  val levels =
    remember(editingProduct?.id) {
      mutableStateListOf<PackagingLevelDraft>().apply {
        if (editingProduct != null) {
          addAll(
            editingProduct.levels.map {
              PackagingLevelDraft(
                id = it.id,
                name = it.name,
                countPerUnitText = it.countPerUnit.toString(),
              )
            }
          )
        } else {
          add(
            PackagingLevelDraft(
              id = DefaultProductRepository.newId(),
              name = "Большая коробка",
              countPerUnitText = "12",
            )
          )
          add(
            PackagingLevelDraft(
              id = DefaultProductRepository.newId(),
              name = "Маленькая коробка",
              countPerUnitText = "6",
            )
          )
        }
      }
    }
  var showDeleteDialog by remember { mutableStateOf(false) }

  val isFormValid =
    name.trim().isNotEmpty() &&
      levels.all { draft ->
        draft.name.trim().isNotEmpty() && (draft.countPerUnitText.toIntOrNull() ?: 0) >= 1
      }

  val previewPieceCounts =
    remember(levels.toList()) {
      val parsed =
        levels.map {
          PackagingLevel(
            id = it.id,
            name = it.name.trim(),
            countPerUnit = (it.countPerUnitText.toIntOrNull() ?: 0).coerceAtLeast(1),
          )
        }
      BoxCalculator.piecesPerLevel(parsed)
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = NothingSurface,
    contentColor = NothingWhite,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (editingProduct == null) "НОВЫЙ ТОВАР" else "НАСТРОЙКА ТОВАРА",
          style = MaterialTheme.typography.labelMedium,
          color = NothingTextSecondary,
        )
        if (onDelete != null) {
          TextButton(onClick = { showDeleteDialog = true }) {
            Text("Удалить", color = NothingRed)
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Название / тон товара") },
        placeholder = { Text("Например: Тон 120", color = NothingTextMuted) },
        singleLine = true,
        keyboardOptions =
          KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
          ),
        shape = RoundedCornerShape(14.dp),
        colors = nothingTextFieldColors(),
      )

      Spacer(Modifier.height(18.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "УРОВНИ УПАКОВКИ",
          style = MaterialTheme.typography.labelMedium,
          color = NothingTextSecondary,
        )
        TextButton(
          onClick = {
            val defaultName =
              when (levels.size) {
                0 -> "Коробка"
                1 -> "Большая коробка"
                2 -> "Паллета"
                else -> "Тара ${levels.size + 1}"
              }
            val defaultCount =
              when (levels.size) {
                0 -> "6"
                1 -> "12"
                else -> "10"
              }
            levels.add(
              0,
              PackagingLevelDraft(
                id = DefaultProductRepository.newId(),
                name = defaultName,
                countPerUnitText = defaultCount,
              ),
            )
          },
        ) {
          Icon(
            Icons.Rounded.Add,
            contentDescription = null,
            tint = NothingWhite,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text("Добавить уровень", color = NothingWhite)
        }
      }

      Spacer(Modifier.height(6.dp))

      if (levels.isEmpty()) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = NothingBlack,
          border = BorderStroke(1.dp, NothingBorder),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(
            text = "Нет коробок — расчёт будет только в штуках.",
            modifier = Modifier.padding(14.dp),
            color = NothingTextSecondary,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          levels.forEachIndexed { index, draft ->
            val subUnitLabel =
              if (index == levels.lastIndex) {
                "шт"
              } else {
                levels[index + 1].name.trim().ifEmpty { "уровень ниже" }
              }
            val piecesValid = (draft.countPerUnitText.toIntOrNull() ?: 0) >= 1
            val pieceEquivalent =
              if (piecesValid && levels.subList(index, levels.size).all { (it.countPerUnitText.toIntOrNull() ?: 0) >= 1 }) {
                previewPieceCounts.getOrNull(index)
              } else {
                null
              }

            Surface(
              modifier = Modifier.fillMaxWidth(),
              color = NothingBlack,
              border = BorderStroke(1.dp, NothingBorder),
              shape = RoundedCornerShape(14.dp),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text =
                      if (index == 0 && levels.size > 1) {
                        "УРОВЕНЬ ${index + 1} (САМАЯ КРУПНАЯ)"
                      } else {
                        "УРОВЕНЬ ${index + 1}"
                      },
                    style = MaterialTheme.typography.labelMedium,
                    color = NothingTextSecondary,
                  )
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    if (pieceEquivalent != null) {
                      Text(
                        text = "= ${formatNumber(pieceEquivalent)} шт",
                        style = MaterialTheme.typography.labelMedium,
                        color = NothingWhite,
                      )
                      Spacer(Modifier.width(6.dp))
                    }
                    IconButton(
                      onClick = { levels.removeAt(index) },
                      modifier = Modifier.size(28.dp),
                    ) {
                      Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Удалить уровень",
                        tint = NothingTextMuted,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedTextField(
                    value = draft.name,
                    onValueChange = { newText ->
                      levels[index] = draft.copy(name = newText)
                    },
                    modifier = Modifier.weight(1.35f),
                    label = { Text("Название") },
                    singleLine = true,
                    keyboardOptions =
                      KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                      ),
                    shape = RoundedCornerShape(12.dp),
                    colors = nothingTextFieldColors(),
                  )

                  OutlinedTextField(
                    value = draft.countPerUnitText,
                    onValueChange = { raw ->
                      val digitsOnly = raw.filter { it.isDigit() }.take(5)
                      levels[index] = draft.copy(countPerUnitText = digitsOnly)
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("Внутри ($subUnitLabel)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    isError = draft.countPerUnitText.isNotEmpty() && !piecesValid,
                    keyboardOptions =
                      KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = if (index == levels.lastIndex) ImeAction.Done else ImeAction.Next,
                      ),
                    shape = RoundedCornerShape(12.dp),
                    colors = nothingTextFieldColors(),
                  )
                }
              }
            }
          }
        }
      }

      if (levels.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        val allCountsValid = levels.all { (it.countPerUnitText.toIntOrNull() ?: 0) >= 1 }
        val summaryText =
          if (allCountsValid) {
            val topName = levels.first().name.trim().ifEmpty { "Тара" }
            val chain =
              levels.mapIndexed { idx, draft ->
                val unit =
                  if (idx == levels.lastIndex) "шт"
                  else levels[idx + 1].name.trim().ifEmpty { "ед." }
                "${draft.countPerUnitText} $unit"
              }.joinToString(" × ")
            val total = previewPieceCounts.firstOrNull() ?: 1L
            if (levels.size == 1) {
              "1 $topName = ${formatNumber(total)} шт"
            } else {
              "1 $topName = $chain (${formatNumber(total)} шт)"
            }
          } else {
            "Укажите количество (от 1) для каждого уровня"
          }

        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = if (allCountsValid) NothingSurfaceElevated else NothingRedContainer,
          border = BorderStroke(1.dp, if (allCountsValid) NothingBorderActive else NothingRed),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(
            text = summaryText,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = NothingWhite,
          )
        }
      }

      Spacer(Modifier.height(20.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f).height(50.dp),
          border = BorderStroke(1.dp, NothingBorder),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text("Отмена", color = NothingTextSecondary)
        }
        Button(
          onClick = { onSave(name, levels.toList()) },
          enabled = isFormValid,
          modifier = Modifier.weight(1.4f).height(50.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = NothingRed,
              contentColor = NothingWhite,
              disabledContainerColor = NothingSurfaceElevated,
              disabledContentColor = NothingTextMuted,
            ),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text("Сохранить", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }

  if (showDeleteDialog && editingProduct != null && onDelete != null) {
    DeleteConfirmationDialog(
      productName = editingProduct.name,
      onConfirm = {
        showDeleteDialog = false
        onDelete()
      },
      onDismiss = { showDeleteDialog = false },
    )
  }
}

@Composable
private fun DeleteConfirmationDialog(
  productName: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = NothingSurfaceElevated,
    titleContentColor = NothingWhite,
    textContentColor = NothingTextSecondary,
    title = { Text("Удалить товар?") },
    text = { Text("«$productName» будет удалён из списка.") },
    confirmButton = {
      TextButton(onClick = onConfirm) {
        Text("Удалить", color = NothingRed, fontWeight = FontWeight.SemiBold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Отмена", color = NothingWhite)
      }
    },
  )
}

@Composable
private fun nothingTextFieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedTextColor = NothingWhite,
    unfocusedTextColor = NothingWhite,
    focusedContainerColor = NothingSurfaceElevated,
    unfocusedContainerColor = NothingSurface,
    focusedBorderColor = NothingWhite,
    unfocusedBorderColor = NothingBorder,
    focusedLabelColor = NothingWhite,
    unfocusedLabelColor = NothingTextSecondary,
    cursorColor = NothingRed,
  )

private fun formatFullLevelDescription(product: Product): String {
  if (product.levels.isEmpty()) return "Только штуки"
  val perLevel = BoxCalculator.piecesPerLevel(product.levels)
  val parts =
    product.levels.mapIndexed { idx, lvl ->
      "${lvl.name}: ${formatNumber(perLevel[idx])} шт"
    }
  return parts.joinToString(" • ")
}

