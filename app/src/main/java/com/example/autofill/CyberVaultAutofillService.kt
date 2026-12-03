package com.example.autofill

import android.app.assist.AssistStructure
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveInfo
import android.service.autofill.SaveRequest
import android.text.InputType
import android.view.View
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import com.example.crypto.VaultSessionManager
import com.example.data.local.AuthPreferencesRepository
import com.example.data.local.CyberVaultDatabase
import com.example.data.repository.VaultRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Native Android Autofill Framework service for CyberVault.
 * Parses AssistStructure nodes for username/password hints and supplies matching
 * decrypted credentials ONLY when the user's vault is actively unlocked in memory.
 */
@RequiresApi(Build.VERSION_CODES.O)
class CyberVaultAutofillService : AutofillService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private data class ParsedAutofillFields(
        var usernameId: AutofillId? = null,
        var passwordId: AutofillId? = null,
        var webDomain: String? = null,
        var appPackage: String? = null
    )

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {
        val structure = request.fillContexts.lastOrNull()?.structure
        if (structure == null) {
            callback.onSuccess(null)
            return
        }

        val parsed = ParsedAutofillFields(appPackage = structure.activityComponent?.packageName)
        for (i in 0 until structure.windowNodeCount) {
            val root = structure.getWindowNodeAt(i).rootViewNode
            traverseNode(root, parsed)
        }

        if (parsed.usernameId == null && parsed.passwordId == null) {
            callback.onSuccess(null)
            return
        }

        if (!VaultSessionManager.isUnlocked.value) {
            // Zero-knowledge guarantee: never expose credentials while vault is locked
            callback.onSuccess(null)
            return
        }

        serviceScope.launch {
            try {
                val db = CyberVaultDatabase.getInstance(applicationContext)
                val repo = VaultRepository(
                    db.vaultEntryDao(),
                    db.vaultFolderDao(),
                    db.securityEventDao(),
                    AuthPreferencesRepository(applicationContext)
                )
                val entries = repo.getDecryptedActiveEntriesSnapshot()
                val query = (parsed.webDomain ?: parsed.appPackage ?: "").lowercase()
                val matches = entries.filter { entry ->
                    entry.username.isNotBlank() || entry.password.isNotBlank()
                }.sortedByDescending { entry ->
                    val urlMatch = query.isNotBlank() &&
                        (entry.url.lowercase().contains(query) || entry.title.lowercase().contains(query))
                    if (urlMatch) 2 else if (entry.favorite) 1 else 0
                }.take(5)

                if (matches.isEmpty()) {
                    callback.onSuccess(null)
                    return@launch
                }

                val responseBuilder = FillResponse.Builder()
                matches.forEach { entry ->
                    val presentation = RemoteViews(packageName, android.R.layout.simple_list_item_1).apply {
                        setTextViewText(
                            android.R.id.text1,
                            "CyberVault • ${entry.title} (${entry.username.ifBlank { entry.category.shortLabel }})"
                        )
                    }
                    val datasetBuilder = Dataset.Builder()
                    parsed.usernameId?.let { uId ->
                        datasetBuilder.setValue(uId, AutofillValue.forText(entry.username), presentation)
                    }
                    parsed.passwordId?.let { pId ->
                        datasetBuilder.setValue(pId, AutofillValue.forText(entry.password), presentation)
                    }
                    responseBuilder.addDataset(datasetBuilder.build())
                }

                val saveIds = listOfNotNull(parsed.usernameId, parsed.passwordId).toTypedArray()
                if (saveIds.isNotEmpty()) {
                    responseBuilder.setSaveInfo(
                        SaveInfo.Builder(
                            SaveInfo.SAVE_DATA_TYPE_USERNAME or SaveInfo.SAVE_DATA_TYPE_PASSWORD,
                            saveIds
                        ).build()
                    )
                }
                callback.onSuccess(responseBuilder.build())
            } catch (_: Exception) {
                callback.onSuccess(null)
            }
        }
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        callback.onSuccess()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun traverseNode(node: AssistStructure.ViewNode, target: ParsedAutofillFields) {
        if (!node.webDomain.isNullOrBlank() && target.webDomain == null) {
            target.webDomain = node.webDomain
        }

        val autofillId = node.autofillId
        val hints = node.autofillHints?.map { it.lowercase() }.orEmpty()
        val idEntry = node.idEntry?.lowercase().orEmpty()
        val hintText = node.hint?.lowercase().orEmpty()
        val inputType = node.inputType
        val isPasswordType = (inputType and InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0 ||
            (inputType and InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD) != 0 ||
            (inputType and InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD) != 0

        if (autofillId != null) {
            when {
                hints.any { it.contains(View.AUTOFILL_HINT_PASSWORD) } ||
                    isPasswordType ||
                    idEntry.contains("password") ||
                    hintText.contains("password") -> {
                    if (target.passwordId == null) target.passwordId = autofillId
                }
                hints.any {
                    it.contains(View.AUTOFILL_HINT_USERNAME) || it.contains(View.AUTOFILL_HINT_EMAIL_ADDRESS)
                } || idEntry.contains("email") || idEntry.contains("user") ||
                    hintText.contains("email") || hintText.contains("username") -> {
                    if (target.usernameId == null) target.usernameId = autofillId
                }
            }
        }

        for (i in 0 until node.childCount) {
            traverseNode(node.getChildAt(i), target)
        }
    }
}
