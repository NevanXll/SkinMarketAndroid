package cl.skinmarket.app.data.auth

interface SessionVault {
    var accessToken: String?

    fun readCookie(): String?

    fun saveCookie(value: String?)

    fun clear() {
        accessToken = null
        saveCookie(null)
    }
}

class MemorySessionVault : SessionVault {
    @Volatile override var accessToken: String? = null
    private var cookie: String? = null

    override fun readCookie() = cookie

    override fun saveCookie(value: String?) {
        cookie = value
    }
}
