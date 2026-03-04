package com.yourname.myapplication.model

import kotlinx.serialization.Serializable

@Serializable
data class Scenario(
    val id: String,
    val title: String,
    val description: String,
    val type: String = "generic",
    val initialStepId: String,
    val steps: Map<String, Step>
)

@Serializable
data class Step(
    val id: String,
    val text: String,
    val choices: List<Choice>? = null,
    val isTerminal: Boolean = false,
    val feedback: String? = null,
    val finalScoreImpact: Int = 0
)

@Serializable
data class Choice(
    val text: String,
    val nextStepId: String,
    val scoreImpact: Int
)
