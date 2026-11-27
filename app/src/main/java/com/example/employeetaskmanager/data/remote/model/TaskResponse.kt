package com.example.employeetaskmanager.data.remote.model

import com.google.gson.annotations.SerializedName

data class TaskResponse(
    @SerializedName("userId")
    val userId: Int? = null,
    @SerializedName("id")
    val id: Int? = null,
    @SerializedName("title")
    val title: String? = null,
    @SerializedName("completed")
    val completed: Boolean? = null
)
