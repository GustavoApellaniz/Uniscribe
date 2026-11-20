package com.uniscribe.app.data

import com.uniscribe.app.ai.TranscriptResult
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** A saved result as shown in the UI. */
data class HistoryItem(
    val id: Long,
    val title: String,
    val summary: String,
    val keyPoints: List<String>,
    val transcript: String,
    val createdAt: Instant,
    val durationMs: Long,
)

interface HistoryRepository {
    fun observeAll(): Flow<List<HistoryItem>>
    suspend fun get(id: Long): HistoryItem?
    suspend fun save(result: TranscriptResult, durationMs: Long, createdAt: Instant = Instant.now()): Long
    suspend fun delete(id: Long)
    suspend fun deleteAll()
}

class RoomHistoryRepository(private val dao: HistoryDao) : HistoryRepository {
    override fun observeAll(): Flow<List<HistoryItem>> = dao.observeAll().map { list -> list.map { it.toItem() } }

    override suspend fun get(id: Long): HistoryItem? = dao.get(id)?.toItem()

    override suspend fun save(result: TranscriptResult, durationMs: Long, createdAt: Instant): Long =
        dao.insert(
            HistoryEntity(
                title = result.title,
                summary = result.summary,
                keyPointsJson = json.encodeToString(ListSerializer(String.serializer()), result.keyPoints),
                transcript = result.transcript,
                createdAtMillis = createdAt.toEpochMilli(),
                durationMs = durationMs,
            ),
        )

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun deleteAll() = dao.deleteAll()

    private fun HistoryEntity.toItem() = HistoryItem(
        id = id,
        title = title,
        summary = summary,
        keyPoints = runCatching {
            json.decodeFromString(ListSerializer(String.serializer()), keyPointsJson)
        }.getOrDefault(emptyList()),
        transcript = transcript,
        createdAt = Instant.ofEpochMilli(createdAtMillis),
        durationMs = durationMs,
    )

    private companion object {
        val json = Json
    }
}
