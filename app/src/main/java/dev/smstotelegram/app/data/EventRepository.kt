package dev.smstotelegram.app.data

import androidx.room.withTransaction
import dev.smstotelegram.app.data.db.AppDao
import dev.smstotelegram.app.data.db.AppDatabase
import dev.smstotelegram.app.data.db.EventEntity
import dev.smstotelegram.app.data.db.EventKind
import dev.smstotelegram.app.data.db.EventStatus
import dev.smstotelegram.app.data.db.StatisticsEntity
import dev.smstotelegram.app.security.CryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

data class EventRecord(
    val id: Long,
    val kind: EventKind,
    val status: EventStatus,
    val createdAt: Long,
    val sender: String?,
    val body: String,
    val detail: String?,
    val truncated: Boolean,
    val configRevision: Int,
)

data class Statistics(
    val received: Long = 0,
    val delivered: Long = 0,
    val failed: Long = 0,
    val lastSuccessAt: Long? = null,
    val lastFailureAt: Long? = null,
)

class EventRepository(
    private val database: AppDatabase,
    private val dao: AppDao,
    private val crypto: CryptoManager,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    val events: Flow<List<EventRecord>> = dao.events().map { rows -> rows.map(::decrypt) }
    val statistics: Flow<Statistics> = dao.statistics().map { it?.toDomain() ?: Statistics() }

    suspend fun addSms(sender: String, body: String, configRevision: Int): Long = database.withTransaction {
        val now = clock()
        val id = dao.insertEvent(
            EventEntity(
                kind = EventKind.SMS,
                status = EventStatus.PENDING,
                createdAt = now,
                senderEncrypted = crypto.encrypt(sender),
                bodyEncrypted = crypto.encrypt(body),
                configRevision = configRevision,
            ),
        )
        val stats = dao.currentStatistics() ?: StatisticsEntity()
        dao.putStatistics(stats.copy(received = stats.received + 1))
        prune(now)
        id
    }

    suspend fun addTest(body: String, configRevision: Int): Long = database.withTransaction {
        val now = clock()
        val id = dao.insertEvent(
            EventEntity(
                kind = EventKind.TEST,
                status = EventStatus.PENDING,
                createdAt = now,
                senderEncrypted = null,
                bodyEncrypted = crypto.encrypt(body),
                configRevision = configRevision,
            ),
        )
        prune(now)
        id
    }

    suspend fun event(id: Long): EventRecord? = dao.event(id)?.let(::decrypt)

    suspend fun complete(id: Long, result: EventStatus, detail: String?, truncated: Boolean = false) {
        require(result != EventStatus.PENDING)
        database.withTransaction {
            val event = dao.event(id) ?: return@withTransaction
            if (event.status != EventStatus.PENDING) return@withTransaction
            if (dao.completeEvent(id, result, detail, truncated) == 0 || event.kind != EventKind.SMS) return@withTransaction
            val stats = dao.currentStatistics() ?: StatisticsEntity()
            val now = clock()
            dao.putStatistics(
                when (result) {
                    EventStatus.SENT -> stats.copy(delivered = stats.delivered + 1, lastSuccessAt = now)
                    EventStatus.FAILED -> stats.copy(failed = stats.failed + 1, lastFailureAt = now)
                    EventStatus.PENDING -> stats
                },
            )
        }
    }

    suspend fun clearEvents() = dao.clearEvents()

    suspend fun cleanup() = database.withTransaction { prune(clock()) }

    private suspend fun prune(now: Long) {
        dao.deleteOlderThan(now - RETENTION_MILLIS)
        dao.keepNewest(MAX_EVENTS)
    }

    private fun decrypt(row: EventEntity) = EventRecord(
        id = row.id,
        kind = row.kind,
        status = row.status,
        createdAt = row.createdAt,
        sender = row.senderEncrypted?.let { runCatching { crypto.decrypt(it) }.getOrDefault("Unavailable") },
        body = runCatching { crypto.decrypt(row.bodyEncrypted) }.getOrDefault("Content unavailable"),
        detail = row.detail,
        truncated = row.truncated,
        configRevision = row.configRevision,
    )

    private fun StatisticsEntity.toDomain() = Statistics(received, delivered, failed, lastSuccessAt, lastFailureAt)

    private companion object {
        const val MAX_EVENTS = 1_000
        val RETENTION_MILLIS = TimeUnit.DAYS.toMillis(30)
    }
}
