package com.example.easylife

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.easylife.data.repository.StylingThemeState
import com.example.easylife.data.util.CustomIconStorage
import com.example.easylife.data.util.ExtraInfoState
import com.example.easylife.data.util.IncomingReceiptPayload
import com.example.easylife.data.util.ReceiptArchiveStorage
import com.example.easylife.data.util.ReceiptScannerHelper
import com.example.easylife.data.util.SharedReceiptBridge
import com.example.easylife.data.util.TransactionIconRuleState
import com.example.easylife.ui.screen.MasterFinancialBookScreen
import com.example.easylife.ui.theme.EasyLifeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        StylingThemeState.init(applicationContext)
        ExtraInfoState.init(applicationContext)
        TransactionIconRuleState.init(applicationContext)
        CustomIconStorage.init(applicationContext)
        ReceiptArchiveStorage.init(applicationContext)

        if (savedInstanceState == null) {
            handleIncomingReceiptIntent(intent)
        }

        setContent {
            EasyLifeTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MasterFinancialBookScreen()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingReceiptIntent(intent)
    }

    private fun handleIncomingReceiptIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        val mimeType = intent.type

        when (action) {
            Intent.ACTION_SEND -> {
                val streamUri = extractStreamUri(intent)
                if (streamUri != null) {
                    val cached = ReceiptScannerHelper.copyIncomingUriToCache(
                        context = applicationContext,
                        sourceUri = streamUri,
                        mimeTypeHint = mimeType
                    )
                    if (cached != null) {
                        SharedReceiptBridge.submitIncoming(
                            IncomingReceiptPayload.MediaUri(cached.first, cached.second)
                        )
                    } else {
                        SharedReceiptBridge.submitIncoming(
                            IncomingReceiptPayload.MediaUri(streamUri, mimeType)
                        )
                    }
                } else {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!sharedText.isNullOrBlank()) {
                        SharedReceiptBridge.submitIncoming(
                            IncomingReceiptPayload.PlainText(sharedText)
                        )
                    }
                }
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = extractMultipleStreamUris(intent)
                if (uris.isNotEmpty()) {
                    val resolved = uris.map { uri ->
                        ReceiptScannerHelper.copyIncomingUriToCache(
                            context = applicationContext,
                            sourceUri = uri,
                            mimeTypeHint = mimeType
                        ) ?: (uri to mimeType)
                    }
                    if (resolved.size == 1) {
                        val first = resolved.first()
                        SharedReceiptBridge.submitIncoming(
                            IncomingReceiptPayload.MediaUri(first.first, first.second)
                        )
                    } else {
                        SharedReceiptBridge.submitIncoming(
                            IncomingReceiptPayload.MultipleMediaUris(resolved)
                        )
                    }
                }
            }

            Intent.ACTION_VIEW -> {
                val dataUri = intent.data ?: return
                val cached = ReceiptScannerHelper.copyIncomingUriToCache(
                    context = applicationContext,
                    sourceUri = dataUri,
                    mimeTypeHint = mimeType
                )
                if (cached != null) {
                    SharedReceiptBridge.submitIncoming(
                        IncomingReceiptPayload.MediaUri(cached.first, cached.second)
                    )
                } else {
                    SharedReceiptBridge.submitIncoming(
                        IncomingReceiptPayload.MediaUri(dataUri, mimeType)
                    )
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractStreamUri(intent: Intent): Uri? {
        val direct = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }
        if (direct != null) return direct
        // Fallback: Manche Apps legen die URI in clipData ab
        return intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
    }

    @Suppress("DEPRECATION")
    private fun extractMultipleStreamUris(intent: Intent): List<Uri> {
        val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
        }
        if (!list.isNullOrEmpty()) return list

        val clip = intent.clipData ?: return emptyList()
        val result = mutableListOf<Uri>()
        for (i in 0 until clip.itemCount) {
            clip.getItemAt(i)?.uri?.let { result.add(it) }
        }
        return result
    }
}
