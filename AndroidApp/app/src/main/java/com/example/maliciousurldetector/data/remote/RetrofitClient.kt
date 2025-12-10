package com.example.maliciousurldetector.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // 에뮬레이터면 10.0.2.2, 실기기면 노트북 IP로 교체
    private const val BASE_URL = "http://127.0.0.1:8000"

    val api: MlApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MlApi::class.java)
    }
}
