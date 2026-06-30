package com.example.portfolio_notifier.model

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class ContactMessage(
    val id: String? = null,
    val name: String? = null,
    val email: String? = null,
    val subject: String? = null,
    val message: String? = null,
    val timestamp: String? = null
)
