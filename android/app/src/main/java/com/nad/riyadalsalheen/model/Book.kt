package com.nad.riyadalsalheen.model

data class Book(
    val id: Int,
    val title: String
)

data class Chapter(
    val id: Int,
    val bookId: Int,
    val title: String
)
