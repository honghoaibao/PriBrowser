package io.github.honghoaibao.pribrowser.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.honghoaibao.pribrowser.R
import io.github.honghoaibao.pribrowser.browser.ActivePrompt
import io.github.honghoaibao.pribrowser.browser.BrowserViewModel
import io.github.honghoaibao.pribrowser.browser.SitePermission
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoSession.PromptDelegate

/** Everything that waits for a user decision: page dialogs, permissions, downloads. */
@Composable
fun RequestDialogs(viewModel: BrowserViewModel) {
    AndroidPermissionLauncher(viewModel)
    FilePicker(viewModel)
    viewModel.prompt?.let { PromptDialog(viewModel, it) }

    viewModel.siteRequest?.let { request ->
        val what = stringResource(
            when (request.permission) {
                SitePermission.LOCATION -> R.string.permission_location
                SitePermission.CAMERA -> R.string.permission_camera
                SitePermission.MICROPHONE -> R.string.permission_microphone
                SitePermission.CAMERA_AND_MICROPHONE -> R.string.permission_camera_microphone
            },
        )
        ConfirmDialog(
            title = request.host,
            message = what,
            confirmLabel = stringResource(R.string.allow),
            onConfirm = { viewModel.answerSiteRequest(request, true) },
            onDismiss = { viewModel.answerSiteRequest(request, false) },
        )
    }

    viewModel.pendingDownload?.let { download ->
        ConfirmDialog(
            title = stringResource(R.string.download_title),
            message = download.fileName,
            confirmLabel = stringResource(R.string.download),
            onConfirm = viewModel::confirmDownload,
            onDismiss = viewModel::cancelDownload,
        )
    }

    viewModel.linkMenu?.let { LinkMenu(viewModel, it) }
}

@Composable
private fun AndroidPermissionLauncher(viewModel: BrowserViewModel) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results -> viewModel.answerAndroidRequest(results.values.any { it }) }
    val request = viewModel.androidRequest
    LaunchedEffect(request) {
        if (request != null) launcher.launch(request.permissions.toTypedArray())
    }
}

@Composable
private fun FilePicker(viewModel: BrowserViewModel) {
    val context = LocalContext.current

    fun answer(uris: List<Uri>) {
        val active = viewModel.prompt ?: return
        val prompt = active.prompt as? PromptDelegate.FilePrompt ?: return
        viewModel.answerPrompt(active) {
            when {
                uris.isEmpty() -> prompt.dismiss()
                prompt.type == PromptDelegate.FilePrompt.Type.MULTIPLE -> prompt.confirm(context, uris.toTypedArray())
                else -> prompt.confirm(context, uris.first())
            }
        }
    }

    val single = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        answer(listOfNotNull(uri))
    }
    val multiple = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        answer(uris)
    }

    val prompt = viewModel.prompt?.prompt as? PromptDelegate.FilePrompt
    LaunchedEffect(prompt) {
        if (prompt != null) {
            // Pages may list extensions (".pdf"), which the system picker cannot filter on.
            val requested = prompt.mimeTypes.orEmpty()
            val types = if (requested.isNotEmpty() && requested.all { '/' in it }) {
                requested.toList().toTypedArray()
            } else {
                arrayOf("*/*")
            }
            if (prompt.type == PromptDelegate.FilePrompt.Type.MULTIPLE) {
                multiple.launch(types)
            } else {
                single.launch(types)
            }
        }
    }
}

@Composable
private fun PromptDialog(viewModel: BrowserViewModel, active: ActivePrompt) {
    fun answer(response: () -> PromptDelegate.PromptResponse) = viewModel.answerPrompt(active, response)
    val dismiss = { answer { active.prompt.dismiss() } }
    val title = stringResource(R.string.page_dialog_title)
    val ok = stringResource(R.string.ok)

    when (val prompt = active.prompt) {
        is PromptDelegate.AlertPrompt ->
            ConfirmDialog(title, prompt.message.orEmpty(), ok, onConfirm = dismiss, onDismiss = dismiss)

        is PromptDelegate.ButtonPrompt -> ConfirmDialog(
            title = title,
            message = prompt.message.orEmpty(),
            confirmLabel = ok,
            onConfirm = { answer { prompt.confirm(PromptDelegate.ButtonPrompt.Type.POSITIVE) } },
            onDismiss = { answer { prompt.confirm(PromptDelegate.ButtonPrompt.Type.NEGATIVE) } },
        )

        is PromptDelegate.BeforeUnloadPrompt -> ConfirmDialog(
            title = title,
            message = stringResource(R.string.leave_page),
            confirmLabel = ok,
            onConfirm = { answer { prompt.confirm(AllowOrDeny.ALLOW) } },
            onDismiss = { answer { prompt.confirm(AllowOrDeny.DENY) } },
        )

        is PromptDelegate.RepostConfirmPrompt -> ConfirmDialog(
            title = title,
            message = stringResource(R.string.resubmit_form),
            confirmLabel = ok,
            onConfirm = { answer { prompt.confirm(AllowOrDeny.ALLOW) } },
            onDismiss = { answer { prompt.confirm(AllowOrDeny.DENY) } },
        )

        is PromptDelegate.TextPrompt -> InputDialog(
            message = prompt.message.orEmpty(),
            initialValue = prompt.defaultValue.orEmpty(),
            onConfirm = { answer { prompt.confirm(it) } },
            onDismiss = dismiss,
        )

        // Date, time and color inputs are typed in the format the page expects.
        is PromptDelegate.DateTimePrompt -> InputDialog(
            message = stringResource(R.string.enter_value),
            initialValue = prompt.defaultValue.orEmpty(),
            onConfirm = { answer { prompt.confirm(it) } },
            onDismiss = dismiss,
        )

        is PromptDelegate.ColorPrompt -> InputDialog(
            message = stringResource(R.string.enter_value),
            initialValue = prompt.defaultValue.orEmpty(),
            onConfirm = { answer { prompt.confirm(it) } },
            onDismiss = dismiss,
        )

        is PromptDelegate.AuthPrompt -> AuthDialog(prompt, ::answer, dismiss)

        is PromptDelegate.ChoicePrompt -> ChoiceDialog(prompt, ::answer, dismiss)

        // The system file picker handles this one.
        is PromptDelegate.FilePrompt -> Unit

        else -> LaunchedEffect(active) { dismiss() }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message, modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun InputDialog(
    message: String,
    initialValue: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember(message, initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.page_dialog_title)) },
        text = {
            Column {
                Text(message)
                TextField(value = value, onValueChange = { value = it })
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(value) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun AuthDialog(
    prompt: PromptDelegate.AuthPrompt,
    answer: (() -> PromptDelegate.PromptResponse) -> Unit,
    dismiss: () -> Unit,
) {
    val onlyPassword =
        prompt.authOptions.flags and PromptDelegate.AuthPrompt.AuthOptions.Flags.ONLY_PASSWORD != 0
    var username by remember(prompt) { mutableStateOf(prompt.authOptions.username.orEmpty()) }
    var password by remember(prompt) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.sign_in)) },
        text = {
            Column {
                Text(prompt.message.orEmpty())
                if (!onlyPassword) {
                    LabeledField(R.string.username, username, VisualTransformation.None) { username = it }
                }
                LabeledField(R.string.password, password, PasswordVisualTransformation()) { password = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    answer { if (onlyPassword) prompt.confirm(password) else prompt.confirm(username, password) }
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun LabeledField(
    label: Int,
    value: String,
    transformation: VisualTransformation,
    onChange: (String) -> Unit,
) {
    TextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        visualTransformation = transformation,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/** The web page's select menus. */
@Composable
private fun ChoiceDialog(
    prompt: PromptDelegate.ChoicePrompt,
    answer: (() -> PromptDelegate.PromptResponse) -> Unit,
    dismiss: () -> Unit,
) {
    val multiple = prompt.type == PromptDelegate.ChoicePrompt.Type.MULTIPLE
    // Option groups are shown as a header followed by their options.
    val rows = remember(prompt) { prompt.choices.flatMap { listOf(it) + it.items.orEmpty() } }
    var checked by remember(prompt) { mutableStateOf(rows.filter { it.selected }.map { it.id }.toSet()) }

    AlertDialog(
        onDismissRequest = dismiss,
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                rows.filterNot { it.separator }.forEach { choice ->
                    if (choice.items != null) {
                        Text(choice.label, style = MaterialTheme.typography.labelLarge)
                        return@forEach
                    }
                    val isChecked = choice.id in checked
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !choice.disabled) {
                                if (multiple) {
                                    checked = if (isChecked) checked - choice.id else checked + choice.id
                                } else {
                                    answer { prompt.confirm(choice.id) }
                                }
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (multiple) {
                            Checkbox(checked = isChecked, onCheckedChange = null)
                        } else {
                            RadioButton(selected = isChecked, onClick = null)
                        }
                        Text(choice.label, modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = {
            if (multiple) {
                TextButton(onClick = { answer { prompt.confirm(checked.toTypedArray()) } }) {
                    Text(stringResource(R.string.ok))
                }
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun LinkMenu(viewModel: BrowserViewModel, url: String) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = viewModel::closeLinkMenu,
        title = { Text(url, maxLines = 3) },
        text = {
            Column {
                TextButton(onClick = { viewModel.closeLinkMenu(); viewModel.newTab(viewModel.activeTab.isPrivate, url) }) {
                    Text(stringResource(R.string.open_in_new_tab))
                }
                TextButton(onClick = { viewModel.closeLinkMenu(); viewModel.newTab(true, url) }) {
                    Text(stringResource(R.string.open_in_private_tab))
                }
                TextButton(
                    onClick = {
                        context.getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(ClipData.newPlainText("url", url))
                        viewModel.closeLinkMenu()
                    },
                ) { Text(stringResource(R.string.copy_link)) }
            }
        },
        confirmButton = { TextButton(onClick = viewModel::closeLinkMenu) { Text(stringResource(R.string.cancel)) } },
    )
}
