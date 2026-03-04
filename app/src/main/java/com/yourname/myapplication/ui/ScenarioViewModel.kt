package com.yourname.myapplication.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourname.myapplication.db.UserResultDao
import com.yourname.myapplication.model.Scenario
import com.yourname.myapplication.model.Step
import com.yourname.myapplication.model.UserResult
import com.yourname.myapplication.repository.ScenarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.max

class ScenarioViewModel(
    private val repository: ScenarioRepository,
    private val resultDao: UserResultDao
) : ViewModel() {
    private val _currentScenario = MutableStateFlow<Scenario?>(null)
    val currentScenario: StateFlow<Scenario?> = _currentScenario.asStateFlow()

    private val _currentStep = MutableStateFlow<Step?>(null)
    val currentStep: StateFlow<Step?> = _currentStep.asStateFlow()

    private val _score = MutableStateFlow(0)
    val score: StateFlow<Int> = _score.asStateFlow()

    private val _scenarios = MutableStateFlow<List<Scenario>>(emptyList())
    val scenarios: StateFlow<List<Scenario>> = _scenarios.asStateFlow()

    val allResults = resultDao.getAllResults()

    init {
        _scenarios.value = repository.loadScenarios()
    }

    fun startScenario(scenarioId: String) {
        val scenario = repository.getScenarioById(scenarioId)
        _currentScenario.value = scenario
        _currentStep.value = scenario?.steps?.get(scenario.initialStepId)
        _score.value = 0
    }

    fun makeChoice(choiceText: String) {
        val scenario = _currentScenario.value ?: return
        val step = _currentStep.value ?: return
        val choice = step.choices?.find { it.text == choiceText } ?: return

        // Remove negative marking: only add positive impacts
        _score.value += max(0, choice.scoreImpact)
        
        val nextStepId = choice.nextStepId
        val nextStep = scenario.steps[nextStepId]
        _currentStep.value = nextStep

        if (nextStep?.isTerminal == true) {
            // Also ensure terminal impact is not negative
            val finalScore = _score.value + max(0, nextStep.finalScoreImpact)
            _score.value = finalScore
            saveResult(scenario, finalScore)
        }
    }

    private fun saveResult(scenario: Scenario, finalScore: Int) {
        viewModelScope.launch {
            resultDao.insertResult(
                UserResult(
                    scenarioId = scenario.id,
                    scenarioTitle = scenario.title,
                    score = finalScore
                )
            )
        }
    }

    fun deleteResult(result: UserResult) {
        viewModelScope.launch {
            resultDao.deleteResult(result)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            resultDao.deleteAllResults()
        }
    }

    fun reset() {
        _currentScenario.value = null
        _currentStep.value = null
        _score.value = 0
    }
}
