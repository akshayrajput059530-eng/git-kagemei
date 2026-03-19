package com.example.fraudarmour

import android.content.Context
import android.util.Log
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtException
import ai.onnxruntime.OrtSession

class OnnxSpamClassifier(context: Context) {

    private var env: OrtEnvironment? = null
    private var session: OrtSession? = null
    var isModelLoaded: Boolean = false
        private set

    init {
        try {
            env = OrtEnvironment.getEnvironment()
            val modelBytes = context.assets.open("sms_spam_model.onnx").readBytes()
            session = env?.createSession(modelBytes)
            isModelLoaded = true

            Log.d("ONNX", "Model loaded successfully")
            Log.d("ONNX", "Inputs: ${session?.inputNames}")
            Log.d("ONNX", "Outputs: ${session?.outputNames}")
        } catch (e: Exception) {
            isModelLoaded = false
            Log.e("ONNX", "Model load failed: ${e.message}", e)
        }
    }

    fun predict(text: String): Float {
        if (!isModelLoaded) return 0f

        return try {
            val ortEnv = env ?: return 0f
            val ortSession = session ?: return 0f

            val inputName = ortSession.inputNames.firstOrNull() ?: return 0f

            val inputTensor = OnnxTensor.createTensor(
                ortEnv,
                arrayOf(text)
            )

            val result = ortSession.run(mapOf(inputName to inputTensor))
            val output = result[0].value

            when (output) {
                is Array<*> -> {
                    val first = output[0]
                    when (first) {
                        is FloatArray -> {
                            if (first.size > 1) first[1] else first[0]
                        }
                        is LongArray -> {
                            if (first.isNotEmpty()) first[0].toFloat() else 0f
                        }
                        else -> 0f
                    }
                }

                is FloatArray -> {
                    if (output.size > 1) output[1] else output[0]
                }

                is LongArray -> {
                    if (output.isNotEmpty()) output[0].toFloat() else 0f
                }

                else -> 0f
            }
        } catch (e: OrtException) {
            Log.e("ONNX", "ORT prediction failed: ${e.message}", e)
            0f
        } catch (e: Exception) {
            Log.e("ONNX", "Prediction failed: ${e.message}", e)
            0f
        }
    }

    fun close() {
        try {
            session?.close()
            env?.close()
        } catch (e: Exception) {
            Log.e("ONNX", "Close failed: ${e.message}", e)
        }
    }
}