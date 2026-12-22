package com.example

import okhttp3.OkHttpClient

object HttpLoggingHelper {
    fun apply(builder: OkHttpClient.Builder): OkHttpClient.Builder = builder
}
