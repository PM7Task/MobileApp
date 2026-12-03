package com.example.mobileapp.data

import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

internal fun apiTransport(baseUrl: String, json: Json, client: OkHttpClient = apiHttpClient()): Retrofit? =
    baseUrl.takeIf(String::isNotBlank)?.let { url ->
        Retrofit.Builder()
            .baseUrl(url)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

private fun apiHttpClient() = OkHttpClient.Builder()
    .callTimeout(8, TimeUnit.SECONDS)
    .followRedirects(false)
    .followSslRedirects(false)
    .retryOnConnectionFailure(false)
    .build()
