package cl.skinmarket.app.data.remote

import cl.skinmarket.app.data.model.*
import java.math.BigDecimal
import retrofit2.http.*

data class LoginRequest(val email: String, val password: String)

data class RegisterRequest(val name: String, val email: String, val password: String)

data class QuantityRequest(val quantity: Int)

data class AmountRequest(val amount: BigDecimal)

data class CheckoutRequest(val requestKey: String)

data class ProductRequest(
    val name: String,
    val category: String,
    val rarity: String,
    val price: BigDecimal,
    val stock: Int,
    val collection: String,
    val wear: String,
    val image: String,
    val color: String = "#9D6CFF",
    val featured: Boolean = false,
)

data class UserRequest(
    val name: String,
    val email: String,
    val role: String,
    val blocked: Boolean,
    val password: String? = null,
)

interface MarketApi {
    @POST("auth/login") suspend fun login(@Body input: LoginRequest): Session

    @POST("auth/register") suspend fun register(@Body input: RegisterRequest): Session

    @POST("auth/refresh") suspend fun refresh(): Session

    @POST("auth/logout") suspend fun logout(): retrofit2.Response<Unit>

    @GET("me") suspend fun me(): User

    @GET("products") suspend fun products(): List<Product>

    @GET("products/{id}") suspend fun product(@Path("id") id: String): Product

    @POST("products") suspend fun createProduct(@Body input: ProductRequest): Product

    @PUT("products/{id}")
    suspend fun updateProduct(@Path("id") id: String, @Body input: ProductRequest): Product

    @DELETE("products/{id}")
    suspend fun deleteProduct(@Path("id") id: String): retrofit2.Response<Unit>

    @GET("cart") suspend fun cart(): List<CartLine>

    @PUT("cart/{id}")
    suspend fun quantity(@Path("id") id: String, @Body input: QuantityRequest): List<CartLine>

    @POST("wallet/top-up") suspend fun topUp(@Body input: AmountRequest): User

    @POST("orders") suspend fun buy(@Body input: CheckoutRequest): Order

    @GET("orders") suspend fun orders(): List<Order>

    @GET("inventory") suspend fun inventory(): List<Product>

    @GET("admin/users") suspend fun users(): List<User>

    @POST("admin/users") suspend fun createUser(@Body input: UserRequest): User

    @PUT("admin/users/{id}")
    suspend fun updateUser(@Path("id") id: String, @Body input: UserRequest): User

    @DELETE("admin/users/{id}")
    suspend fun deleteUser(@Path("id") id: String): retrofit2.Response<Unit>

    @GET("admin/orders") suspend fun allOrders(): List<Order>
}
