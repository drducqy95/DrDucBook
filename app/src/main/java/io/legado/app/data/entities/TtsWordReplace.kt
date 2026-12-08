package io.legado.app.data.entities

import android.os.Parcelable
import androidx.compose.runtime.Stable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
@Stable
@Entity(
    tableName = "tts_word_replaces",
    indices = [
        Index(value = ["order"]),
        Index(value = ["isEnabled"])
    ]
)
data class TtsWordReplace(
    @PrimaryKey(autoGenerate = true)
    var id: Long = 0,
    @ColumnInfo(defaultValue = "")
    var ruleName: String = "",
    var group: String? = null,
    @ColumnInfo(defaultValue = "")
    var pattern: String = "",
    @ColumnInfo(defaultValue = "")
    var replacement: String = "",
    var scope: String? = null,
    @ColumnInfo(defaultValue = "1")
    var isEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    var isRegex: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    var order: Int = 0,
) : Parcelable
