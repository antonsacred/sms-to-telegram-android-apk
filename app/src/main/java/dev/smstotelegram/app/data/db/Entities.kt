package dev.smstotelegram.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class EventKind { SMS, TEST }
enum class EventStatus { PENDING, SENT, FAILED }

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: EventKind,
    val status: EventStatus,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "sender_encrypted") val senderEncrypted: String?,
    @ColumnInfo(name = "body_encrypted") val bodyEncrypted: String,
    val detail: String? = null,
    val truncated: Boolean = false,
    @ColumnInfo(name = "config_revision") val configRevision: Int,
)

@Entity(tableName = "statistics")
data class StatisticsEntity(
    @PrimaryKey val id: Int = 1,
    val received: Long = 0,
    val delivered: Long = 0,
    val failed: Long = 0,
    @ColumnInfo(name = "last_success_at") val lastSuccessAt: Long? = null,
    @ColumnInfo(name = "last_failure_at") val lastFailureAt: Long? = null,
)
