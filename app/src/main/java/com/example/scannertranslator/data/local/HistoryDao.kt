package com.example.scannertranslator.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.scannertranslator.data.local.entity.HistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {

    @Query("SELECT * FROM history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): HistoryEntity?

    @Query("SELECT * FROM history WHERE imagePath = :imagePath ORDER BY id LIMIT 1")
    suspend fun findByImagePath(imagePath: String): HistoryEntity?

    @Insert
    suspend fun insert(entity: HistoryEntity): Long

    @Query(
        """
        UPDATE history
        SET sourceText = :sourceText,
            translatedText = :translatedText,
            sourceLang = :sourceLang,
            targetLang = :targetLang
        WHERE id = :id
        """
    )
    suspend fun updateTranslation(
        id: Long,
        sourceText: String,
        translatedText: String,
        sourceLang: String,
        targetLang: String
    )

    @Query("UPDATE history SET favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)
}
