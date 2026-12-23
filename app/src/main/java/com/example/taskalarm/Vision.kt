package com.example.taskalarm

import android.content.Context
import android.graphics.Bitmap
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.imageclassifier.ImageClassifier

// What the screen asks for -> labels the model may give it
val OBJECTS = mapOf(
    "pen" to listOf("ballpoint", "fountain pen"),
    "slipper or shoe" to listOf("sandal", "loafer", "clog", "running shoe"),
    "cup or mug" to listOf("cup", "coffee mug"),
    "bottle" to listOf("water bottle", "pop bottle"),
    "keyboard" to listOf("computer keyboard", "space bar"),
    "remote control" to listOf("remote control"),
    "backpack" to listOf("backpack")
)

object Vision {
    // Lower if real objects get rejected
    private const val MIN_SCORE = 0.15f

    fun matches(c: Context, name: String, photo: Bitmap): Boolean {
        val wanted = OBJECTS[name] ?: return false
        val options = ImageClassifier.ImageClassifierOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("efficientnet_lite0.tflite").build())
            .setMaxResults(5)
            .build()
        return ImageClassifier.createFromOptions(c, options).use { model ->
            val image = BitmapImageBuilder(photo.copy(Bitmap.Config.ARGB_8888, false)).build()
            model.classify(image).classificationResult().classifications()[0].categories()
                .any { it.categoryName().lowercase() in wanted && it.score() >= MIN_SCORE }
        }
    }
}
