package com.example.navigationlab.ui.home

import com.example.navigationlab.data.model.Student

data class HomeUiState(
    val students: List<Student> = emptyList(),
    val isLoading: Boolean = false,
    val errorMsg: String? = null,
    val isEmpty: Boolean = false,
)
