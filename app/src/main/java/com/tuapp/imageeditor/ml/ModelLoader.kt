package com.tuapp.imageeditor.ml

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.channels.FileChannel

internal object ModelLoader {

    /** Mapea el modelo desde assets y crea el intérprete (una sola vez por instancia). */
    fun load(context: Context, assetName: String, threads: Int = 4): Interpreter {
        val afd = context.assets.openFd(assetName)
        val modelBuffer = FileInputStream(afd.fileDescriptor).use { stream ->
            stream.channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
        }
        afd.close()
        return Interpreter(
            modelBuffer,
            Interpreter.Options().apply { setNumThreads(threads) }
        )
    }
}
