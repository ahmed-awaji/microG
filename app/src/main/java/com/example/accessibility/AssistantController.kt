package com.example.accessibility

import com.example.model.AssistantRuntimeState
import com.example.model.SetupMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object AssistantController {
    private val _state = MutableStateFlow(AssistantRuntimeState())
    val state: StateFlow<AssistantRuntimeState> = _state.asStateFlow()

    var onStartRequested: ((SetupMethod) -> Unit)? = null
    var onStopRequested: (() -> Unit)? = null

    fun setServiceConnected(connected: Boolean) {
        _state.update { current ->
            current.copy(
                isServiceEnabled = connected,
                isRunning = if (!connected) false else current.isRunning
            )
        }
    }

    fun selectMethod(method: SetupMethod) {
        _state.update { it.copy(selectedMethod = method) }
    }

    fun requestStart(method: SetupMethod) {
        _state.update {
            it.copy(
                isRunning = true,
                selectedMethod = method,
                progressStep = 1,
                totalSteps = 5,
                currentStepTitleAr = "جاري فحص التطبيقات والصلاحيات...",
                currentStepTitleEn = "Inspecting apps and permissions...",
                logs = listOf("Started setup assistant (${method.name})")
            )
        }
        onStartRequested?.invoke(method)
    }

    fun requestStop(reasonAr: String = "تم إيقاف المساعد", reasonEn: String = "Assistant stopped") {
        _state.update {
            it.copy(
                isRunning = false,
                currentStepTitleAr = reasonAr,
                currentStepTitleEn = reasonEn
            )
        }
        onStopRequested?.invoke()
    }

    fun updateProgress(
        step: Int,
        titleAr: String,
        titleEn: String,
        logEntry: String
    ) {
        _state.update { current ->
            current.copy(
                progressStep = step,
                currentStepTitleAr = titleAr,
                currentStepTitleEn = titleEn,
                logs = (current.logs + logEntry).takeLast(20)
            )
        }
    }
}
