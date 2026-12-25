package com.wa.beastclient.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.wa.beastclient.R
import com.wa.beastclient.core.calling.CallStateManager
import com.wa.beastclient.core.calling.extractDialablePhoneDigits
import com.wa.beastclient.core.i18n.appString
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.domain.stealth.CallBackendMode
import com.wa.beastclient.domain.stealth.GlobalStealthConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private data class CallRequest(val peerJid: String, val peerName: String, val avatarPath: String?, val isVideo: Boolean)

/**
 * Starts a call from any page, asking for the microphone and camera first when needed.
 * [onSetupNeeded] opens the calling settings when calls are turned off.
 */
@Composable
fun rememberCallLauncher(
    stealth: GlobalStealthConfig,
    onSetupNeeded: () -> Unit
): (peerJid: String, peerName: String, avatarPath: String?, isVideo: Boolean) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<CallRequest?>(null) }
    fun say(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    fun has(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    val start: (CallRequest) -> Unit = { req ->
        val isGroup = req.peerJid.endsWith("@g.us")
        scope.launch {
            val digits = if (isGroup) "" else withContext(Dispatchers.IO) {
                extractDialablePhoneDigits(req.peerJid).ifEmpty {
                    val entry = runCatching {
                        JSONObject(WaRealtimeService.resolveParticipantNamesJson(req.peerJid)).optJSONObject(req.peerJid)
                    }.getOrNull()
                    extractDialablePhoneDigits(req.peerJid, entry?.optString("altJid").orEmpty(), entry?.optString("phone").orEmpty())
                }
            }
            when {
                stealth.offlineMode -> say(appString(R.string.chat_disable_offline_mode_to_place_calls))
                stealth.callBackendMode == CallBackendMode.OFF -> onSetupNeeded()
                !isGroup && digits.isEmpty() -> say(appString(R.string.chat_unable_to_resolve_contact_phone_number))
                else -> CallStateManager.startOutgoingCall(
                    context = context,
                    peerJid = req.peerJid,
                    peerName = req.peerName,
                    peerAvatarPath = req.avatarPath,
                    phoneDigits = digits,
                    isVideo = req.isVideo,
                    isGroup = isGroup
                )
            }
        }
    }
    val askPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val req = pending ?: return@rememberLauncherForActivityResult
        pending = null
        if (has(Manifest.permission.RECORD_AUDIO) && (!req.isVideo || has(Manifest.permission.CAMERA))) {
            start(req)
        } else {
            say(
                if (req.isVideo) appString(R.string.chat_microphone_amp_camera_permissions_are_required)
                else appString(R.string.chat_microphone_permission_is_required_for_voice)
            )
        }
    }
    return { peerJid, peerName, avatarPath, isVideo ->
        if (com.wa.beastclient.core.calling.isMetaAiCallBlocked(peerJid)) {
            say(appString(R.string.chat_this_chat_doesn_t_support_whatsapp))
        } else if (stealth.offlineMode) {
            say(appString(R.string.chat_disable_offline_mode_to_place_calls))
        } else if (stealth.callBackendMode == CallBackendMode.OFF) {
            onSetupNeeded()
        } else {
            val request = CallRequest(peerJid, peerName, avatarPath, isVideo)
            val missing = buildList {
                add(Manifest.permission.RECORD_AUDIO)
                if (isVideo) add(Manifest.permission.CAMERA)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(Manifest.permission.BLUETOOTH_CONNECT)
            }.filterNot(::has)
            if (missing.isEmpty()) start(request) else {
                pending = request
                askPermissions.launch(missing.toTypedArray())
            }
        }
    }
}
