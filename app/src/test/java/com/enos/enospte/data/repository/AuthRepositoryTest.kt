package com.enos.enospte.data.repository

import com.enos.enospte.data.network.LoginRequest
import com.enos.enospte.data.network.ReadingApiService
import com.enos.enospte.data.network.ServerUser
import com.enos.enospte.domain.model.UserRole
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import java.io.IOException
import java.lang.reflect.Proxy
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED
import kotlin.coroutines.resumeWithException

class AuthRepositoryTest {
    private fun api(handler: (String, Array<out Any?>) -> Any): ReadingApiService =
        Proxy.newProxyInstance(
            ReadingApiService::class.java.classLoader,
            arrayOf(ReadingApiService::class.java)
        ) { _, method, args -> handler(method.name, args ?: emptyArray()) } as ReadingApiService

    @Test
    fun endpointsAndLoginJsonMatchContract() {
        assertEquals("api/users", ReadingApiService::class.java.getDeclaredMethod(
            "getUsers", kotlin.coroutines.Continuation::class.java
        ).getAnnotation(GET::class.java)?.value)
        val login = ReadingApiService::class.java.declaredMethods.first { it.name == "login" }
        assertEquals("api/auth/login", login.getAnnotation(POST::class.java)?.value)
        assertEquals("""{"id":"JURE","pin":"0123"}""", Gson().toJson(LoginRequest("JURE", "0123")))
    }

    @Test
    fun returnsServerProfilesAndPostsPin() = runBlocking {
        val repo = AuthRepository(api { method, args ->
            when (method) {
                "getUsers" -> Response.success(listOf(ServerUser("JURE", "Jure", "USER")))
                "login" -> {
                    assertEquals(LoginRequest("JURE", "0123"), args[0])
                    Response.success(ServerUser("JURE", "Novo ime", "ADMIN"))
                }
                else -> error("Unexpected request")
            }
        })
        assertEquals("Jure", repo.getUsers().single().displayName)
        val profile = repo.login("JURE", "0123")
        assertEquals("Novo ime", profile.displayName)
        assertEquals(UserRole.ADMIN, profile.role)
    }

    @Test
    fun rejectsUnauthorizedAndInvalidResponses() {
        val unauthorized = AuthRepository(api { _, _ ->
            Response.error<ServerUser>(401, ResponseBody.create(null, "Unauthorized"))
        })
        assertThrows(AuthException::class.java) { runBlocking { unauthorized.login("JURE", "0000") } }

        listOf(
            ServerUser("JURE", "Jure", "UNKNOWN"),
            ServerUser("", "Jure", "USER"),
            ServerUser("OTHER", "Jure", "USER")
        ).forEach { user ->
            val repo = AuthRepository(api { _, _ -> Response.success(user) })
            assertThrows(AuthException::class.java) { runBlocking { repo.login("JURE", "0000") } }
        }

        val invalidList = AuthRepository(api { _, _ -> Response.success(listOf<ServerUser?>(null)) })
        assertThrows(AuthException::class.java) { runBlocking { invalidList.getUsers() } }
        val failedList = AuthRepository(api { _, _ ->
            Response.error<List<ServerUser?>>(500, ResponseBody.create(null, "error"))
        })
        val error = assertThrows(AuthException::class.java) { runBlocking { failedList.getUsers() } }
        assertTrue(error.message.orEmpty().contains("500"))
    }

    @Test
    fun propagatesNetworkFailures() {
        val repo = AuthRepository(api { _, args ->
            @Suppress("UNCHECKED_CAST")
            (args.last() as Continuation<Any?>).resumeWithException(IOException("offline"))
            COROUTINE_SUSPENDED
        })
        assertThrows(IOException::class.java) { runBlocking { repo.getUsers() } }
        assertThrows(IOException::class.java) { runBlocking { repo.login("JURE", "1234") } }
    }
}
