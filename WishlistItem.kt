package com.cricguru.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wishlist")
data class WishlistItem(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val productName: String,
    val category: String,
    val price: Int,
    val retailer: String,
    val retailerUrl: String,
    val imageRes: Int
)