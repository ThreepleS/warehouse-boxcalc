package com.warehouse.boxcalc.ui.main

import com.warehouse.boxcalc.data.CatalogSnapshot
import com.warehouse.boxcalc.data.DefaultProductRepository
import com.warehouse.boxcalc.data.ProductStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainScreenViewModelTest {
  private val testDispatcher = UnconfinedTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun keypadInput_calculatesSelectedProductBreakdown() = runTest {
    val repo = DefaultProductRepository(InMemoryProductStorage())
    val viewModel = MainScreenViewModel(repo)
    val job = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect() }

    viewModel.onDigit("1")
    viewModel.onDigit("6")
    viewModel.onDigit("00")

    val state = viewModel.uiState.value
    assertEquals(1600L, state.targetPieces)
    assertNotNull(state.calculation)
    assertEquals(22L, state.calculation!!.levels[0].count)
    assertEquals(2L, state.calculation!!.levels[1].count)
    assertEquals(4L, state.calculation!!.loosePieces)

    job.cancel()
  }

  @Test
  fun keypadPlusAndEquals_sumsExpressionsCorrectly() = runTest {
    val repo = DefaultProductRepository(InMemoryProductStorage())
    val viewModel = MainScreenViewModel(repo)
    val job = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect() }

    viewModel.onDigit("8")
    viewModel.onDigit("00")
    viewModel.onPlus()
    viewModel.onDigit("8")
    viewModel.onDigit("00")

    assertEquals(1600L, viewModel.uiState.value.targetPieces)
    assertEquals("800+800", viewModel.uiState.value.expression)

    viewModel.onEquals()
    assertEquals("1600", viewModel.uiState.value.expression)
    assertEquals(1600L, viewModel.uiState.value.targetPieces)

    job.cancel()
  }

  @Test
  fun saveAndDeleteProduct_updatesRepositoryAndSelection() = runTest {
    val storage = InMemoryProductStorage()
    val repo = DefaultProductRepository(storage)
    val viewModel = MainScreenViewModel(repo)
    val job = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect() }

    viewModel.onSaveProduct(
      editingProductId = null,
      name = "Тон 500",
      levels = listOf(PackagingLevelDraft("l1", "Короб", "20")),
    )

    val state = viewModel.uiState.value
    assertEquals(2, state.products.size)
    assertEquals("Тон 500", state.selectedProduct?.name)

    viewModel.onDigit("4")
    viewModel.onDigit("5")
    assertEquals(2L, viewModel.uiState.value.calculation?.levels?.first()?.count)
    assertEquals(5L, viewModel.uiState.value.calculation?.loosePieces)

    val addedId = state.selectedProduct!!.id
    viewModel.onDeleteProduct(addedId)
    assertEquals(1, viewModel.uiState.value.products.size)

    job.cancel()
  }
}

private class InMemoryProductStorage : ProductStorage {
  private var snapshot: CatalogSnapshot? = null

  override fun load(): CatalogSnapshot? = snapshot

  override fun save(snapshot: CatalogSnapshot) {
    this.snapshot = snapshot
  }
}
