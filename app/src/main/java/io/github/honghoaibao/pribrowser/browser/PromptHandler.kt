package io.github.honghoaibao.pribrowser.browser

import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.PromptDelegate

private typealias Response = GeckoResult<PromptDelegate.PromptResponse>

/** Hands the dialogs a page opens to the UI. Without this, even select menus do nothing. */
class PromptHandler(private val host: BrowserViewModel) : PromptDelegate {
    override fun onAlertPrompt(session: GeckoSession, prompt: PromptDelegate.AlertPrompt): Response =
        host.showPrompt(session, prompt)

    override fun onButtonPrompt(session: GeckoSession, prompt: PromptDelegate.ButtonPrompt): Response =
        host.showPrompt(session, prompt)

    override fun onTextPrompt(session: GeckoSession, prompt: PromptDelegate.TextPrompt): Response =
        host.showPrompt(session, prompt)

    override fun onChoicePrompt(session: GeckoSession, prompt: PromptDelegate.ChoicePrompt): Response =
        host.showPrompt(session, prompt)

    override fun onAuthPrompt(session: GeckoSession, prompt: PromptDelegate.AuthPrompt): Response =
        host.showPrompt(session, prompt)

    override fun onFilePrompt(session: GeckoSession, prompt: PromptDelegate.FilePrompt): Response =
        host.showPrompt(session, prompt)

    override fun onDateTimePrompt(session: GeckoSession, prompt: PromptDelegate.DateTimePrompt): Response =
        host.showPrompt(session, prompt)

    override fun onColorPrompt(session: GeckoSession, prompt: PromptDelegate.ColorPrompt): Response =
        host.showPrompt(session, prompt)

    override fun onBeforeUnloadPrompt(session: GeckoSession, prompt: PromptDelegate.BeforeUnloadPrompt): Response =
        host.showPrompt(session, prompt)

    override fun onRepostConfirmPrompt(session: GeckoSession, prompt: PromptDelegate.RepostConfirmPrompt): Response =
        host.showPrompt(session, prompt)

    // Popups without a user gesture are always blocked.
    override fun onPopupPrompt(session: GeckoSession, prompt: PromptDelegate.PopupPrompt): Response =
        GeckoResult.fromValue(prompt.confirm(AllowOrDeny.DENY))
}
