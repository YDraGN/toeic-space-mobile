package com.toeicspace.android.feature.practice.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.dictation.domain.DictationContinue
import com.toeicspace.android.feature.dictation.domain.DictationRepository
import com.toeicspace.android.feature.dictation.domain.toContinue
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The stage in progress on the "Luyện tập" tab; null leaves the section out. */
@HiltViewModel
class PracticeViewModel
    @Inject
    constructor(
        private val dictationRepository: DictationRepository,
    ) : ViewModel() {
        private val _dictation = MutableStateFlow<DictationContinue?>(null)
        val dictation: StateFlow<DictationContinue?> = _dictation.asStateFlow()

        init {
            viewModelScope.launch {
                dictationRepository.learnerStateSaved.collect { onResume() }
            }
        }

        /** Back from a stage, the progress has moved on. A failed reload keeps the last one. */
        fun onResume() {
            viewModelScope.launch {
                val result = dictationRepository.getRoadmap()
                if (result is AppResult.Success) _dictation.value = result.data.toContinue()
            }
        }
    }
