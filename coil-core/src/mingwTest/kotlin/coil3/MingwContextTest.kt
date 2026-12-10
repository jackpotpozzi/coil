package coil3

import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.util.totalAvailableMemoryBytes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

class MingwContextTest {

    @Test
    fun mingwPlatformContextAndWindowsUri() {
        assertSame(PlatformContext.INSTANCE, PlatformContext.INSTANCE)
        assertEquals(512L * 1024L * 1024L, PlatformContext.INSTANCE.totalAvailableMemoryBytes())

        val uri = "C:\\Users\\test\\image.png".toUri()
        assertNull(uri.scheme)
        assertEquals("C:/Users/test/image.png", uri.path)
        assertEquals("C:\\Users\\test\\image.png", uri.filePath)
    }

    @Test
    fun mingwImageLoaderLoadsWindowsPathWithHash() = runTest {
        val fileSystem = FakeFileSystem()
        val dir = "C:\\test".toPath()
        fileSystem.createDirectories(dir)
        val file = dir / "fi#le.png"
        fileSystem.write(file) {
            write(PNG_4X4_RED)
        }

        val imageLoader = ImageLoader.Builder(PlatformContext.INSTANCE)
            .diskCache(null)
            .memoryCache(null)
            .fileSystem(fileSystem)
            .build()
        val request = ImageRequest.Builder(PlatformContext.INSTANCE)
            .data(file)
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
