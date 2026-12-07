package com.trkpo.taskmanager.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.trkpo.taskmanager.R
import com.trkpo.taskmanager.data.network.ApiHttpException
import com.trkpo.taskmanager.data.network.MissingCredentials

sealed interface UiError {
    enum class Local(@StringRes val resource: Int) : UiError {
        ActionFailed(R.string.action_failed),
        InvalidTitle(R.string.invalid_title),
        InvalidDescription(R.string.invalid_description),
        ChooseRecipient(R.string.choose_recipient),
        RequiredTeamFields(R.string.required_team_fields),
        AdminRequired(R.string.admin_required),
        SessionRequired(R.string.session_required)
    }
    data class Server(val status: Int, val message: String?) : UiError
}

fun Exception.toUiError(): UiError = when (this) {
    is ApiHttpException -> UiError.Server(status, serverMessage)
    is MissingCredentials -> if (admin) UiError.Local.AdminRequired else UiError.Local.SessionRequired
    else -> UiError.Local.ActionFailed
}

@Composable
fun UiError.text(): String = when (this) {
    is UiError.Local -> stringResource(resource)
    is UiError.Server -> if (message == null) stringResource(R.string.http_status, status)
        else stringResource(R.string.http_status_message, status, message)
}
