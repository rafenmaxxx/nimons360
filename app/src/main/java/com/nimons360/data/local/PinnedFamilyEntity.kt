package com.nimons360.data.local

import androidx.room.Entity

@Entity(tableName = "pinned_families", primaryKeys = ["id", "userId"])
data class PinnedFamilyEntity(
    val id: Int,
    val userId: String,
    val name: String,
    val iconUrl: String
)
