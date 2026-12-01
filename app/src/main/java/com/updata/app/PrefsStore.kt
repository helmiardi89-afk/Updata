package com.updata.app

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("updata", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun load(): MutableList<DataRow> {
        val json = prefs.getString("rows", null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<DataRow>>() {}.type
        return gson.fromJson(json, type) ?: mutableListOf()
    }

    fun save(rows: List<DataRow>) {
        prefs.edit().putString("rows", gson.toJson(rows)).apply()
    }
}
