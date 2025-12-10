package com.example.maliciousurldetector.util

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object DetectionHistory {

    private const val PREF_NAME = "detection_history"
    private const val KEY_LIST = "history_list"

    data class Item(
        val url: String,
        val label: String,
        val time: Long
    )

    fun add(context: Context, item: Item) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString(KEY_LIST, "[]"))

        val obj = JSONObject().apply {
            put("url", item.url)
            put("label", item.label)
            put("time", item.time)
        }

        arr.put(obj)

        prefs.edit().putString(KEY_LIST, arr.toString()).apply()
    }

    fun getAll(context: Context): List<Item> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString(KEY_LIST, "[]"))
        val list = mutableListOf<Item>()

        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                Item(
                    url = obj.getString("url"),
                    label = obj.getString("label"),
                    time = obj.getLong("time")
                )
            )
        }
        return list.reversed() //최근 내역이 위로
    }
    fun clear(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        // 그냥 빈 배열로 초기화
        prefs.edit()
            .putString(KEY_LIST, "[]")
            .apply()
    }
}
