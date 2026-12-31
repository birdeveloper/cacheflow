package com.cacheflow.sdk

import com.cacheflow.sdk.cache.CacheDao
import com.cacheflow.sdk.cache.CacheDatabase
import com.cacheflow.sdk.cache.CacheEntity
import com.cacheflow.sdk.config.CacheFlowConfig
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.io.IOException

class CancellationTest {

    data class Item(val name: String)

    private val url = "https://api.example.com/item"
    private val cacheDao: CacheDao = mock()

    @Before
    fun setUp() {
        val db: CacheDatabase = mock()
        whenever(db.cacheDao()).thenReturn(cacheDao)
        whenever(cacheDao.getCacheByUrl(url))
            .thenReturn(CacheEntity(url, """{"name":"cached"}""", System.currentTimeMillis()))
        setField("config", CacheFlowConfig<Item, Any>(responseType = Item::class))
        setField("cacheDatabase", db)
    }

    @Test
    fun collectorCanStopAtFirstSuccess() = runBlocking {
        val result = CacheFlow.performRequest<Item>(url, {
            throw IOException("Unable to resolve host")
        }).first { it is Result.Success }

        assertEquals(Result.Success(Item("cached")), result)
    }

    @Test
    fun timeoutInsideApiCallIsReportedAsFailure() = runBlocking {
        whenever(cacheDao.getCacheByUrl(url)).thenReturn(null)

        val results = CacheFlow.performRequest<Item>(url, {
            withTimeout(50) { awaitCancellation() }
        }).toList()

        assertTrue("expected Failure, got $results", results.last() is Result.Failure)
    }

    private fun setField(name: String, value: Any) {
        CacheFlow::class.java.getDeclaredField(name).apply { isAccessible = true }.set(null, value)
    }
}
