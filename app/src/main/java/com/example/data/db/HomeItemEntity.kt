package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

object HomeItemType {
    const val APP = "APP"
    const val WIDGET = "WIDGET"
    const val FOLDER = "FOLDER"
}

data class FolderAppRef(
    val packageName: String,
    val activityName: String,
    val userSerialNumber: Long = 0L,
    val label: String = ""
) {
    val componentKey: String
        get() = "$packageName/$activityName#$userSerialNumber"
}

object FolderChildrenCodec {
    fun decode(json: String): List<FolderAppRef> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pkg = obj.optString("p", "")
                    val act = obj.optString("a", "")
                    if (pkg.isNotBlank() && act.isNotBlank()) {
                        add(
                            FolderAppRef(
                                packageName = pkg,
                                activityName = act,
                                userSerialNumber = obj.optLong("u", 0L),
                                label = obj.optString("l", "")
                            )
                        )
                    }
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun encode(items: List<FolderAppRef>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("p", item.packageName)
                    put("a", item.activityName)
                    put("u", item.userSerialNumber)
                    put("l", item.label)
                }
            )
        }
        return arr.toString()
    }
}

@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemType: String,
    val page: Int,
    val col: Int,
    val row: Int,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val isDock: Boolean = false,
    val dockIndex: Int = -1,
    val packageName: String = "",
    val activityName: String = "",
    val userSerialNumber: Long = 0L,
    val label: String = "",
    val appWidgetId: Int = -1,
    val widgetProviderPackage: String = "",
    val widgetProviderClass: String = "",
    val folderChildrenJson: String = ""
)
