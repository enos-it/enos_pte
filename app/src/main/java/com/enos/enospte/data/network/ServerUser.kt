package com.enos.enospte.data.network

data class ServerUser(
    val id: String?,
    val displayName: String?,
    val role: String?
)

data class LoginRequest(val id: String, val pin: String)
