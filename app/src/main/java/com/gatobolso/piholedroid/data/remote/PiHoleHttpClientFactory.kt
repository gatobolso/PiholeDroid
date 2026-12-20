package com.gatobolso.piholedroid.data.remote

import android.annotation.SuppressLint
import com.gatobolso.piholedroid.BuildConfig
import com.gatobolso.piholedroid.core.network.UrlNormalizer
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class PiHoleHttpClientFactory {

    val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = false
        isLenient = true
    }

    private val apiCache = ConcurrentHashMap<ApiCacheKey, PiHoleV6Api>()
    private val longApiCache = ConcurrentHashMap<ApiCacheKey, PiHoleV6Api>()

    private val loggingInterceptor by lazy {
        HttpLoggingInterceptor().apply {
            redactHeader("X-FTL-SID")
            redactHeader("X-FTL-CSRF")
            redactHeader("Cookie")
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
    }

    private val defaultClient: OkHttpClient by lazy {
        baseClientBuilder().build()
    }

    private val insecureClient: OkHttpClient by lazy {
        createSelfSignedClient(readTimeoutSec = 15, writeTimeoutSec = 15)
    }

    private val longDefaultClient: OkHttpClient by lazy {
        baseClientBuilder(readTimeoutSec = 120, writeTimeoutSec = 120).build()
    }

    private val longInsecureClient: OkHttpClient by lazy {
        createSelfSignedClient(readTimeoutSec = 120, writeTimeoutSec = 120)
    }

    fun getApi(baseUrl: String, allowSelfSignedCerts: Boolean): PiHoleV6Api {
        val retrofitBaseUrl = UrlNormalizer.toRetrofitBaseUrl(baseUrl)
        val key = ApiCacheKey(retrofitBaseUrl, allowSelfSignedCerts)
        return apiCache.getOrPut(key) {
            val client = if (allowSelfSignedCerts) insecureClient else defaultClient
            Retrofit.Builder()
                .baseUrl(retrofitBaseUrl)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(PiHoleV6Api::class.java)
        }
    }

    fun getLongTimeoutApi(baseUrl: String, allowSelfSignedCerts: Boolean): PiHoleV6Api {
        val retrofitBaseUrl = UrlNormalizer.toRetrofitBaseUrl(baseUrl)
        val key = ApiCacheKey(retrofitBaseUrl, allowSelfSignedCerts)
        return longApiCache.getOrPut(key) {
            val client = if (allowSelfSignedCerts) longInsecureClient else longDefaultClient
            Retrofit.Builder()
                .baseUrl(retrofitBaseUrl)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(PiHoleV6Api::class.java)
        }
    }

    private fun baseClientBuilder(
        readTimeoutSec: Long = 15,
        writeTimeoutSec: Long = 15
    ): OkHttpClient.Builder {
        return OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
            .writeTimeout(writeTimeoutSec, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
    }

    @SuppressLint("CustomX509TrustManager", "TrustAllX509TrustManager")
    private fun createSelfSignedClient(
        readTimeoutSec: Long,
        writeTimeoutSec: Long
    ): OkHttpClient {
        val trustAllManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trustAllManager), SecureRandom())
        }
        return baseClientBuilder(readTimeoutSec, writeTimeoutSec)
            .sslSocketFactory(sslContext.socketFactory, trustAllManager)
            .hostnameVerifier { _, _ -> true }
            .build()
    }

    private data class ApiCacheKey(
        val baseUrl: String,
        val allowSelfSignedCerts: Boolean
    )
}
