package com.cricguru.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface WishlistDao {

    @Insert
    suspend fun addToWishlist(item: WishlistItem)

    @Query("SELECT * FROM wishlist ORDER BY id DESC")
    suspend fun getAllWishlistItems(): List<WishlistItem>

    @Query("DELETE FROM wishlist WHERE id = :itemId")
    suspend fun removeFromWishlist(itemId: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM wishlist WHERE productName = :name)")
    suspend fun isInWishlist(name: String): Boolean
}