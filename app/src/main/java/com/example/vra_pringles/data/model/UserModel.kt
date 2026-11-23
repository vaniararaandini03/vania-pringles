package com.example.vra_pringles.data.model

data class UserModel(
    val id: Long? = null,
    val nama: String,
    val email: String,
    val password: String,
    val role: String = "customer"
)