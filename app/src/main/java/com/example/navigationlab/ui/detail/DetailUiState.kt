package com.example.navigationlab.ui.detail

import com.example.navigationlab.data.model.Student

data class DetailUiState(
    val student: Student? = null,
    val isLoading: Boolean = false,
    val errorMsg: String? = null,
    val isFavorite: Boolean = false,
)
