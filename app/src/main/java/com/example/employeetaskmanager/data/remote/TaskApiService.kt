package com.example.employeetaskmanager.data.remote

import com.example.employeetaskmanager.data.remote.model.TaskResponse
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

data class TaskRequest(
    @SerializedName("id") val id: String?,
    @SerializedName("title") val title: String,
    @SerializedName("completed") val completed: Boolean,
    @SerializedName("userId") val userId: Int = 1
)

interface TaskApiService {

    @GET("todos")
    suspend fun getTasks(): List<TaskResponse>

    @POST("todos")
    suspend fun createTask(@Body task: TaskRequest): TaskResponse

    companion object {
        private const val BASE_URL = "https://jsonplaceholder.typicode.com/"

        fun create(): TaskApiService {
            val okHttpClient = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(TaskApiService::class.java)
        }
    }
}
