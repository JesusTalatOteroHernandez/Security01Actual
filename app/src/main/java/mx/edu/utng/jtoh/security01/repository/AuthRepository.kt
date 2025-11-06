package mx.edu.utng.jtoh.security01.repository

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mx.edu.utng.jtoh.security01.models.LoginRequest
import mx.edu.utng.jtoh.security01.models.User
import mx.edu.utng.jtoh.security01.network.MockApiService
import mx.edu.utng.jtoh.security01.network.RetrofitClient
import mx.edu.utng.jtoh.security01.secuirity.SecureStorage

class AuthRepository(context: Context) {

    private val secureStorage = SecureStorage(context)

    companion object {
        private const val TAG = "AuthRepository"
        private const val USE_MOCK_API = true
    }

    suspend fun login(email: String, password: String): Result<User> {
        return withContext(Dispatchers.IO) {
            try {
                if (email.isBlank() || password.isBlank()) {
                    return@withContext Result.failure(
                        Exception("El email y la contraseña son obligatorios")
                    )
                }

                if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    return@withContext Result.failure(
                        Exception("El formato del email no es válido")
                    )
                }

                Log.d(TAG, "Intentando login para usuario: $email")

                val loginRequest = LoginRequest(email, password)

                val response = if (USE_MOCK_API) {
                    MockApiService.login(loginRequest)
                } else {
                    RetrofitClient.apiService.login(loginRequest)
                }

                if (response.isSuccessful) {
                    val loginResponse = response.body()

                    if (loginResponse?.success == true && loginResponse.user != null) {
                        val user = loginResponse.user
                        secureStorage.saveUserSession(user)

                        Log.d(TAG, "Login exitoso para: $email")
                        Result.success(user)
                    } else {
                        Log.w(TAG, "Login fallido: ${loginResponse?.message}")
                        Result.failure(
                            Exception(loginResponse?.message ?: "Error en el login")
                        )
                    }
                } else {
                    val errorMessage = when (response.code()) {
                        401 -> "Credenciales incorrectas"
                        404 -> "Servicio no disponible"
                        500 -> "Error en el servidor"
                        else -> "Error de conexión: ${response.code()}"
                    }
                    Log.e(TAG, "Error HTTP: ${response.code()}")
                    Result.failure(Exception(errorMessage))
                }

            } catch (e: Exception) {
                Log.e(TAG, "Excepción en login", e)
                Result.failure(
                    Exception("Error de conexión: ${e.localizedMessage}")
                )
            }
        }
    }

    fun isLoggedIn(): Boolean {
        return secureStorage.isLoggedIn()
    }

    fun getCurrentUser(): User? {
        return secureStorage.getUserData()
    }

    suspend fun validateToken(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                val token = secureStorage.getToken()

                if (token == null) {
                    return@withContext Result.success(false)
                }

                val response = MockApiService.validateToken("Bearer $token")

                if (response.isSuccessful && response.body()?.success == true) {
                    secureStorage.updateSessionTimestamp()
                    Result.success(true)
                } else {
                    logout()
                    Result.success(false)
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error validando token", e)
                Result.failure(e)
            }
        }
    }

    suspend fun logout(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                val token = secureStorage.getToken()

                if (token != null) {
                    try {
                        MockApiService.logout("Bearer $token")
                        Log.d(TAG, "Sesión cerrada en el servidor")
                    } catch (e: Exception) {
                        Log.w(TAG, "No se pudo cerrar sesión en servidor", e)
                    }
                }

                secureStorage.clearSession()
                Log.d(TAG, "Sesión local limpiada")

                Result.success(true)

            } catch (e: Exception) {
                Log.e(TAG, "Error en logout", e)
                secureStorage.clearSession()
                Result.failure(e)
            }
        }
    }

    fun updateActivity() {
        secureStorage.updateSessionTimestamp()
    }
}