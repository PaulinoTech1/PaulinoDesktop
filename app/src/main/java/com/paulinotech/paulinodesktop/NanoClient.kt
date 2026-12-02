package com.paulinotech.paulinodesktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.GenerateContentRequest
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.TextPart
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

internal sealed class NanoPhase {
    data object Checking : NanoPhase()
    data object Ready : NanoPhase()
    data object Unavailable : NanoPhase()
    data class Downloading(val bytes: Long) : NanoPhase()
    data class Failed(val detail: String) : NanoPhase()
}

internal class NanoClient {
    var phase by mutableStateOf<NanoPhase>(NanoPhase.Checking)
        private set

    private var model: GenerativeModel? = null

    suspend fun prepare() {
        try {
            val client = Generation.getClient()
            model = client
            when (client.checkStatus()) {
                FeatureStatus.AVAILABLE -> becomeReady(client)
                FeatureStatus.DOWNLOADABLE, FeatureStatus.DOWNLOADING -> download(client)
                else -> phase = NanoPhase.Unavailable
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            phase = NanoPhase.Failed(error.message ?: error.javaClass.simpleName)
        }
    }

    fun markFailed(detail: String) {
        phase = NanoPhase.Failed(detail)
    }

    fun reset() {
        model = null
        phase = NanoPhase.Checking
    }

    suspend fun complete(prompt: String): String? {
        val client = model ?: return null
        if (phase != NanoPhase.Ready) return null
        return try {
            val request = GenerateContentRequest.Builder(TextPart(prompt)).apply {
                temperature = 0f
                topK = 1
                maxOutputTokens = 80
            }.build()
            client.generateContent(request).candidates.firstOrNull()?.text?.takeIf { it.isNotBlank() }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun download(client: GenerativeModel) {
        phase = NanoPhase.Downloading(0)
        client.download().collect { status ->
            when (status) {
                is DownloadStatus.DownloadStarted -> phase = NanoPhase.Downloading(0)
                is DownloadStatus.DownloadProgress -> phase = NanoPhase.Downloading(status.totalBytesDownloaded)
                DownloadStatus.DownloadCompleted -> becomeReady(client)
                is DownloadStatus.DownloadFailed -> phase = NanoPhase.Failed(status.e.message ?: "Gemini Nano download failed")
            }
        }
        if (phase is NanoPhase.Downloading) {
            delay(2_000)
            if (client.checkStatus() == FeatureStatus.AVAILABLE) becomeReady(client)
        }
    }

    private suspend fun becomeReady(client: GenerativeModel) {
        try {
            client.warmup()
        } catch (_: Exception) {
            // A failed warmup still leaves the model available for the next request.
        }
        phase = NanoPhase.Ready
    }
}
