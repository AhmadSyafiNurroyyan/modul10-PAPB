package com.example.navigationlab.data.remote.datasource

import com.example.navigationlab.data.remote.api.StudentApiService
import com.example.navigationlab.data.remote.dto.UserDto

class StudentRemoteDataSource(private val api: StudentApiService) {
    suspend fun getStudents(): List<UserDto> =
        api.getUsers(limit = 30).users

    suspend fun getStudent(id: Int): UserDto =
        api.getUser(
            id = id
        )

    suspend fun searchStudents(query: String): List<UserDto> =
        api.searchUser(query).users
}
