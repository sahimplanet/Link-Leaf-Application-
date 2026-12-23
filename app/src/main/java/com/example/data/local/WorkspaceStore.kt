package com.example.data.local

import android.content.Context
import com.example.data.LinkLeafUrls
import com.example.data.WorkspaceState
import com.example.data.defaultConnectorDefinitions
import com.example.data.remote.LinkLeafApiFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local JSON-backed persistence for the complete LinkLeaf studio workspace.
 * Zero demo data: starts completely clean until the user adds content or imports JSON.
 */
class WorkspaceStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val adapter = LinkLeafApiFactory.moshi.adapter(WorkspaceState::class.java)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<WorkspaceState> = _state.asStateFlow()

    private fun hydrateDefaults(parsed: WorkspaceState): WorkspaceState {
        // Ensure connector catalog always includes all 12 definitions without overwriting user edits
        val existingById = parsed.connectors.associateBy { it.id }
        val mergedConnectors = defaultConnectorDefinitions().map { def ->
            existingById[def.id] ?: def
        }
        val s = parsed.settings
        val hydratedSettings = s.copy(
            accountPortalUrl = s.accountPortalUrl.ifBlank { LinkLeafUrls.FORGOT_PASSWORD },
            changeUsernameUrl = s.changeUsernameUrl.ifBlank { LinkLeafUrls.CHANGE_USERNAME },
            changePhoneUrl = s.changePhoneUrl.ifBlank { LinkLeafUrls.CHANGE_PHONE },
            changeEmailUrl = s.changeEmailUrl.ifBlank { LinkLeafUrls.CHANGE_EMAIL },
            forgotPasswordUrl = s.forgotPasswordUrl.ifBlank { LinkLeafUrls.FORGOT_PASSWORD },
            dataUseUrl = s.dataUseUrl.ifBlank { LinkLeafUrls.DATA_USE },
            ageRequirementUrl = s.ageRequirementUrl.ifBlank { LinkLeafUrls.AGE_REQUIREMENT },
            privacyPolicyUrl = s.privacyPolicyUrl.ifBlank { LinkLeafUrls.PRIVACY_POLICY },
            termsUrl = s.termsUrl.ifBlank { LinkLeafUrls.TERMS_OF_SERVICE },
        )
        return parsed.copy(connectors = mergedConnectors, settings = hydratedSettings)
    }

    private fun load(): WorkspaceState {
        val raw = prefs.getString(KEY_WORKSPACE_JSON, null)
        if (raw.isNullOrBlank()) return WorkspaceState()
        return runCatching {
            val parsed = adapter.fromJson(raw) ?: WorkspaceState()
            hydrateDefaults(parsed)
        }.getOrDefault(WorkspaceState())
    }

    fun update(transform: (WorkspaceState) -> WorkspaceState): WorkspaceState {
        val next = transform(_state.value)
        _state.value = next
        save(next)
        return next
    }

    fun replace(next: WorkspaceState) {
        _state.value = next
        save(next)
    }

    fun clearAll(): WorkspaceState {
        val clean = WorkspaceState()
        _state.value = clean
        prefs.edit().remove(KEY_WORKSPACE_JSON).apply()
        return clean
    }

    fun exportJson(): String = adapter.indent("  ").toJson(_state.value)

    fun parseWorkspaceJson(raw: String): Result<WorkspaceState> = runCatching {
        val parsed = adapter.fromJson(raw.trim())
            ?: throw IllegalArgumentException("Invalid workspace JSON.")
        hydrateDefaults(parsed)
    }

    private fun save(state: WorkspaceState) {
        runCatching {
            prefs.edit().putString(KEY_WORKSPACE_JSON, adapter.toJson(state)).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "linkleaf_workspace_v1"
        private const val KEY_WORKSPACE_JSON = "workspace_json"
    }
}
