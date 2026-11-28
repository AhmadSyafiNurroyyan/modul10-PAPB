package com.example.navigationlab.data.repository

import com.example.navigationlab.data.local.FavoriteStudentDao
import com.example.navigationlab.data.local.toFavoriteEntity
import com.example.navigationlab.data.local.toStudent
import com.example.navigationlab.data.model.Student
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FavoriteRepository(
    private val dao: FavoriteStudentDao
) {
    fun observeIsFavorite(id: Int): Flow<Boolean> =
        dao.observeIsFavorite(id)

    fun observeFavorites(): Flow<List<Student>> =
        dao.observeFavorites().map { list -> list.map { it.toStudent() } }

    suspend fun add(student: Student) {
        dao.insert(student.toFavoriteEntity())
    }

    suspend fun remove(id: Int) {
        dao.deleteById(id)
    }
}
