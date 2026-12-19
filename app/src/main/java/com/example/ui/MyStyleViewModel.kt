package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FOOTWEAR_SIZES
import com.example.data.FootwearCategory
import com.example.data.FootwearProduct
import com.example.data.FootwearType
import com.example.data.ProductRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductEditorState(
    val editingProductId: Long = 0L,
    val originalPhotoPath: String? = null,
    val photoPath: String? = null,
    val category: FootwearCategory = FootwearCategory.LADIES,
    val type: FootwearType = FootwearType.CHAPPAL,
    val articleNo: String = "",
    val brandName: String = "",
    val colour: String = "",
    val rateInput: String = "",
    val sizeInputs: Map<Int, String> = FOOTWEAR_SIZES.associateWith { "0" },
    val articleError: Boolean = false,
    val brandError: Boolean = false,
    val colourError: Boolean = false,
    val rateError: Boolean = false,
    val isSaving: Boolean = false,
    val isPickingPhoto: Boolean = false,
) {
    val isEditing: Boolean get() = editingProductId != 0L

    val totalPairsPreview: Int
        get() = FOOTWEAR_SIZES.sumOf { size ->
            (sizeInputs[size]?.toIntOrNull() ?: 0).coerceAtLeast(0)
        }
}

data class MyStyleUiState(
    val isAdminMode: Boolean = false,
    val selectedCategory: FootwearCategory = FootwearCategory.LADIES,
    val searchQuery: String = "",
    val filteredProducts: List<FootwearProduct> = emptyList(),
    val categoryProductCounts: Map<FootwearCategory, Int> = FootwearCategory.entries.associateWith { 0 },
    val categoryTotalPairs: Int = 0,
    val isLoading: Boolean = true,
    val showLoginDialog: Boolean = false,
    val loginPassword: String = "",
    val loginError: Boolean = false,
    val editorState: ProductEditorState? = null,
    val productPendingDelete: FootwearProduct? = null,
    val previewProduct: FootwearProduct? = null,
)

private data class SessionState(
    val isAdminMode: Boolean = false,
    val selectedCategory: FootwearCategory = FootwearCategory.LADIES,
    val searchQuery: String = "",
    val showLoginDialog: Boolean = false,
    val loginPassword: String = "",
    val loginError: Boolean = false,
    val editorState: ProductEditorState? = null,
    val productPendingDelete: FootwearProduct? = null,
    val previewProduct: FootwearProduct? = null,
)

class MyStyleViewModel(
    private val repository: ProductRepository,
) : ViewModel() {

    private val sessionState = MutableStateFlow(SessionState())
    private val tempPickedPhotoPaths = mutableSetOf<String>()

    val uiState: StateFlow<MyStyleUiState> =
        combine(repository.allProducts, sessionState) { allProducts, session ->
            val counts = FootwearCategory.entries.associateWith { cat ->
                allProducts.count { it.category == cat }
            }
            val categoryProducts = allProducts.filter { it.category == session.selectedCategory }
            val totalPairsInCat = categoryProducts.sumOf { it.totalPairs }
            val query = session.searchQuery.trim()
            val filtered = if (query.isEmpty()) {
                categoryProducts
            } else {
                categoryProducts.filter { product ->
                    product.articleNo.contains(query, ignoreCase = true) ||
                        product.brandName.contains(query, ignoreCase = true)
                }
            }

            MyStyleUiState(
                isAdminMode = session.isAdminMode,
                selectedCategory = session.selectedCategory,
                searchQuery = session.searchQuery,
                filteredProducts = filtered,
                categoryProductCounts = counts,
                categoryTotalPairs = totalPairsInCat,
                isLoading = false,
                showLoginDialog = session.showLoginDialog,
                loginPassword = session.loginPassword,
                loginError = session.loginError,
                editorState = session.editorState,
                productPendingDelete = session.productPendingDelete,
                previewProduct = session.previewProduct,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MyStyleUiState(isLoading = true),
        )

    fun selectCategory(category: FootwearCategory) {
        sessionState.update { it.copy(selectedCategory = category) }
    }

    fun updateSearchQuery(query: String) {
        sessionState.update { it.copy(searchQuery = query) }
    }

    fun openAdminLogin() {
        sessionState.update {
            it.copy(
                showLoginDialog = true,
                loginPassword = "",
                loginError = false,
            )
        }
    }

    fun dismissAdminLogin() {
        sessionState.update {
            it.copy(
                showLoginDialog = false,
                loginPassword = "",
                loginError = false,
            )
        }
    }

    fun updateLoginPassword(password: String) {
        sessionState.update {
            it.copy(
                loginPassword = password,
                loginError = false,
            )
        }
    }

    fun submitAdminLogin() {
        val entered = sessionState.value.loginPassword.trim()
        if (entered == ADMIN_PASSWORD) {
            sessionState.update {
                it.copy(
                    isAdminMode = true,
                    showLoginDialog = false,
                    loginPassword = "",
                    loginError = false,
                )
            }
        } else {
            sessionState.update { it.copy(loginError = true) }
        }
    }

    fun logoutAdmin() {
        val pendingEditor = sessionState.value.editorState
        if (pendingEditor != null) {
            cleanupUnusedTempPhotos(keepPath = pendingEditor.originalPhotoPath)
        }
        sessionState.update {
            it.copy(
                isAdminMode = false,
                editorState = null,
                productPendingDelete = null,
            )
        }
    }

    fun openAddProduct() {
        if (!sessionState.value.isAdminMode) return
        val activeCategory = sessionState.value.selectedCategory
        sessionState.update {
            it.copy(
                editorState = ProductEditorState(
                    category = activeCategory,
                ),
            )
        }
    }

    fun openEditProduct(product: FootwearProduct) {
        if (!sessionState.value.isAdminMode) return
        val rateText = if (product.rate % 1.0 == 0.0) {
            product.rate.toLong().toString()
        } else {
            product.rate.toString()
        }
        sessionState.update {
            it.copy(
                editorState = ProductEditorState(
                    editingProductId = product.id,
                    originalPhotoPath = product.photoPath,
                    photoPath = product.photoPath,
                    category = product.category,
                    type = product.type,
                    articleNo = product.articleNo,
                    brandName = product.brandName,
                    colour = product.colour,
                    rateInput = rateText,
                    sizeInputs = FOOTWEAR_SIZES.associateWith { size ->
                        product.stockForSize(size).toString()
                    },
                ),
            )
        }
    }

    fun dismissEditor() {
        val currentEditor = sessionState.value.editorState
        cleanupUnusedTempPhotos(keepPath = currentEditor?.originalPhotoPath)
        sessionState.update { it.copy(editorState = null) }
    }

    fun onEditorCategorySelected(category: FootwearCategory) {
        updateEditor { it.copy(category = category) }
    }

    fun onEditorTypeSelected(type: FootwearType) {
        updateEditor { it.copy(type = type) }
    }

    fun onEditorArticleChanged(value: String) {
        updateEditor { it.copy(articleNo = value, articleError = false) }
    }

    fun onEditorBrandChanged(value: String) {
        updateEditor { it.copy(brandName = value, brandError = false) }
    }

    fun onEditorColourChanged(value: String) {
        updateEditor { it.copy(colour = value, colourError = false) }
    }

    fun onEditorRateChanged(value: String) {
        val sanitized = value.filter { it.isDigit() || it == '.' }
        if (sanitized.count { it == '.' } <= 1) {
            updateEditor { it.copy(rateInput = sanitized, rateError = false) }
        }
    }

    fun onEditorSizeChanged(size: Int, value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(4)
        updateEditor { editor ->
            val updated = editor.sizeInputs.toMutableMap()
            updated[size] = digitsOnly
            editor.copy(sizeInputs = updated)
        }
    }

    fun onEditorSizeDelta(size: Int, delta: Int) {
        updateEditor { editor ->
            val current = editor.sizeInputs[size]?.toIntOrNull() ?: 0
            val next = (current + delta).coerceAtLeast(0)
            val updated = editor.sizeInputs.toMutableMap()
            updated[size] = next.toString()
            editor.copy(sizeInputs = updated)
        }
    }

    fun onEditorPhotoPicked(uri: Uri) {
        updateEditor { it.copy(isPickingPhoto = true) }
        viewModelScope.launch {
            val savedPath = repository.persistPickedPhoto(uri)
            if (savedPath != null) {
                tempPickedPhotoPaths.add(savedPath)
            }
            updateEditor { editor ->
                editor.copy(
                    photoPath = savedPath ?: editor.photoPath,
                    isPickingPhoto = false,
                )
            }
        }
    }

    fun onEditorPhotoRemoved() {
        updateEditor { it.copy(photoPath = null) }
    }

    fun saveEditorProduct() {
        val editor = sessionState.value.editorState ?: return
        if (!sessionState.value.isAdminMode || editor.isSaving) return

        val article = editor.articleNo.trim()
        val brand = editor.brandName.trim()
        val colour = editor.colour.trim()
        val rate = editor.rateInput.trim().toDoubleOrNull()

        val articleErr = article.isEmpty()
        val brandErr = brand.isEmpty()
        val colourErr = colour.isEmpty()
        val rateErr = rate == null || rate <= 0.0

        if (articleErr || brandErr || colourErr || rateErr) {
            updateEditor {
                it.copy(
                    articleError = articleErr,
                    brandError = brandErr,
                    colourError = colourErr,
                    rateError = rateErr,
                )
            }
            return
        }

        updateEditor { it.copy(isSaving = true) }

        val sizeStocks = FOOTWEAR_SIZES.associateWith { size ->
            (editor.sizeInputs[size]?.toIntOrNull() ?: 0).coerceAtLeast(0)
        }

        val product = FootwearProduct(
            id = editor.editingProductId,
            category = editor.category,
            type = editor.type,
            articleNo = article,
            brandName = brand,
            colour = colour,
            rate = rate!!,
            photoPath = editor.photoPath,
            sizeStocks = sizeStocks,
        )

        viewModelScope.launch {
            repository.saveProduct(
                product = product,
                previousPhotoPath = editor.originalPhotoPath,
            )
            cleanupUnusedTempPhotos(keepPath = editor.photoPath)
            sessionState.update {
                it.copy(
                    editorState = null,
                    selectedCategory = product.category,
                )
            }
        }
    }

    fun adjustStock(product: FootwearProduct, size: Int, delta: Int) {
        if (!sessionState.value.isAdminMode) return
        viewModelScope.launch {
            repository.adjustSizeStock(product, size, delta)
        }
    }

    fun requestDeleteProduct(product: FootwearProduct) {
        if (!sessionState.value.isAdminMode) return
        sessionState.update { it.copy(productPendingDelete = product) }
    }

    fun dismissDeleteDialog() {
        sessionState.update { it.copy(productPendingDelete = null) }
    }

    fun confirmDeleteProduct() {
        val product = sessionState.value.productPendingDelete ?: return
        if (!sessionState.value.isAdminMode) return
        sessionState.update { it.copy(productPendingDelete = null) }
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    fun openPhotoPreview(product: FootwearProduct) {
        sessionState.update { it.copy(previewProduct = product) }
    }

    fun dismissPhotoPreview() {
        sessionState.update { it.copy(previewProduct = null) }
    }

    private fun updateEditor(transform: (ProductEditorState) -> ProductEditorState) {
        sessionState.update { current ->
            val editor = current.editorState ?: return@update current
            current.copy(editorState = transform(editor))
        }
    }

    private fun cleanupUnusedTempPhotos(keepPath: String?) {
        val toDelete = tempPickedPhotoPaths.filter { it != keepPath }
        tempPickedPhotoPaths.clear()
        if (toDelete.isEmpty()) return
        viewModelScope.launch {
            toDelete.forEach { repository.discardTempPhoto(it) }
        }
    }

    companion object {
        private const val ADMIN_PASSWORD = "7088"

        fun factory(repository: ProductRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MyStyleViewModel(repository) as T
                }
            }
    }
}
