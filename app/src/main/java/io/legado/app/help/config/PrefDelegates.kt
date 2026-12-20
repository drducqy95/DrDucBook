package io.legado.app.help.config

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import io.legado.app.data.repository.dataStore
import io.legado.app.help.config.DsSync
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.getPrefFloat
import io.legado.app.utils.getPrefInt
import io.legado.app.utils.getPrefLong
import io.legado.app.utils.getPrefString
import io.legado.app.utils.putPrefBoolean
import io.legado.app.utils.putPrefFloat
import io.legado.app.utils.putPrefInt
import io.legado.app.utils.putPrefLong
import io.legado.app.utils.putPrefString
import io.legado.app.utils.putPrefStringSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import splitties.init.appCtx
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

interface PrefDelegate<T> : ReadWriteProperty<Any?, T> {
    val state: State<T>
    fun dispose()
}

class PrefStateDelegate<T>(private val delegate: PrefDelegate<T>) : ReadWriteProperty<Any?, T> by delegate {
    val state: State<T> get() = delegate.state
}

/**
 * Process-wide single SupervisorJob scope + single DataStore collector demultiplexing updates
 * to only the listeners whose key actually changed (replaces 459 per-property scopes/collectors).
 */
internal object SharedPrefDataStoreHub {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _latestPrefs = MutableStateFlow<Preferences?>(null)
    val latestPrefs: StateFlow<Preferences?> = _latestPrefs

    private val listeners = ConcurrentHashMap<String, CopyOnWriteArrayList<(Preferences) -> Unit>>()

    @Volatile
    private var collectorStarted = false

    fun ensureStarted() {
        if (collectorStarted) return
        synchronized(this) {
            if (collectorStarted) return
            collectorStarted = true
            scope.launch {
                var previous: Map<Preferences.Key<*>, Any>? = null
                appCtx.dataStore.data
                    .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
                    .collect { prefs ->
                        _latestPrefs.value = prefs
                        val currentMap = prefs.asMap()
                        if (previous == null) {
                            listeners.values.forEach { list ->
                                list.forEach { cb -> cb(prefs) }
                            }
                        } else {
                            val changedKeys = HashSet<String>()
                            currentMap.forEach { (k, v) ->
                                if (previous!![k] != v) changedKeys.add(k.name)
                            }
                            previous!!.forEach { (k, _) ->
                                if (!currentMap.containsKey(k)) changedKeys.add(k.name)
                            }
                            changedKeys.forEach { keyName ->
                                listeners[keyName]?.forEach { cb -> cb(prefs) }
                            }
                        }
                        previous = currentMap
                    }
            }
        }
    }

    fun register(key: String, listener: (Preferences) -> Unit): () -> Unit {
        ensureStarted()
        val bucket = listeners.computeIfAbsent(key) { CopyOnWriteArrayList() }
        bucket.add(listener)
        _latestPrefs.value?.let(listener)
        return {
            bucket.remove(listener)
            if (bucket.isEmpty()) listeners.remove(key, bucket)
        }
    }

    fun activeListenerCount(): Int = listeners.values.sumOf { it.size }
}

fun <T> prefDelegate(
    key: String,
    defaultValue: T,
    lifecycleOwner: LifecycleOwner? = null,
    sync: Boolean = false,
    onValueChange: ((T) -> Unit)? = null
): PrefDelegate<T> {
    return object : PrefDelegate<T>, DefaultLifecycleObserver {
        private val _value: MutableState<T>
        override val state: State<T> get() = _value

        @Volatile
        private var currentValue: T = defaultValue
        private var unregister: (() -> Unit)? = null

        init {
            // SharedPreferences is the synchronous compatibility store. DataStore syncs off-main via 1 hub.
            val initialValue = readFromSp() ?: defaultValue
            _value = mutableStateOf(initialValue)
            currentValue = initialValue

            var seededFromSp = false
            unregister = SharedPrefDataStoreHub.register(key) { prefs ->
                val dsValue = extractTypedValue(prefs, key, defaultValue)
                if (dsValue != null) {
                    if (currentValue != dsValue) {
                        updateValue(dsValue)
                        onValueChange?.invoke(dsValue)
                    }
                } else if (!seededFromSp) {
                    seededFromSp = true
                    val spValue = readFromSp()
                    if (spValue != null) {
                        SharedPrefDataStoreHub.scope.launch {
                            runCatching { persistToDs(key, spValue) }
                        }
                    }
                }
            }
            if (lifecycleOwner != null) {
                lifecycleOwner.lifecycle.addObserver(this)
            }
        }

        override fun onDestroy(owner: LifecycleOwner) {
            dispose()
        }

        override fun dispose() {
            unregister?.invoke()
            unregister = null
        }

        override fun getValue(thisRef: Any?, property: KProperty<*>): T = _value.value

        override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
            if (currentValue != value) {
                updateValue(value)
                when (value) {
                    is String? -> if (sync) appCtx.putPrefStringSync(key, value) else appCtx.putPrefString(key, value)
                    is Int -> appCtx.putPrefInt(key, value)
                    is Boolean -> appCtx.putPrefBoolean(key, value)
                    is Long -> appCtx.putPrefLong(key, value)
                    is Float -> appCtx.putPrefFloat(key, value)
                }
                SharedPrefDataStoreHub.scope.launch {
                    runCatching { persistToDs(key, value) }
                }
                onValueChange?.invoke(value)
            }
        }

        @Suppress("UNCHECKED_CAST")
        private fun readFromSp(): T? = when {
            defaultValue is String || defaultValue == null ->
                appCtx.getPrefString(key, defaultValue as String?) as T?
            defaultValue is Int -> appCtx.getPrefInt(key, defaultValue) as T
            defaultValue is Boolean -> appCtx.getPrefBoolean(key, defaultValue) as T
            defaultValue is Long -> appCtx.getPrefLong(key, defaultValue) as T
            defaultValue is Float -> appCtx.getPrefFloat(key, defaultValue) as T
            else -> null
        }

        private fun updateValue(value: T) {
            currentValue = value
            Snapshot.withMutableSnapshot {
                _value.value = value
            }
        }
    }
}

@Suppress("UNCHECKED_CAST")
private fun <T> extractTypedValue(prefs: Preferences, key: String, defaultValue: T): T? {
    val strVal = runCatching { prefs[stringPreferencesKey(key)] }.getOrNull()
    return when {
        defaultValue is String || defaultValue == null -> strVal as T?
        defaultValue is Int -> (runCatching { prefs[intPreferencesKey(key)] }.getOrNull() ?: strVal?.toIntOrNull()) as T?
        defaultValue is Boolean -> (runCatching { prefs[booleanPreferencesKey(key)] }.getOrNull() ?: strVal?.toBooleanStrictOrNull()) as T?
        defaultValue is Long -> (runCatching { prefs[longPreferencesKey(key)] }.getOrNull() ?: strVal?.toLongOrNull()) as T?
        defaultValue is Float -> (runCatching { prefs[floatPreferencesKey(key)] }.getOrNull() ?: strVal?.toFloatOrNull()) as T?
        else -> null
    }
}

private suspend fun persistToDs(key: String, value: Any?) {
    when (value) {
        is String? -> DsSync.putString(key, value)
        is Int -> DsSync.putInt(key, value)
        is Boolean -> DsSync.putBoolean(key, value)
        is Long -> DsSync.putLong(key, value)
        is Float -> DsSync.putFloat(key, value)
    }
}

fun <T> prefStateDelegate(
    key: String,
    defaultValue: T,
    lifecycleOwner: LifecycleOwner? = null,
    sync: Boolean = false,
    onValueChange: ((T) -> Unit)? = null
): PrefStateDelegate<T> {
    val delegate = prefDelegate(key, defaultValue, lifecycleOwner, sync, onValueChange)
    return PrefStateDelegate(delegate)
}
