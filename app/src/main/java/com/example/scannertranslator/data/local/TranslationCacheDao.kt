package com.example.scannertranslator.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.scannertranslator.data.local.entity.TranslationCacheEntity

@Dao
interface TranslationCacheDao {

    @Query(
        "SELECT * FROM translation_cache " +
            "WHERE cacheKey = :cacheKey AND createdAt >= :minCreatedAt LIMIT 1"
    )
    suspend fun find(cacheKey: String, minCreatedAt: Long): TranslationCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: TranslationCacheEntity)

    @Query("DELETE FROM translation_cache")
    suspend fun clear()
}
