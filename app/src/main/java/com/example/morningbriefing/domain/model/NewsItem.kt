package com.example.morningbriefing.domain.model

data class NewsItem(
    val title: String,
    val source: String,
    val summary: String? = null,
    val link: String? = null
)
