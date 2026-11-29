package com.example.appcimuc.repository

import com.example.appcimuc.BuildConfig
import com.example.appcimuc.model.CrearSolicitudDto
import com.example.appcimuc.model.SolicitudRespuestaDto
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface SolicitudesApi {
    @POST("api/v1/solicitudes")
    suspend fun crear(@Body solicitud: CrearSolicitudDto): Response<SolicitudRespuestaDto>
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
