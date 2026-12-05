package com.example.equipmentleasing.common.ml

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

data class EquipmentDefectPrediction(
    val label: String,
    val recognized: Boolean,
    val rawTopScore: Float
)

/** Keeps all LiteRT creation, inference, and reuse on one background thread. */
object EquipmentDefectClassifier {
    private val dispatcher = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "equipment-defect-inference")
    }.asCoroutineDispatcher()

    suspend fun classify(context: Context, bitmap: Bitmap): EquipmentDefectPrediction =
        withContext(dispatcher) {
            val prediction = LocalEquipmentDefectModel.classify(context.applicationContext, bitmap)
            EquipmentDefectPrediction(
                prediction.label,
                prediction.isRecognized,
                prediction.rawTopScore
            )
        }
}
