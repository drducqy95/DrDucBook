package io.legado.app.domain.game.save

import androidx.annotation.Keep
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.TypeAdapter
import com.google.gson.TypeAdapterFactory
import com.google.gson.reflect.TypeToken
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonWriter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type

/**
 * Persisted snapshot of an active Cultivation Game run inside `game_save_slots.payloadJson`.
 * Nested complex structures are serialized as self-contained JSON strings via [gameSaveGson]
 * so `ImmutableList` fields and future field additions remain forward-compatible.
 */
@Keep
data class GameWorldSaveSnapshot(
    val schemaVersion: Int = 1,
    val savedAt: Long = System.currentTimeMillis(),
    val currentSeed: Long,
    val selectedUniverseName: String,
    val screenModeName: String,
    val currentNodeId: String,
    val selectedNodeId: String? = null,
    val gameYear: Int = 1,
    val gameMonth: Int = 1,
    val epochName: String = "NORMAL_BALANCE",
    val epochTitle: String = "",
    val epochDescription: String = "",
    val isFirstReincarnation: Boolean = true,
    val samsaraKarmaPoints: Int = 0,
    val baseInventoryCapacity: Int = 5,
    val nodesExploredCount: Int = 1,
    val battlesWonCount: Int = 0,
    val breakthroughsAchievedCount: Int = 0,
    val accumulatedSpiritStones: Long = 150L,
    val visitedNodeIds: List<String> = emptyList(),
    val revealedNodeIds: List<String> = emptyList(),
    val selectedDaoFruitIds: List<String> = emptyList(),
    val journeyLogs: List<String> = emptyList(),
    val playerProfileJson: String? = null,
    val worldNpcEntitiesJson: String = "[]",
    val characterUiJson: String = "{}",
    val inventoryItemsJson: String = "[]",
    val equippedStorageArtifactJson: String? = null,
)

object GameSaveSnapshotCodec {

    private object ImmutableListTypeAdapterFactory : TypeAdapterFactory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : Any?> create(gson: Gson, type: TypeToken<T>): TypeAdapter<T>? {
            val rawType = type.rawType
            if (!ImmutableList::class.java.isAssignableFrom(rawType)) {
                return null
            }
            val elementType: Type = (type.type as? ParameterizedType)
                ?.actualTypeArguments
                ?.firstOrNull()
                ?: Any::class.java
            val listType = TypeToken.getParameterized(List::class.java, elementType)
            val delegate = gson.getDelegateAdapter(this, listType) as TypeAdapter<List<Any?>>
            return object : TypeAdapter<ImmutableList<Any?>>() {
                override fun write(out: JsonWriter, value: ImmutableList<Any?>?) {
                    delegate.write(out, value)
                }

                override fun read(reader: JsonReader): ImmutableList<Any?>? {
                    return delegate.read(reader)?.toImmutableList()
                }
            }.nullSafe() as TypeAdapter<T>
        }
    }

    val gson: Gson by lazy {
        GsonBuilder()
            .registerTypeAdapterFactory(ImmutableListTypeAdapterFactory)
            .create()
    }

    fun encode(snapshot: GameWorldSaveSnapshot): String = gson.toJson(snapshot)

    fun decode(json: String): GameWorldSaveSnapshot =
        gson.fromJson(json, GameWorldSaveSnapshot::class.java)
}
