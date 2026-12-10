package coil3.compose

import androidx.compose.runtime.Stable
import coil3.annotation.ExperimentalCoilApi
import kotlin.jvm.JvmField

@ExperimentalCoilApi
@Stable
actual interface AsyncImageModelEqualityDelegate {
    actual fun equals(self: Any?, other: Any?): Boolean
    actual fun hashCode(self: Any?): Int

    actual companion object {
        @JvmField actual val Default: AsyncImageModelEqualityDelegate =
            createDefaultAsyncImageModelEqualityDelegate()

        @JvmField actual val AllProperties: AsyncImageModelEqualityDelegate =
            createAllPropertiesAsyncImageModelEqualityDelegate()
    }
}
