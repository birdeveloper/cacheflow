package com.cacheflow.sdk

import com.cacheflow.sdk.cache.CacheDao
import com.cacheflow.sdk.cache.CacheDatabase
import com.cacheflow.sdk.config.CacheFlowConfig
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import retrofit2.Response

class ErrorResponseCacheTest {

    private val cacheDao: CacheDao = mock()

    @Before
    fun setUp() {
        val db: CacheDatabase = mock()
        whenever(db.cacheDao()).thenReturn(cacheDao)
        setField("config", CacheFlowConfig<Any, Any>())
        setField("cacheDatabase", db)
    }

    @Test
    fun serverErrorIsNotCachedOrReturnedAsSuccess() = runBlocking {
        val results = CacheFlow.performRequest<Any>("https://api.example.com/data", {
            Response.error(500, "boom".toResponseBody())
        }).toList()

        assertTrue("last result was ${results.last()}", results.last() is Result.Failure)
        verify(cacheDao, never()).insertCache(any())
    }

    private fun setField(name: String, value: Any) {
        CacheFlow::class.java.getDeclaredField(name).apply { isAccessible = true }.set(null, value)
    }
}
