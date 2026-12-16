package com.enos.enospte.data.repository

import com.enos.enospte.data.network.LoginRequest
import com.enos.enospte.data.network.ReadingApiService
import com.enos.enospte.data.network.ServerUser
import com.enos.enospte.domain.model.UserProfile
import com.enos.enospte.domain.model.UserRole

class AuthException(message: String) : Exception(message)

class AuthRepository(private val api: ReadingApiService) {
    suspend fun getUsers(): List<UserProfile> {
        val response = api.getUsers()
        if (!response.isSuccessful) {
            throw AuthException("Prenos uporabnikov ni uspel (HTTP ${response.code()}).")
        }
        val users = response.body() ?: throw AuthException("Strežnik ni vrnil seznama uporabnikov.")
        return users.map {
            it?.toProfile() ?: throw AuthException("Strežnik je vrnil neveljaven uporabniški profil.")
        }
    }

    suspend fun login(id: String, pin: String): UserProfile {
        val response = api.login(LoginRequest(id, pin))
        if (!response.isSuccessful) {
            if (response.code() == 401 || response.code() == 403) {
                throw AuthException("Prijava ni uspela. Preveri PIN ali se obrni na administratorja.")
            }
            throw AuthException("Prijava ni uspela (HTTP ${response.code()}).")
        }
        val profile = response.body()?.toProfile()
            ?: throw AuthException("Strežnik ni vrnil uporabniškega profila.")
        if (profile.id != id) {
            throw AuthException("Strežnik je vrnil napačen uporabniški profil.")
        }
        return profile
    }
}

private fun ServerUser.toProfile(): UserProfile {
    val userId = id?.takeIf { it.isNotBlank() }
    val name = displayName?.takeIf { it.isNotBlank() }
    val userRole = UserRole.entries.firstOrNull { it.name == role }
    if (userId == null || name == null || userRole == null) {
        throw AuthException("Strežnik je vrnil neveljaven uporabniški profil.")
    }
    return UserProfile(userId, name, userRole)
}
