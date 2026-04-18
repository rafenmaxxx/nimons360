package com.nimons360.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyDao {
    @Query("SELECT * FROM pinned_families WHERE userId = :userId")
    fun getAllPinned(userId:String): Flow<List<PinnedFamilyEntity>>

    @Query("SELECT * FROM pinned_families WHERE userId = :userId")
    suspend fun getAllPinnedOnce(userId:String): List<PinnedFamilyEntity>

    @Insert(onConflict= OnConflictStrategy.REPLACE)
    suspend fun pinFamily(family: PinnedFamilyEntity)

    @Delete
    suspend fun unpinFamily(family: PinnedFamilyEntity)

    @Query("SELECT EXISTS(SELECT 1 FROM pinned_families WHERE id = :familyId AND userId = :userId)")
    suspend fun isPinned(familyId:Int, userId:String): Boolean
}