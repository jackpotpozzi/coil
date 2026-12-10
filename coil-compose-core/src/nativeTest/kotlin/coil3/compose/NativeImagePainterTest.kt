package coil3.compose

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.BitmapPainter
import coil3.ColorImage
import coil3.PlatformContext
import coil3.asImage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import org.jetbrains.skia.Bitmap

class NativeImagePainterTest {

    @Test
    fun bitmapImageAsPainterReturnsBitmapPainterWithIntrinsicSize() {
        val bitmap = Bitmap().apply {
            allocN32Pixels(8, 6)
        }
        val painter = bitmap.asImage().asPainter(PlatformContext.INSTANCE)

        assertIs<BitmapPainter>(painter)
        assertEquals(Size(8f, 6f), painter.intrinsicSize)
    }

    @Test
    fun colorImageAsPainterReturnsImagePainter() {
        val image = ColorImage(color = 0xFFFF0000.toInt(), width = 16, height = 12)
        val painter = image.asPainter(PlatformContext.INSTANCE)

        assertIs<ImagePainter>(painter)
        assertEquals(Size(16f, 12f), painter.intrinsicSize)
    }
}
