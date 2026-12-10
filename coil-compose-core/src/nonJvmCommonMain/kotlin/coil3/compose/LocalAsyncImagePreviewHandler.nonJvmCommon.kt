package coil3.compose

import androidx.compose.runtime.Stable
import coil3.Image
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePainter.State.Success
import coil3.request.ImageRequest
import coil3.request.SuccessResult

@ExperimentalCoilApi
@Stable
actual fun interface AsyncImagePreviewHandler {

    actual suspend fun handle(
        imageLoader: ImageLoader,
        request: ImageRequest,
    ): AsyncImagePainter.State

    actual companion object {
        actual val Default: AsyncImagePreviewHandler =
            createDefaultAsyncImagePreviewHandler()
    }
}

@ExperimentalCoilApi
actual inline fun AsyncImagePreviewHandler(
    crossinline image: suspend (request: ImageRequest) -> Image,
): AsyncImagePreviewHandler = AsyncImagePreviewHandler { _, request ->
    image(request).let { Success(it.asPainter(request.context), SuccessResult(it, request)) }
}
