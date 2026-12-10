package coil3

import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.decode.SkiaImageDecoder
import coil3.fetch.SourceFetchResult
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.SuccessResult
import coil3.util.application
import coil3.util.defaultMemoryCacheSizePercent
import coil3.util.totalAvailableMemoryBytes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.fakefilesystem.FakeFileSystem

class NativeSkiaImageDecoderTest {

    @Test
    fun platformContextAndMemoryCacheDefaults() {
        val context = PlatformContext.INSTANCE
        assertSame(context, context.application)
        assertEquals(0.15, context.defaultMemoryCacheSizePercent())
        assertTrue(context.totalAvailableMemoryBytes() > 0L)

        val memoryCache = MemoryCache.Builder()
            .maxSizePercent(context)
            .build()
        assertTrue(memoryCache.maxSize > 0L)
    }

    @Test
    fun skiaImageDecoderDecodesPng() = runTest {
        val context = PlatformContext.INSTANCE
        val fileSystem = FakeFileSystem()
        val imageLoader = ImageLoader.Builder(context)
            .diskCache(null)
            .fileSystem(fileSystem)
            .build()
        val options = Options(context, fileSystem = fileSystem)
        val source = ImageSource(
            source = Buffer().write(PNG_4X4_RED),
            fileSystem = fileSystem,
        )
        val decoder = SkiaImageDecoder.Factory().create(
            result = SourceFetchResult(source, "image/png", DataSource.MEMORY),
            options = options,
            imageLoader = imageLoader,
        )

        val result = assertNotNull(decoder.decode())
        val image = assertIs<BitmapImage>(result.image)
        assertEquals(4, image.width)
        assertEquals(4, image.height)
        val pixels = assertNotNull(image.bitmap.readPixels())
        assertEquals(4 * 4 * 4, pixels.size)
        assertTrue(pixels.any { it.toInt() != 0 })
    }

    @Test
    fun imageLoaderExecutesByteArrayPng() = runTest {
        val context = PlatformContext.INSTANCE
        val imageLoader = ImageLoader.Builder(context)
            .diskCache(null)
            .memoryCache(null)
            .build()
        val request = ImageRequest.Builder(context)
            .data(PNG_4X4_RED)
            .build()

        val result = assertIs<SuccessResult>(imageLoader.execute(request))
        val image = assertIs<BitmapImage>(result.image)
        assertEquals(4, image.width)
        assertEquals(4, image.height)
    }

    private companion object {
        // 4x4 RGBA PNG filled with ARGB(255, 220, 40, 30)
        private val PNG_4X4_RED = byteArrayOf(
            0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte(),
            0x0D.toByte(), 0x0A.toByte(), 0x1A.toByte(), 0x0A.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x0D.toByte(),
            0x49.toByte(), 0x48.toByte(), 0x44.toByte(), 0x52.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x04.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x04.toByte(),
            0x08.toByte(), 0x06.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x00.toByte(), 0xA9.toByte(), 0xF1.toByte(), 0x9E.toByte(),
            0x7E.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x01.toByte(), 0x73.toByte(), 0x52.toByte(), 0x47.toByte(),
            0x42.toByte(), 0x00.toByte(), 0xAE.toByte(), 0xCE.toByte(),
            0x1C.toByte(), 0xE9.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x00.toByte(), 0x04.toByte(), 0x67.toByte(), 0x41.toByte(),
            0x4D.toByte(), 0x41.toByte(), 0x00.toByte(), 0x00.toByte(),
            0xB1.toByte(), 0x8F.toByte(), 0x0B.toByte(), 0xFC.toByte(),
            0x61.toByte(), 0x05.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x00.toByte(), 0x09.toByte(), 0x70.toByte(), 0x48.toByte(),
            0x59.toByte(), 0x73.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x10.toByte(), 0xEA.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x10.toByte(), 0xEA.toByte(), 0x01.toByte(), 0x82.toByte(),
            0xD3.toByte(), 0x0A.toByte(), 0x98.toByte(), 0x00.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x13.toByte(), 0x49.toByte(),
            0x44.toByte(), 0x41.toByte(), 0x54.toByte(), 0x18.toByte(),
            0x57.toByte(), 0x63.toByte(), 0xB8.toByte(), 0xA3.toByte(),
            0x21.toByte(), 0xF7.toByte(), 0x1F.toByte(), 0x19.toByte(),
            0x93.toByte(), 0x2C.toByte(), 0x20.toByte(), 0xF7.toByte(),
            0x1F.toByte(), 0x00.toByte(), 0x83.toByte(), 0xA8.toByte(),
            0x22.toByte(), 0x11.toByte(), 0x51.toByte(), 0xB0.toByte(),
            0x3C.toByte(), 0x32.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x49.toByte(), 0x45.toByte(),
            0x4E.toByte(), 0x44.toByte(), 0xAE.toByte(), 0x42.toByte(),
            0x60.toByte(), 0x82.toByte(),
        )
    }
}
