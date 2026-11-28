package com.example.navigationlab.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.navigationlab.data.model.Student

@Entity(tableName = "favorite_students")
data class FavoriteStudentEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val email: String,
    val university: String,
)

fun Student.toFavoriteEntity() = FavoriteStudentEntity(
    id = id,
    name = name,
    email = email,
    university = university,
)

fun FavoriteStudentEntity.toStudent() = Student(
    id = id,
    name = name,
    email = email,
    university = university,
)
