package com.warehouse.boxcalc.data

import com.warehouse.boxcalc.domain.PackagingLevel
import com.warehouse.boxcalc.domain.Product
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class CatalogSnapshot(
  val products: List<Product>,
  val selectedProductId: String? = null,
)

interface ProductStorage {
  fun load(): CatalogSnapshot?
  fun save(snapshot: CatalogSnapshot)
}

class FileProductStorage(private val file: File) : ProductStorage {
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
  }

  override fun load(): CatalogSnapshot? {
    if (!file.exists()) return null
    return runCatching {
      val raw = file.readText(Charsets.UTF_8)
      if (raw.isBlank()) null else json.decodeFromString<CatalogSnapshot>(raw)
    }.getOrNull()
  }

  @Synchronized
  override fun save(snapshot: CatalogSnapshot) {
    file.parentFile?.mkdirs()
    val encoded = json.encodeToString(CatalogSnapshot.serializer(), snapshot)
    val tempFile = File(file.parentFile, "${file.name}.tmp")
    tempFile.writeText(encoded, Charsets.UTF_8)
    if (!tempFile.renameTo(file)) {
      file.writeText(encoded, Charsets.UTF_8)
      tempFile.delete()
    }
  }
}

interface ProductRepository {
  val products: StateFlow<List<Product>>
  val selectedProductId: StateFlow<String?>

  fun selectProduct(productId: String)
  fun upsertProduct(product: Product)
  fun deleteProduct(productId: String)
}

class DefaultProductRepository(
  private val storage: ProductStorage,
) : ProductRepository {
  private val _products: MutableStateFlow<List<Product>>
  private val _selectedProductId: MutableStateFlow<String?>

  override val products: StateFlow<List<Product>>
  override val selectedProductId: StateFlow<String?>

  init {
    val loaded = storage.load()
    if (loaded == null) {
      val initial = defaultSampleProducts()
      _products = MutableStateFlow(initial)
      _selectedProductId = MutableStateFlow(initial.firstOrNull()?.id)
      persist()
    } else {
      val validSelected =
        loaded.selectedProductId?.takeIf { id -> loaded.products.any { it.id == id } }
          ?: loaded.products.firstOrNull()?.id
      _products = MutableStateFlow(loaded.products)
      _selectedProductId = MutableStateFlow(validSelected)
    }
    products = _products.asStateFlow()
    selectedProductId = _selectedProductId.asStateFlow()
  }

  override fun selectProduct(productId: String) {
    if (_products.value.none { it.id == productId }) return
    _selectedProductId.value = productId
    persist()
  }

  override fun upsertProduct(product: Product) {
    val current = _products.value.toMutableList()
    val existingIndex = current.indexOfFirst { it.id == product.id }
    if (existingIndex >= 0) {
      current[existingIndex] = product
    } else {
      current.add(product)
    }
    _products.value = current
    _selectedProductId.value = product.id
    persist()
  }

  override fun deleteProduct(productId: String) {
    val updated = _products.value.filterNot { it.id == productId }
    _products.value = updated
    if (_selectedProductId.value == productId) {
      _selectedProductId.value = updated.firstOrNull()?.id
    }
    persist()
  }

  private fun persist() {
    storage.save(
      CatalogSnapshot(
        products = _products.value,
        selectedProductId = _selectedProductId.value,
      )
    )
  }

  companion object {
    fun newId(): String = UUID.randomUUID().toString()

    fun defaultSampleProducts(): List<Product> =
      listOf(
        Product(
          id = "sample-tone-120",
          name = "Пример: Тон 120",
          levels =
            listOf(
              PackagingLevel(id = "lvl-big", name = "Большая коробка", countPerUnit = 12),
              PackagingLevel(id = "lvl-small", name = "Маленькая коробка", countPerUnit = 6),
            ),
        )
      )
  }
}

