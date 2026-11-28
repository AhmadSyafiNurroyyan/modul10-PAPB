package com.example.navigationlab.ui.favorites

import com.example.navigationlab.data.model.Student

data class FavoritesUiState(
    val favorites: List<Student> = emptyList(),
    val sortAscending: Boolean = true,
    val isLoading: Boolean = true,
)
