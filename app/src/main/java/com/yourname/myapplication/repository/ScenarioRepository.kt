package com.yourname.myapplication.repository

import android.content.Context
import com.yourname.myapplication.model.Scenario
import kotlinx.serialization.json.Json
import java.io.IOException

class ScenarioRepository(private val context: Context) {
    private val json = Json { 
        ignoreUnknownKeys = true 
        coerceInputValues = true
    }

    fun loadScenarios(): List<Scenario> {
        return try {
            val jsonString = context.assets.open("scenarios.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<Scenario>>(jsonString)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun getScenarioById(id: String): Scenario? {
        return loadScenarios().find { it.id == id }
    }
}
