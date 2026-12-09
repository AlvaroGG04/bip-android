package com.alvarogg.bip.core.network.api

import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Header

/** EMT MobilityLabs identity endpoints. Called without the auth interceptor. */
interface EmtAuthApi {

    /**
     * Opens a session with the app credentials (EMT's "protected" mode).
     *
     * Returns the raw body because EMT sends its JSON envelope with an error code even on
     * HTTP 403/405, so the caller parses it whatever the status. Blocking on purpose: it runs
     * inside an OkHttp interceptor, which is already on a background thread.
     */
    @GET("v1/mobilitylabs/user/login/")
    fun login(
        @Header("X-ClientId") clientId: String,
        @Header("passKey") passKey: String,
    ): Call<ResponseBody>
}
