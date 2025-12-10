package com.example.maliciousurldetector.data.remote

import retrofit2.http.Body
import retrofit2.http.POST

data class PredictReq(val text: String)
data class PredictRes(val prediction: String, val confidence: Double?)

interface MlApi {
    @POST("/predict")
    suspend fun predict(@Body body: PredictReq): PredictRes
}
