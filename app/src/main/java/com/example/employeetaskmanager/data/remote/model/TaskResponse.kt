package com.example.employeetaskmanager.data.remote.model

import com.google.gson.annotations.SerializedName

data class TaskResponse(
    @SerializedName("userId")
    val userId: Int,
    @SerializedName("id")
    val id: Int,
    @SerializedName("title")
    val title: String,
    @SerializedName("completed")
    val completed: Boolean
)
