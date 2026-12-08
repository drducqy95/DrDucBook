package io.legado.app.data.repository

import io.legado.app.data.dao.TtsWordReplaceDao
import io.legado.app.data.entities.TtsWordReplace
import io.legado.app.help.coroutine.Coroutine
import io.legado.app.help.text.TtsWordProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TtsWordReplaceRepository(
    private val dao: TtsWordReplaceDao,
) {

    init {
        Coroutine.async {
            initDefaultRulesIfEmpty()
            syncProcessor()
        }
    }

    fun flowAll(): Flow<List<TtsWordReplace>> {
        return dao.flowAll().flowOn(Dispatchers.IO)
    }

    fun flowEnabled(): Flow<List<TtsWordReplace>> {
        return dao.flowEnabled().flowOn(Dispatchers.IO)
    }

    suspend fun getAll(): List<TtsWordReplace> = withContext(Dispatchers.IO) {
        dao.getAll()
    }

    suspend fun getAllEnabled(): List<TtsWordReplace> = withContext(Dispatchers.IO) {
        dao.getAllEnabled()
    }

    suspend fun findById(id: Long): TtsWordReplace? = withContext(Dispatchers.IO) {
        dao.findById(id)
    }

    suspend fun insert(vararg rules: TtsWordReplace) = withContext(Dispatchers.IO) {
        dao.insert(*rules)
        syncProcessor()
    }

    suspend fun update(vararg rules: TtsWordReplace) = withContext(Dispatchers.IO) {
        dao.update(*rules)
        syncProcessor()
    }

    suspend fun setEnabled(id: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        dao.updateEnabled(id, enabled)
        syncProcessor()
    }

    suspend fun delete(vararg rules: TtsWordReplace) = withContext(Dispatchers.IO) {
        dao.delete(*rules)
        syncProcessor()
    }

    suspend fun deleteByIds(ids: List<Long>) = withContext(Dispatchers.IO) {
        dao.deleteByIds(ids)
        syncProcessor()
    }

    suspend fun resetToDefault() = withContext(Dispatchers.IO) {
        val existing = dao.getAll()
        if (existing.isNotEmpty()) {
            dao.delete(*existing.toTypedArray())
        }
        val defaults = TtsWordProcessor.defaultVietnameseRules()
        dao.insert(*defaults.toTypedArray())
        syncProcessor()
    }

    suspend fun initDefaultRulesIfEmpty() = withContext(Dispatchers.IO) {
        val defaults = TtsWordProcessor.defaultVietnameseRules()
        if (dao.getCount() == 0) {
            dao.insert(*defaults.toTypedArray())
        } else {
            val existingPatterns = dao.getAll().map { it.pattern }.toSet()
            val missing = defaults.filter { it.pattern !in existingPatterns }
            if (missing.isNotEmpty()) {
                dao.insert(*missing.toTypedArray())
            }
        }
        syncProcessor()
    }

    suspend fun syncProcessor() = withContext(Dispatchers.IO) {
        val enabledRules = dao.getAllEnabled()
        TtsWordProcessor.setRules(enabledRules)
        runCatching { io.legado.app.utils.TTSCacheUtils.clearTtsCache() }
        broadcastRulesUpdated()
    }

    private fun broadcastRulesUpdated() {
        runCatching {
            val intent = android.content.Intent(io.legado.app.constant.IntentAction.localTtsReloadRules).apply {
                setPackage(splitties.init.appCtx.packageName)
            }
            splitties.init.appCtx.sendBroadcast(intent)
        }
    }
}
