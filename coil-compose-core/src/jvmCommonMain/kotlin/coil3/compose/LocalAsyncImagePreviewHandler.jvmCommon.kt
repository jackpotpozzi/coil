package coil3.compose

import androidx.compose.runtime.Stable
import coil3.Image
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePainter.State.Success
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlin.jvm.JvmField
import kotlin.jvm.JvmName

@ExperimentalCoilApi
@Stable
actual fun interface AsyncImagePreviewHandler {

    actual suspend fun handle(
        imageLoader: ImageLoader,
        request: ImageRequest,
    ): AsyncImagePainter.State

    actual companion object {
        @JvmField actual val Default: AsyncImagePreviewHandler =
            createDefaultAsyncImagePreviewHandler()
    }
}

@ExperimentalCoilApi
@JvmName("AsyncImagePreviewHandlerNotNull")
actual inline fun AsyncImagePreviewHandler(
    crossinline image: suspend (request: ImageRequest) -> Image,
): AsyncImagePreviewHandler = AsyncImagePreviewHandler { _, request ->
    image(request).let { Success(it.asPainter(request.context), SuccessResult(it, request)) }
}
