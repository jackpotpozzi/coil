package coil3.svg

import coil3.BitmapImage
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.SuccessResult
import coil3.toBitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.fakefilesystem.FakeFileSystem

class NativeSvgDecoderTest {

    @Test
    fun svgDecoderDecodesAndRendersToBitmap() = runTest {
        val context = PlatformContext.INSTANCE
        val fileSystem = FakeFileSystem()
        val imageLoader = ImageLoader.Builder(context)
            .diskCache(null)
            .fileSystem(fileSystem)
            .build()
        val options = Options(context, fileSystem = fileSystem)
        val source = ImageSource(
            source = Buffer().writeUtf8(SIMPLE_SVG),
            fileSystem = fileSystem,
        )
        val decoder = assertNotNull(
            SvgDecoder.Factory(renderToBitmap = false).create(
                result = SourceFetchResult(source, "image/svg+xml", DataSource.MEMORY),
                options = options,
                imageLoader = imageLoader,
            ),
        )

        val result = assertNotNull(decoder.decode())
        val svgImage = assertIs<SvgImage>(result.image)
        assertEquals(32, svgImage.width)
        assertEquals(24, svgImage.height)

        val bitmap = svgImage.toBitmap()
        assertEquals(32, bitmap.width)
        assertEquals(24, bitmap.height)
        val pixels = assertNotNull(bitmap.readPixels())
        assertEquals(32 * 24 * 4, pixels.size)
        assertTrue(pixels.any { it.toInt() != 0 })
    }

    @Test
    fun svgDecoderRenderToBitmapDirectly() = runTest {
        val context = PlatformContext.INSTANCE
        val fileSystem = FakeFileSystem()
        val imageLoader = ImageLoader.Builder(context)
            .diskCache(null)
            .fileSystem(fileSystem)
            .build()
        val options = Options(context, fileSystem = fileSystem)
        val source = ImageSource(
            source = Buffer().writeUtf8(SIMPLE_SVG),
            fileSystem = fileSystem,
        )
        val decoder = assertNotNull(
            SvgDecoder.Factory(renderToBitmap = true).create(
                result = SourceFetchResult(source, "image/svg+xml", DataSource.MEMORY),
                options = options,
                imageLoader = imageLoader,
            ),
        )

        val result = assertNotNull(decoder.decode())
        val bitmapImage = assertIs<BitmapImage>(result.image)
        assertEquals(32, bitmapImage.width)
        assertEquals(24, bitmapImage.height)
        val pixels = assertNotNull(bitmapImage.bitmap.readPixels())
        assertTrue(pixels.any { it.toInt() != 0 })
    }

    @Test
    fun imageLoaderAutoRegistersSvgDecoderViaServiceLoader() = runTest {
        val context = PlatformContext.INSTANCE
        val imageLoader = ImageLoader.Builder(context)
            .diskCache(null)
            .memoryCache(null)
            .build()
        val request = ImageRequest.Builder(context)
            .data(SIMPLE_SVG.encodeToByteArray())
            .build()

        val result = assertIs<SuccessResult>(imageLoader.execute(request))
        val image = assertIs<BitmapImage>(result.image)
        assertEquals(32, image.width)
        assertEquals(24, image.height)
        val pixels = assertNotNull(image.bitmap.readPixels())
        assertTrue(pixels.any { it.toInt() != 0 })
    }

    private companion object {
        private const val SIMPLE_SVG = """<svg xmlns="http://www.w3.org/2000/svg" width="32" height="24" viewBox="0 0 32 24"><rect width="32" height="24" fill="#dc281e"/></svg>"""
    }
}
