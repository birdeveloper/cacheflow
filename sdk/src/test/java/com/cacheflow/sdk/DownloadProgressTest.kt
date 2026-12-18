package com.cacheflow.sdk

import android.content.Context
import com.cacheflow.sdk.download.DownloadManager
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.Mockito.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class DownloadProgressTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun progressStaysBetween0And100ForFilesOver21MB() {
        val size = 25 * 1024 * 1024
        server.enqueue(MockResponse().setBody(Buffer().write(ByteArray(size))))

        val context = mock(Context::class.java)
        `when`(context.getExternalFilesDir(any())).thenReturn(tmp.root)

        val progress = mutableListOf<Int>()
        var done: File? = null
        var error: Exception? = null
        val latch = CountDownLatch(1)

        DownloadManager(context, OkHttpClient()).downloadFile(
            server.url("/big.bin").toString(),
            "big.bin",
            object : DownloadManager.DownloadListener {
                override fun onProgressUpdate(percentage: Int) { progress.add(percentage) }
                override fun onDownloadComplete(file: File) { done = file; latch.countDown() }
                override fun onDownloadFailed(exception: Exception) { error = exception; latch.countDown() }
            }
        )

        assertTrue(latch.await(30, TimeUnit.SECONDS))
        assertEquals(null, error)
        assertEquals(tmp.root, done!!.parentFile)
        assertEquals(size.toLong(), done!!.length())
        val bad = progress.filter { it !in 0..100 }
        assertTrue("out of range: ${bad.take(3)} (min ${progress.minOrNull()})", bad.isEmpty())
        assertEquals(100, progress.last())
    }
}
