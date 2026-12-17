package gdn.stieglitz.rapport.ui.viewer

import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.pdf.PdfDocument
import androidx.pdf.PdfLoader
import androidx.pdf.RenderParams
import java.io.IOException
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ViewerViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a loader that never answers ends in an error, not in endless loading`() = runTest(dispatcher) {
        val vm = ViewerViewModel(FakeLoader { awaitCancellation() }, Uri.EMPTY)
        advanceTimeBy(10_000)
        assertEquals(ViewerState.Loading, vm.state.value)
        advanceUntilIdle()
        assertEquals(ViewerState.Failed, vm.state.value)
    }

    @Test
    fun `a document that opens too late is closed`() = runTest(dispatcher) {
        var closed = false
        val document = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(PdfDocument::class.java)) { _, method, _ ->
            if (method.name == "close") closed = true
            null
        } as PdfDocument
        // Like the library's blocking call into the sandbox, which ignores cancellation
        val loader = FakeLoader {
            withContext(NonCancellable) { delay(20_000) }
            document
        }
        val vm = ViewerViewModel(loader, Uri.EMPTY)
        advanceTimeBy(16_000)
        assertEquals(ViewerState.Failed, vm.state.value)
        assertFalse(closed)
        advanceUntilIdle()
        assertTrue(closed)
        assertEquals(ViewerState.Failed, vm.state.value)
    }

    @Test
    fun `an unreadable file is an error`() = runTest(dispatcher) {
        val vm = ViewerViewModel(FakeLoader { throw IOException("broken") }, Uri.EMPTY)
        advanceUntilIdle()
        assertEquals(ViewerState.Failed, vm.state.value)
    }

    private class FakeLoader(private val open: suspend () -> PdfDocument) : PdfLoader {
        override suspend fun openDocument(uri: Uri, password: String?): PdfDocument = open()

        override suspend fun openDocument(
            uri: Uri,
            fileDescriptor: ParcelFileDescriptor,
            password: String?,
            renderParams: RenderParams,
        ): PdfDocument = open()
    }
}
