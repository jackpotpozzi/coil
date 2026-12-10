package coil3.compose

import androidx.compose.runtime.Stable
import coil3.annotation.ExperimentalCoilApi

@ExperimentalCoilApi
@Stable
actual interface AsyncImageModelEqualityDelegate {
    actual fun equals(self: Any?, other: Any?): Boolean
    actual fun hashCode(self: Any?): Int

    actual companion object {
        actual val Default: AsyncImageModelEqualityDelegate =
            createDefaultAsyncImageModelEqualityDelegate()

        actual val AllProperties: AsyncImageModelEqualityDelegate =
            createAllPropertiesAsyncImageModelEqualityDelegate()
    }
}
