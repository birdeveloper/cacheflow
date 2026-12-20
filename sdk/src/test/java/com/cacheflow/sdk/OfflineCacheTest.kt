package com.cacheflow.sdk

import com.cacheflow.sdk.cache.CacheDao
import com.cacheflow.sdk.cache.CacheDatabase
import com.cacheflow.sdk.cache.CacheEntity
import com.cacheflow.sdk.config.CacheFlowConfig
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.io.IOException

class OfflineCacheTest {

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
    fun validCacheIsReturnedWhenThereIsNoNetwork() = runBlocking {
        val results = CacheFlow.performRequest<Item>(url, {
            throw IOException("Unable to resolve host")
        }).toList()

        assertEquals(Result.Success(Item("cached")), results.last())
    }

    private fun setField(name: String, value: Any) {
        CacheFlow::class.java.getDeclaredField(name).apply { isAccessible = true }.set(null, value)
    }
}
