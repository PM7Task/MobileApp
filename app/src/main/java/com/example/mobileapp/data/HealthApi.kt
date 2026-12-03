package com.example.mobileapp.data

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Streaming

internal interface HealthApi {
    @GET("health/live")
    @Streaming
    suspend fun liveness(): Response<ResponseBody>
}