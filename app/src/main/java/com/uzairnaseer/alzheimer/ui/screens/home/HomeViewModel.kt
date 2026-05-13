package com.uzairnaseer.alzheimer.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val predictionDao: com.uzairnaseer.alzheimer.data.local.PredictionDao
) : ViewModel() {

    private val _history = MutableStateFlow<List<com.uzairnaseer.alzheimer.data.local.PredictionEntity>>(emptyList())
    val history: StateFlow<List<com.uzairnaseer.alzheimer.data.local.PredictionEntity>> = _history

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    init {
        loadHistory()
    }

    private fun loadHistory() {
        viewModelScope.launch {
            predictionDao.getAllPredictions().collect {
                _history.value = it
            }
        }
    }
}
