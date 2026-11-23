package cl.skinmarket.app.data.auth

import cl.skinmarket.app.data.model.User
import cl.skinmarket.app.data.remote.*
import cl.skinmarket.app.util.Validation

interface AuthRepository {
    suspend fun restore(): User?

    suspend fun login(email: String, password: String): User

    suspend fun register(name: String, email: String, password: String): User

    suspend fun logout()
}

class RemoteAuthRepository(private val api: MarketApi, private val vault: SessionVault) :
    AuthRepository {
    override suspend fun restore(): User? {
        if (vault.readCookie() == null) return null
        return try {
            api.refresh().also { vault.accessToken = it.accessToken }.user
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 401) {
                vault.clear()
                null
            } else throw e
        }
    }

    override suspend fun login(email: String, password: String): User {
        require(Validation.auth("", email, password, false).isEmpty()) {
            "Revisa el correo y la contraseña."
        }
        return api.login(LoginRequest(email.trim().lowercase(), password))
            .also { vault.accessToken = it.accessToken }
            .user
    }

    override suspend fun register(name: String, email: String, password: String): User {
        require(Validation.auth(name, email, password, true).isEmpty()) {
            "Revisa los campos del registro."
        }
        return api.register(RegisterRequest(name.trim(), email.trim().lowercase(), password))
            .also { vault.accessToken = it.accessToken }
            .user
    }

    override suspend fun logout() {
        try {
            api.logout()
        } finally {
            vault.clear()
        }
    }
}
