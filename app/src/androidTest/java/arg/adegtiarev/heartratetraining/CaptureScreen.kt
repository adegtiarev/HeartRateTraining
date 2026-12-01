package arg.adegtiarev.heartratetraining

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File

internal fun SemanticsNodeInteraction.captureScreen(name: String) {
    if (InstrumentationRegistry.getArguments().getString("captureScreens") != "true") return
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val bitmap = captureToImage().asAndroidBitmap()
    File(context.cacheDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
