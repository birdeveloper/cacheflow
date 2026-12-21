package com.cacheflow.sdk

import android.content.Context
import com.cacheflow.sdk.download.DownloadManager
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.io.File
import java.nio.file.Files

class FileDownloadServiceTest {

    private val server = MockWebServer()
    private val dir: File = Files.createTempDirectory("cacheflow").toFile()
    private lateinit var service: FileDownloadService

    @Before
    fun setUp() {
        server.start()
        val context: Context = mock()
        whenever(context.getExternalFilesDir(anyOrNull())).thenReturn(dir)
        service = FileDownloadService(DownloadManager(context, OkHttpClient()))
    }

    @After
    fun tearDown() {
        server.shutdown()
        dir.deleteRecursively()
    }

    @Test
    fun flowEmitsDownloadedFile() = runBlocking {
        server.enqueue(MockResponse().setBody("hello"))

        val results = withTimeout(5_000) {
            service.downloadFile(server.url("/a.txt").toString(), "a.txt").toList()
        }

        val last = results.lastOrNull()
        assertTrue("expected Success, got $results", last is Result.Success)
        assertEquals("hello", ((last as Result.Success).data as File).readText())
    }

    @Test
    fun flowEmitsFailureOnHttpError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404))

        val results = withTimeout(5_000) {
            service.downloadFile(server.url("/a.txt").toString(), "a.txt").toList()
        }

        assertTrue("expected Failure, got $results", results.lastOrNull() is Result.Failure)
    }
}
