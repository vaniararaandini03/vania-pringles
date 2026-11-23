package com.example.vra_pringles.data.api

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object SupabaseApiClient {
    // Ganti dengan API URL Supabase Anda (akhiri dengan /rest/v1/)
    private const val BASE_URL = "https://lrmxoesbdcsfjpmszwep.supabase.co/rest/v1/"
    // Ganti dengan Publishable API Key Anda
    private const val API_KEY = "sb_publishable_GNLwf5N0DGnifpAzpIuyhA_OGe6Jy_y"

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("apikey", API_KEY)
                .addHeader("Authorization", "Bearer $API_KEY")
                .addHeader("Accept-Profile", "mobile")
                .addHeader("Content-Profile", "mobile")
                .addHeader("Content-Type", "application/json")
                .build()
            chain.proceed(request)
        }
        .build()

    val apiService: SupabaseApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApiService::class.java)
    }
}