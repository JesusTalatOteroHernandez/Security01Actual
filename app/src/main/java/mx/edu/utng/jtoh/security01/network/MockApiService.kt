package mx.edu.utng.jtoh.security01.network

import kotlinx.coroutines.delay
import mx.edu.utng.jtoh.security01.models.LoginRequest
import mx.edu.utng.jtoh.security01.models.LoginResponse
import mx.edu.utng.jtoh.security01.models.User
import retrofit2.Response
import java.util.UUID

object MockApiService {

    private val mockUsers = listOf(
        User(
            id = "1",
            email = "alumno@utng.edu.mx",
            name = "Estudiante Demo",
            token = generateToken()
        ),
        User(
            id = "2",
            email = "profesor@utng.edu.mx",
            name = "Profesor Demo",
            token = generateToken()
        ),
        User(
            id = "3",
            email = "admin@utng.edu.mx",
            name = "Administrador Demo",
            token = generateToken()
        )
    )

    suspend fun login(loginRequest: LoginRequest): Response<LoginResponse> {
        delay((1000..2000).random().toLong())

        if (loginRequest.email.isBlank() || loginRequest.password.isBlank()) {
            return Response.success(
                LoginResponse(
                    success = false,
                    message = "Email y contraseña son obligatorios",
                    user = null
                )
            )
        }

        val user = mockUsers.find { it.email == loginRequest.email }

        return if (user != null && loginRequest.password == "123456") {
            val userWithNewToken = user.copy(token = generateToken())
            Response.success(
                LoginResponse(
                    success = true,
                    message = "Login exitoso",
                    user = userWithNewToken
                )
            )
        } else {
            Response.success(
                LoginResponse(
                    success = false,
                    message = "Credenciales incorrectas",
                    user = null
                )
            )
        }
    }

    suspend fun validateToken(token: String): Response<LoginResponse> {
        delay(500)

        // Simulamos que todos los tokens son válidos
        // En producción, el servidor verificaría la firma JWT
        return Response.success(
            LoginResponse(
                success = true,
                message = "Token válido",
                user = null
            )
        )
    }

    suspend fun logout(token: String): Response<Unit> {
        delay(300)
        return Response.success(Unit)
    }

    private fun generateToken(): String {
        val randomPart = UUID.randomUUID().toString().replace("-", "")
        return "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.$randomPart.mock_signature"
    }
}