package com.example.hardware

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.Charset

enum class NfcHardwareStatus {
    SUPPORTED_ENABLED,
    SUPPORTED_DISABLED,
    NOT_SUPPORTED
}

data class NfcScanResult(
    val uidHex: String,
    val payloadText: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

object NfcManager {
    private val _lastScan = MutableSharedFlow<NfcScanResult>(extraBufferCapacity = 4)
    val lastScan: SharedFlow<NfcScanResult> = _lastScan.asSharedFlow()

    private val _pendingWritePayload = MutableStateFlow<String?>(null)
    val pendingWritePayload: StateFlow<String?> = _pendingWritePayload.asStateFlow()

    private val _writeStatus = MutableSharedFlow<Result<String>>(extraBufferCapacity = 4)
    val writeStatus: SharedFlow<Result<String>> = _writeStatus.asSharedFlow()

    fun checkStatus(context: Context): NfcHardwareStatus {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return NfcHardwareStatus.NOT_SUPPORTED
        return if (adapter.isEnabled) NfcHardwareStatus.SUPPORTED_ENABLED
        else NfcHardwareStatus.SUPPORTED_DISABLED
    }

    fun openNfcSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NFC_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                })
            } catch (_: Exception) {
            }
        }
    }

    fun enableForegroundDispatch(activity: Activity) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        if (!adapter.isEnabled) return
        val intent = Intent(activity, activity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(activity, 0, intent, flags)
        val filters = arrayOf(
            IntentFilter(NfcAdapter.ACTION_NDEF_DISCOVERED),
            IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED),
            IntentFilter(NfcAdapter.ACTION_TECH_DISCOVERED)
        )
        try {
            adapter.enableForegroundDispatch(activity, pendingIntent, filters, null)
        } catch (_: Exception) {
        }
    }

    fun disableForegroundDispatch(activity: Activity) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        try {
            adapter.disableForegroundDispatch(activity)
        } catch (_: Exception) {
        }
    }

    fun queueWriteToken(opaqueToken: String) {
        _pendingWritePayload.value = if (opaqueToken.startsWith("kcspb://")) opaqueToken
        else "kcspb://id/$opaqueToken"
    }

    fun cancelWrite() {
        _pendingWritePayload.value = null
    }

    fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        if (
            action != NfcAdapter.ACTION_NDEF_DISCOVERED &&
            action != NfcAdapter.ACTION_TAG_DISCOVERED &&
            action != NfcAdapter.ACTION_TECH_DISCOVERED
        ) return

        val tag: Tag? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
        val uidHex = tag?.id?.joinToString("") { "%02X".format(it) }.orEmpty()

        // If waiting to write an opaque ID token onto a writable NFC badge
        val writePayload = _pendingWritePayload.value
        if (writePayload != null && tag != null) {
            val result = writeUriToTag(tag, writePayload)
            _pendingWritePayload.value = null
            _writeStatus.tryEmit(result)
            return
        }

        // Otherwise read NDEF payload or fall back to raw UID hex
        var payloadText = ""
        val rawMessages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
        }
        if (!rawMessages.isNullOrEmpty()) {
            val ndefMsg = rawMessages[0] as? NdefMessage
            val firstRec = ndefMsg?.records?.firstOrNull()
            if (firstRec != null) {
                payloadText = decodeNdefRecord(firstRec)
            }
        }
        if (payloadText.isBlank()) {
            payloadText = intent.dataString.orEmpty()
        }
        _lastScan.tryEmit(NfcScanResult(uidHex = uidHex, payloadText = payloadText.trim()))
    }

    private fun decodeNdefRecord(record: NdefRecord): String {
        return try {
            when {
                record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_URI) -> {
                    record.toUri()?.toString().orEmpty()
                }
                record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_TEXT) -> {
                    val payload = record.payload
                    if (payload.isEmpty()) "" else {
                        val langLen = payload[0].toInt() and 0x3F
                        String(payload, 1 + langLen, payload.size - 1 - langLen, Charset.forName("UTF-8"))
                    }
                }
                else -> String(record.payload, Charset.forName("UTF-8"))
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun writeUriToTag(tag: Tag, uriText: String): Result<String> {
        return try {
            val uriRecord = NdefRecord.createUri(uriText)
            val message = NdefMessage(arrayOf(uriRecord))
            val ndef = Ndef.get(tag)
            if (ndef != null) {
                ndef.connect()
                if (!ndef.isWritable) {
                    ndef.close()
                    return Result.failure(IllegalStateException("NFC tag is read-only."))
                }
                if (ndef.maxSize < message.toByteArray().size) {
                    ndef.close()
                    return Result.failure(IllegalStateException("NFC tag storage too small."))
                }
                ndef.writeNdefMessage(message)
                ndef.close()
                Result.success(uriText)
            } else {
                val formatable = NdefFormatable.get(tag)
                    ?: return Result.failure(IllegalStateException("Tag does not support NDEF."))
                formatable.connect()
                formatable.format(message)
                formatable.close()
                Result.success(uriText)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class NetworkMonitor(context: Context) {
    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val _isOnline = MutableStateFlow(checkCurrent())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrent()
        }
    }

    init {
        try {
            cm?.registerDefaultNetworkCallback(callback)
        } catch (_: Exception) {
        }
    }

    fun checkCurrent(): Boolean {
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun unregister() {
        try {
            cm?.unregisterNetworkCallback(callback)
        } catch (_: Exception) {
        }
    }
}
