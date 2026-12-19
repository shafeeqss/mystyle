package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val type: String,
    val articleNo: String,
    val brandName: String,
    val colour: String,
    val rate: Double,
    val photoPath: String?,
    val size5: Int,
    val size6: Int,
    val size7: Int,
    val size8: Int,
    val size9: Int,
    val size10: Int,
    val size11: Int,
    val size12: Int,
    val updatedAt: Long,
)

fun ProductEntity.toDomain(): FootwearProduct =
    FootwearProduct(
        id = id,
        category = FootwearCategory.fromLabel(category),
        type = FootwearType.fromLabel(type),
        articleNo = articleNo,
        brandName = brandName,
        colour = colour,
        rate = rate,
        photoPath = photoPath,
        sizeStocks = linkedMapOf(
            5 to size5,
            6 to size6,
            7 to size7,
            8 to size8,
            9 to size9,
            10 to size10,
            11 to size11,
            12 to size12,
        ),
        updatedAt = updatedAt,
    )

fun FootwearProduct.toEntity(): ProductEntity =
    ProductEntity(
        id = id,
        category = category.label,
        type = type.label,
        articleNo = articleNo.trim(),
        brandName = brandName.trim(),
        colour = colour.trim(),
        rate = rate,
        photoPath = photoPath,
        size5 = stockForSize(5),
        size6 = stockForSize(6),
        size7 = stockForSize(7),
        size8 = stockForSize(8),
        size9 = stockForSize(9),
        size10 = stockForSize(10),
        size11 = stockForSize(11),
        size12 = stockForSize(12),
        updatedAt = updatedAt,
    )
