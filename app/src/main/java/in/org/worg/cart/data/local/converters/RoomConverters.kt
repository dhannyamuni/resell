package `in`.org.worg.cart.data.local.converters

import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

/**
 * Room TypeConverters for lists and structured attributes.
 * Uses Moshi for JVM test compatibility and fast Android runtime execution.
 */
class RoomConverters {

    private val moshi: Moshi = Moshi.Builder().build()
    private val stringListType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stringListAdapter = moshi.adapter<List<String>>(stringListType)

    private val intListType = Types.newParameterizedType(List::class.java, java.lang.Integer::class.java)
    private val intListAdapter = moshi.adapter<List<Int>>(intListType)

    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        return stringListAdapter.toJson(value ?: emptyList())
    }

    @TypeConverter
    fun toStringList(value: String?): List<String> {
        if (value.isNullOrBlank() || value == "[]") return emptyList()
        return try {
            stringListAdapter.fromJson(value) ?: emptyList()
        } catch (e: Exception) {
            value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
    }

    @TypeConverter
    fun fromIntList(value: List<Int>?): String {
        return intListAdapter.toJson(value ?: emptyList())
    }

    @TypeConverter
    fun toIntList(value: String?): List<Int> {
        if (value.isNullOrBlank() || value == "[]") return emptyList()
        return try {
            intListAdapter.fromJson(value) ?: emptyList()
        } catch (e: Exception) {
            value.split(",").mapNotNull { it.trim().toIntOrNull() }
        }
    }
}
