package com.example.appcimuc.repository

import com.example.appcimuc.BuildConfig
import com.example.appcimuc.model.CrearSolicitudDto
import com.example.appcimuc.model.SolicitudRespuestaDto
import com.example.appcimuc.model.EditarSolicitudDto
import com.example.appcimuc.model.CancelarSolicitudDto
import com.example.appcimuc.model.PaginaSolicitudesDto
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.PATCH
import retrofit2.http.DELETE
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface SolicitudesApi {
    @POST("api/v1/solicitudes")
    suspend fun crear(@Body solicitud: CrearSolicitudDto): Response<SolicitudRespuestaDto>

    @GET("api/v1/solicitudes")
    suspend fun listar(@Query("proyectoId") proyectoId: String, @Query("page") page: Int,
        @Query("size") size: Int): Response<PaginaSolicitudesDto>

    @GET("api/v1/solicitudes/{id}")
    suspend fun consultar(@Path("id") id: String): Response<SolicitudRespuestaDto>

    @PUT("api/v1/solicitudes/{id}")
    suspend fun editar(@Path("id") id: String, @Body solicitud: EditarSolicitudDto): Response<SolicitudRespuestaDto>

    @PATCH("api/v1/solicitudes/{id}/estado")
    suspend fun cancelar(@Path("id") id: String, @Body solicitud: CancelarSolicitudDto): Response<SolicitudRespuestaDto>

    @DELETE("api/v1/solicitudes/{id}")
    suspend fun eliminar(@Path("id") id: String, @Query("version") version: Long): Response<Unit>
}

object ConexionParticipacion {
    val baseUrl: String get() = BuildConfig.PARTICIPACION_BASE_URL

    fun cliente(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS).callTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false).followRedirects(false).followSslRedirects(false)
        .build()

    fun api(url: String = baseUrl, cliente: OkHttpClient = cliente()): SolicitudesApi = Retrofit.Builder()
        .baseUrl(url).client(cliente).addConverterFactory(GsonConverterFactory.create()).build()
        .create(SolicitudesApi::class.java)
}
