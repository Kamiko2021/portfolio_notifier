package com.example.portfolio_notifier.model

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class Visitor(
    val id: String? = null,
    val count: Int? = null,
    val timestamp: String? = null
)
