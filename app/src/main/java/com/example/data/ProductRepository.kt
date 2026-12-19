package com.example.data

import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProductRepository(
    private val productDao: ProductDao,
    private val photoStorageHelper: PhotoStorageHelper,
) {
    val allProducts: Flow<List<FootwearProduct>> =
        productDao.observeAllProducts().map { entities ->
            entities.map { it.toDomain() }
        }

    suspend fun persistPickedPhoto(uri: Uri): String? =
        photoStorageHelper.copyPickerUriToInternalStorage(uri)

    suspend fun discardTempPhoto(path: String?) {
        photoStorageHelper.deletePhotoFile(path)
    }

    suspend fun saveProduct(
        product: FootwearProduct,
        previousPhotoPath: String? = null,
    ) {
        val now = System.currentTimeMillis()
        val entity = product.copy(updatedAt = now).toEntity()
        if (product.id == 0L) {
            productDao.insertProduct(entity)
        } else {
            productDao.updateProduct(entity)
        }
        if (!previousPhotoPath.isNullOrBlank() && previousPhotoPath != product.photoPath) {
            photoStorageHelper.deletePhotoFile(previousPhotoPath)
        }
    }

    suspend fun adjustSizeStock(product: FootwearProduct, size: Int, delta: Int) {
        val currentQty = product.stockForSize(size)
        val nextQty = (currentQty + delta).coerceAtLeast(0)
        if (nextQty == currentQty) return
        val updated = product.withUpdatedSize(size, nextQty).copy(updatedAt = System.currentTimeMillis())
        productDao.updateProduct(updated.toEntity())
    }

    suspend fun deleteProduct(product: FootwearProduct) {
        productDao.deleteProductById(product.id)
        photoStorageHelper.deletePhotoFile(product.photoPath)
    }
}
