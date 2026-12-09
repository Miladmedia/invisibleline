package com.invisibleline.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.invisibleline.app.domain.model.CapsuleContentType

@Entity(tableName = "capsule_items")
data class CapsuleItemEntity(
    @PrimaryKey val id: String,
    val type: CapsuleContentType,
    val textContent: String?,
    val localFilePath: String?,
    val isFromPartner: Boolean,
    val createdAtMillis: Long,
    val isUnlocked: Boolean = false
)

@Entity(tableName = "golden_cards")
data class GoldenCardEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val remainingQuota: Int,
    val maxQuota: Int,
    val resetPeriod: String // "WEEKLY" or "MONTHLY"
)

@Entity(tableName = "custom_moods")
data class CustomMoodEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val iconName: String,
    val accentHex: Long
)
