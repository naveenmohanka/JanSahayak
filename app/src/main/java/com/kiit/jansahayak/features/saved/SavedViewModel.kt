package com.kiit.jansahayak.features.saved

import androidx.lifecycle.ViewModel
import com.kiit.jansahayak.data.model.Scheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SavedViewModel : ViewModel() {
    private val _savedSchemes = MutableStateFlow<List<Scheme>>(emptyList())
    val savedSchemes = _savedSchemes.asStateFlow()
}
