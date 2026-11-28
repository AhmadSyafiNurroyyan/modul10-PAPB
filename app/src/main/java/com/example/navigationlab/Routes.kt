package com.example.navigationlab

object Routes {
    const val HOME = "home"
    const val PROFILE = "profile"
    const val FAVORITES = "favorites"
    const val DETAIL = "detail/{studentId}"

    const val LOCATION = "location"
    fun detail(studentId: Int?): String = "detail/${studentId ?: 0}"
}

