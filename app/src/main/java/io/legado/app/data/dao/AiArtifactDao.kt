package io.legado.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.legado.app.data.entities.AiArtifact
import kotlinx.coroutines.flow.Flow

data class AiArtifactSummary(
    val id: String,
    val taskType: String,
    val bookUrl: String,
    val chapterIndex: Int?,
    val contentHash: String,
    val promptHash: String,
    val modelProfileId: String,
    val status: Int,
    val errorMessage: String?,
    val schemaVersion: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

@Dao
interface AiArtifactDao {

    @Query("select * from ai_artifacts where bookUrl = :bookUrl and taskType = :taskType order by chapterIndex, updatedAt desc")
    fun observeBookArtifacts(bookUrl: String, taskType: String): Flow<List<AiArtifact>>

    @Query(
        """
        select id, taskType, bookUrl, chapterIndex, contentHash, promptHash, modelProfileId, status, errorMessage, schemaVersion, createdAt, updatedAt
        from ai_artifacts
        where bookUrl = :bookUrl and taskType = :taskType
        order by chapterIndex, updatedAt desc
        """
    )
    fun observeBookArtifactSummaries(bookUrl: String, taskType: String): Flow<List<AiArtifactSummary>>

    @Query(
        """
        select id, taskType, bookUrl, chapterIndex, contentHash, promptHash, modelProfileId, status, errorMessage, schemaVersion, createdAt, updatedAt
        from ai_artifacts
        where (:bookUrl is null or bookUrl = :bookUrl)
          and (:taskType is null or taskType = :taskType)
          and (:chapterIndex is null or chapterIndex = :chapterIndex)
        order by updatedAt desc
        limit :limit
        """
    )
    suspend fun queryArtifactSummaries(
        bookUrl: String?,
        taskType: String?,
        chapterIndex: Int?,
        limit: Int
    ): List<AiArtifactSummary>

    @Query(
        """
        select * from ai_artifacts
        where bookUrl = :bookUrl
          and (:chapterIndex is null or chapterIndex = :chapterIndex)
          and taskType = :taskType
          and contentHash = :contentHash
          and promptHash = :promptHash
          and modelProfileId = :modelProfileId
          and status = ${AiArtifact.STATUS_SUCCESS}
        order by updatedAt desc
        limit 1
        """
    )
    suspend fun getCachedArtifact(
        bookUrl: String,
        chapterIndex: Int?,
        taskType: String,
        contentHash: String,
        promptHash: String,
        modelProfileId: String
    ): AiArtifact?

    @Query(
        """
        select * from ai_artifacts
        where (:bookUrl is null or bookUrl = :bookUrl)
          and (:taskType is null or taskType = :taskType)
          and (:chapterIndex is null or chapterIndex = :chapterIndex)
        order by updatedAt desc
        limit :limit
        """
    )
    suspend fun queryArtifacts(
        bookUrl: String?,
        taskType: String?,
        chapterIndex: Int?,
        limit: Int
    ): List<AiArtifact>

    @Query(
        """
        select * from ai_artifacts
        where bookUrl = :bookUrl
          and taskType = :taskType
          and chapterIndex = :chapterIndex
          and contentHash = :contentHash
          and status = ${AiArtifact.STATUS_SUCCESS}
        order by updatedAt desc
        limit :limit
        """
    )
    suspend fun queryArtifactsByContentHash(
        bookUrl: String,
        taskType: String,
        chapterIndex: Int,
        contentHash: String,
        limit: Int
    ): List<AiArtifact>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(artifact: AiArtifact)

    @Query("delete from ai_artifacts where bookUrl = :bookUrl and taskType = :taskType")
    suspend fun deleteBookArtifacts(bookUrl: String, taskType: String)
}
