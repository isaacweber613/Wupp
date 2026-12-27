package com.wa.beastclient.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wa.beastclient.BuildConfig
import com.wa.beastclient.R
import com.wa.beastclient.core.calling.CallStateManager
import com.wa.beastclient.core.calling.FullScreenCallAccess
import com.wa.beastclient.core.links.WhatsAppLinks
import com.wa.beastclient.core.links.enabledLinkHostCount
import com.wa.beastclient.core.links.openLinkDefaultsSettings
import com.wa.beastclient.core.perf.DevicePerformance
import com.wa.beastclient.core.service.AutoReply
import com.wa.beastclient.core.service.AutoReplyConfig
import com.wa.beastclient.core.service.HiddenStatuses
import com.wa.beastclient.core.service.OnlineAlerts
import com.wa.beastclient.core.service.OnlineAlertsConfig
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.domain.appearance.AppIcon
import com.wa.beastclient.domain.appearance.AppIcons
import com.wa.beastclient.domain.appearance.HomeAppearanceConfig
import com.wa.beastclient.domain.appearance.HomeAppearanceManager
import com.wa.beastclient.domain.appearance.ModsConfig
import com.wa.beastclient.domain.appearance.ModsOptions
import com.wa.beastclient.ui.COMMUNITIES_TAB_ID
import com.wa.beastclient.ui.components.setNavTabVisible
import com.wa.beastclient.domain.appearance.StatusSpeeds
import com.wa.beastclient.domain.appearance.SavedLooks
import com.wa.beastclient.domain.contacts.DeviceContactFallbackResolver
import com.wa.beastclient.domain.security.AppLockManager
import com.wa.beastclient.domain.stealth.AntiCallMode
import com.wa.beastclient.domain.stealth.CallPipTapAction
import com.wa.beastclient.domain.stealth.GlobalStealthConfig
import com.wa.beastclient.domain.stealth.ReadPopupPosition
import com.wa.beastclient.domain.stealth.ReadPopupScope
import com.wa.beastclient.domain.stealth.STICKER_SIZE_DEFAULT_DP
import com.wa.beastclient.domain.stealth.STICKER_SIZE_MAX_DP
import com.wa.beastclient.domain.stealth.STICKER_SIZE_MIN_DP
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.beastclient.ui.MainViewModel
import com.wa.beastclient.ui.calling.CallingSetupDialog
import com.wa.beastclient.ui.components.AppLockConfigDialog
import com.wa.beastclient.ui.components.CompanionScopeInfoDialog
import com.wa.beastclient.ui.components.DiagnosticsLogsDialog
import com.wa.beastclient.ui.components.EmojiStyleDialog
import com.wa.beastclient.ui.components.ExperimentalFeatureDialog
import com.wa.beastclient.ui.components.ExperimentalFeatures
import com.wa.beastclient.ui.components.GitHubFeedbackType
import com.wa.beastclient.ui.components.GalleryVisibilityContactsDialog
import com.wa.beastclient.ui.components.HomeAppearanceSheet
import com.wa.beastclient.ui.components.HomeWallpaperDialog
import com.wa.beastclient.ui.components.ReactionEmojiCustomizerDialog
import com.wa.beastclient.ui.components.ReceiptGlyph
import com.wa.beastclient.ui.components.ReceiptLevel
import com.wa.beastclient.ui.components.SettingsBackupDialog
import com.wa.beastclient.ui.components.SettingsBackupMode
import com.wa.beastclient.ui.components.StyleStudioSection
import com.wa.beastclient.ui.components.styledBubbleShape
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.LocalWuppBubbleStyle
import com.wa.beastclient.ui.theme.LocalWuppTickStyle
import com.wa.beastclient.ui.theme.WuppClockFormat
import com.wa.beastclient.ui.theme.WuppThemeMode
import com.wa.beastclient.ui.theme.tealBarColor
import kotlin.math.roundToInt

/** Every page of the Mods hub and the page its back arrow returns to. */
private enum class ModsPage(@StringRes val title: Int, val parent: ModsPage? = null) {
    HUB(R.string.mods_title),
    PRIVACY(R.string.mods_privacy_security, HUB),
    THEMES(R.string.mods_themes, HUB),
    UNIVERSAL(R.string.mods_universal, HUB),
    STYLES(R.string.mods_styles, UNIVERSAL),
    HOME(R.string.mods_home_screen, HUB),
    HOME_HEADER(R.string.mods_header, HOME),
    HOME_ROWS(R.string.mods_rows, HOME),
    CHAT(R.string.mods_chat_screen, HUB),
    CHAT_BAR(R.string.mods_action_bar, CHAT),
    CHAT_BUBBLES(R.string.mods_bubbles_ticks, CHAT),
    CHAT_ENTRY(R.string.mods_entry, CHAT),
    CALLS(R.string.nav_calls, HUB),
    STATUS(R.string.mods_tab_status, HUB),
    SAVED(R.string.mods_saved_media, HUB),
    NOTIFY(R.string.first_install_setup_notifications, HUB),
    AUTO_REPLY(R.string.mods_auto_reply, HUB),
    ONLINE(R.string.mods_online_popup, HUB),
    HELP(R.string.mods_updates_help, HUB),
    ABOUT(R.string.mods_about, HUB)
}

private enum class ModsDialog {
    APP_LOCK, EMOJI, BACKUP, RESTORE, REACTIONS, HOME_LAYOUT, CALLS, NAME, RESET,
    CALL_SETUP, STATUS_KEEP, STATUS_SPEEDS, READ_SCOPE, READ_POSITION, HIDE_BANNER, HOME_WALLPAPER, HIDE_MEDIA,
    CHAT_BACKUP, CHAT_RESTORE, SAVE_LOOK, ONLINE_PEOPLE, REPLY_TEXT, LOGS, LIMITS, RECORDING, VIEW_ONCE_TRY, VIEW_ONCE_ON, VIEW_ONCE_OFF,
    APP_ICON, HIDDEN_STATUSES
}

/** Screens the Mods pages open that live on Home. */
internal class ModsLinks(
    val allThemes: () -> Unit,
    val history: () -> Unit,
    val vault: () -> Unit,
    val stickers: () -> Unit,
    val editTabs: () -> Unit,
    val multiSend: () -> Unit,
    val scheduled: () -> Unit,
    val feedback: (GitHubFeedbackType) -> Unit
)

/** Page colors: grey page, white cards by day; near-black page, dark grey cards by night. */
private data class HubColors(val page: Color, val card: Color, val border: Color, val teal: Color)

@Composable
private fun hubColors(): HubColors =
    if (LocalWaColors.current.isDark) {
        HubColors(Color(0xFF080808), Color(0xFF252525), Color.Transparent, Color(0xFF00A884))
    } else {
        HubColors(Color(0xFFF2F2F2), Color.White, Color(0xFFDDDDDD), Color(0xFF00A884))
    }

/**
 * One place for the look and privacy options, laid out like the settings hub of the classic mods:
 * a grey page, white cards, and a live preview on top of the pages that change how things look.
 */
@Composable
internal fun ModsScreen(
    viewModel: MainViewModel,
    ownName: String,
    links: ModsLinks,
    onClose: () -> Unit
) {
    val hub = hubColors()
    val context = LocalContext.current
    val stealth by viewModel.stealthConfig.collectAsStateWithLifecycle()
    val appLock by viewModel.appLockConfig.collectAsStateWithLifecycle()
    val bridge by viewModel.bridgeStatus.collectAsStateWithLifecycle()
    val mods by ModsOptions.config.collectAsStateWithLifecycle()
    val home by HomeAppearanceManager.config.collectAsStateWithLifecycle()
    val chats by viewModel.allChats.collectAsStateWithLifecycle()
    remember { AutoReply.init(context); OnlineAlerts.init(context) }
    val autoReply by AutoReply.config.collectAsStateWithLifecycle()
    val online by OnlineAlerts.config.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(ModsPage.HUB) }
    var dialog by remember { mutableStateOf<ModsDialog?>(null) }
    val back = { page.parent?.let { page = it } ?: onClose() }
    BackHandler(onBack = back)
    val setStealth: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit = { viewModel.updateGlobalStealth(it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            // Taps on empty space stay here instead of reaching the chats behind.
            .pointerInput(Unit) { detectTapGestures { } }
            .background(hub.page)
            .statusBarsPadding()
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.full_screen_status_viewer_back),
                    tint = LocalWaColors.current.textPrimary
                )
            }
            Text(stringResource(page.title), color = LocalWaColors.current.textPrimary, fontSize = 20.sp, modifier = Modifier.padding(start = 12.dp))
        }
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = if (targetState.parent == initialState) 1 else -1
                slideInHorizontally { it * forward } togetherWith slideOutHorizontally { -it * forward / 3 }
            },
            label = "mods_page",
            modifier = Modifier.weight(1f)
        ) { shown ->
            Column(modifier = Modifier.fillMaxSize()) {
                when (shown) {
                    ModsPage.HOME_HEADER -> HeaderPreview(mods, stealth, home, ownName)
                    ModsPage.HOME_ROWS -> RowPreview(home)
                    ModsPage.CHAT_BAR -> ChatBarPreview(mods, stealth)
                    ModsPage.CHAT_BUBBLES -> BubblesPreview(stealth)
                    else -> Unit
                }
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (shown) {
                        ModsPage.HUB -> HubPage(links,
                            open = { page = it },
                            onShare = {
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(android.content.Intent.EXTRA_TEXT, "https://github.com/${BuildConfig.GITHUB_REPO}/releases/latest")
                                context.startActivity(android.content.Intent.createChooser(send, null))
                            }
                        )
                        ModsPage.PRIVACY -> PrivacyPage(mods, stealth, setStealth, appLock.allowScreenshots, bridge.isAndroidCompanion, viewModel::setOfflineMode) { dialog = it }
                        ModsPage.CALLS -> CallsPage(stealth, setStealth, viewModel) { dialog = it }
                        ModsPage.STATUS -> StatusPage(mods, stealth, setStealth) { dialog = it }
                        ModsPage.SAVED -> SavedPage(stealth, setStealth, links) { dialog = it }
                        ModsPage.NOTIFY -> NotifyPage(stealth, setStealth) { dialog = it }
                        ModsPage.AUTO_REPLY -> AutoReplyPage(autoReply) { dialog = it }
                        ModsPage.ONLINE -> OnlinePage(online, stealth.ghostPresence) { dialog = it }
                        ModsPage.HELP -> HelpPage(viewModel, links) { dialog = it }
                        ModsPage.THEMES -> ThemesPage(stealth, viewModel::setThemeMode, links.allThemes) { dialog = it }
                        ModsPage.UNIVERSAL -> UniversalPage(stealth, setStealth, viewModel) { page = it }
                        ModsPage.STYLES -> StylesPage(stealth, viewModel) { dialog = it }
                        ModsPage.HOME -> HomePage(mods, stealth, home, setStealth, links.editTabs, { page = it }) { dialog = it }
                        ModsPage.HOME_HEADER -> HomeHeaderPage(mods, stealth, setStealth) { dialog = it }
                        ModsPage.HOME_ROWS -> HomeRowsPage(home)
                        ModsPage.CHAT -> ChatPage(stealth, setStealth, { page = it }) { dialog = it }
                        ModsPage.CHAT_BAR -> ChatBarPage(mods, stealth, setStealth)
                        ModsPage.CHAT_BUBBLES -> BubblesPage(stealth, viewModel)
                        ModsPage.CHAT_ENTRY -> EntryPage(stealth, setStealth)
                        ModsPage.ABOUT -> AboutPage()
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    val close = { dialog = null }
    when (dialog) {
        ModsDialog.APP_LOCK -> AppLockConfigDialog(config = appLock, onDismiss = close)
        ModsDialog.EMOJI -> EmojiStyleDialog(
            selectedKey = stealth.emojiStyle,
            onSelect = { key -> setStealth { it.copy(emojiStyle = key) } },
            onDismiss = close
        )
        ModsDialog.BACKUP, ModsDialog.RESTORE -> SettingsBackupDialog(
            mode = if (dialog == ModsDialog.BACKUP) SettingsBackupMode.BACKUP else SettingsBackupMode.RESTORE,
            ownJid = bridge.ownJid,
            onDismiss = close,
            onLanguageChanged = {
                close()
                (context as? android.app.Activity)?.recreate()
            }
        )
        ModsDialog.CHAT_BACKUP, ModsDialog.CHAT_RESTORE -> com.wa.beastclient.ui.components.ChatBackupDialog(
            restore = dialog == ModsDialog.CHAT_RESTORE,
            ownJid = bridge.ownJid,
            onDismiss = close
        )
        ModsDialog.REACTIONS -> ReactionEmojiCustomizerDialog(
            currentEmojis = stealth.quickReactionEmojis,
            onSave = { viewModel.setQuickReactionEmojis(it) },
            onReset = { viewModel.resetQuickReactionEmojis() },
            onDismiss = close
        )
        ModsDialog.HOME_LAYOUT -> HomeAppearanceSheet(onDismiss = close)
        ModsDialog.CALLS -> ChoiceDialog(
            title = stringResource(R.string.mods_who_can_call),
            options = AntiCallMode.entries.map { it to stringResource(it.titleRes) },
            selected = stealth.antiCallMode,
            onSelect = { mode ->
                viewModel.setAntiCallMode(mode)
                close()
            },
            onDismiss = close
        )
        ModsDialog.NAME -> NameDialog(mods.headerName, ownName, close) { name ->
            ModsOptions.update { it.copy(headerName = name, ownNameInHeader = true) }
            close()
        }
        ModsDialog.SAVE_LOOK -> NameDialog("", "", close, R.string.look_save) { name ->
            SavedLooks.saveCurrent(name)
            close()
        }
        ModsDialog.RESET -> AlertDialog(
            onDismissRequest = close,
            containerColor = LocalWaColors.current.elevatedBar,
            title = { Text(stringResource(R.string.mods_reset_look), color = LocalWaColors.current.textPrimary) },
            text = { Text(stringResource(R.string.mods_reset_look_sub), color = LocalWaColors.current.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    ModsOptions.update { ModsConfig() }
                    HomeAppearanceManager.resetCurrentLayout()
                    viewModel.setCustomBubbleColors(0L, 0L)
                    close()
                }) { Text(stringResource(R.string.common_reset), color = LocalWaColors.current.antiDeleteRed) }
            },
            dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.common_cancel), color = LocalWaColors.current.textSecondary) } }
        )
        ModsDialog.CALL_SETUP -> CallingSetupDialog(ownJid = bridge.ownJid, stealth = stealth, onDismiss = close)
        ModsDialog.STATUS_KEEP -> SettingsChoiceDialog(
            title = stringResource(R.string.settings_status_keep_title),
            options = StealthMatrixManager.STATUS_KEEP_HOURS_OPTIONS.map { it to statusKeepLabel(it) },
            selected = stealth.statusKeepHours,
            onSelect = { hours -> setStealth { it.copy(statusKeepHours = hours) } },
            onDismiss = close
        )
        ModsDialog.STATUS_SPEEDS -> SpeedsDialog(
            picked = mods.statusSpeeds,
            onToggle = { speed -> ModsOptions.update { it.copy(statusSpeeds = StatusSpeeds.toggle(speed, it.statusSpeeds)) } },
            onDismiss = close
        )
        ModsDialog.READ_SCOPE -> SettingsChoiceDialog(
            title = stringResource(R.string.settings_read_popup_title),
            options = ReadPopupScope.entries.map { it to it.title },
            selected = stealth.readPopupScope,
            onSelect = { scope -> setStealth { it.copy(readPopupScope = scope) } },
            onDismiss = close
        )
        ModsDialog.READ_POSITION -> SettingsChoiceDialog(
            title = stringResource(R.string.settings_read_popup_position_title),
            options = ReadPopupPosition.entries.map { it to it.title },
            selected = stealth.readPopupPosition,
            onSelect = { position -> setStealth { it.copy(readPopupPosition = position) } },
            onDismiss = close
        )
        ModsDialog.HIDE_BANNER -> MessageDialog(
            title = stringResource(R.string.ui_home_hide_constant_banner),
            text = stringResource(R.string.ui_home_on_the_next_screen_1) + "\n" + stringResource(R.string.ui_home_switch_show_notifications_off_at),
            confirm = stringResource(R.string.ui_home_open_setting),
            onConfirm = { WaRealtimeService.openNotificationChannelSettings(context = context, channelId = WaRealtimeService.CHANNEL_ID) },
            onDismiss = close
        )
        ModsDialog.HOME_WALLPAPER -> HomeWallpaperDialog(
            currentUri = stealth.homeWallpaperUri,
            dim = stealth.homeWallpaperDim,
            blurDp = stealth.homeWallpaperBlur,
            onPick = { viewModel.importHomeWallpaperFromUri(it) },
            onRemove = { viewModel.clearHomeWallpaper() },
            onDimChange = { viewModel.setHomeWallpaperDim(it) },
            onBlurChange = { viewModel.setHomeWallpaperBlur(it) },
            onDismiss = close
        )
        ModsDialog.HIDE_MEDIA -> GalleryVisibilityContactsDialog(
            chats = chats,
            hiddenJids = stealth.hiddenGalleryJids,
            onToggleHideContact = { jid, hide -> viewModel.setChatMediaVisibility(jid, if (hide) false else null) },
            onDismiss = close
        )
        ModsDialog.ONLINE_PEOPLE -> PeoplePickDialog(
            title = stringResource(R.string.mods_online_people),
            chats = chats,
            picked = online.people,
            onToggle = { jid -> OnlineAlerts.toggle(jid) },
            onDismiss = close
        )
        ModsDialog.REPLY_TEXT -> TextDialog(stringResource(R.string.mods_auto_reply_text), autoReply.text, close) { text ->
            AutoReply.update { it.copy(text = text) }
            close()
        }
        ModsDialog.APP_ICON -> AppIconDialog(onDismiss = close)
        ModsDialog.HIDDEN_STATUSES -> HiddenStatusesDialog(onDismiss = close)
        ModsDialog.LOGS -> DiagnosticsLogsDialog(onDismiss = close)
        ModsDialog.LIMITS -> CompanionScopeInfoDialog(onDismiss = close)
        ModsDialog.RECORDING -> ExperimentalFeatureDialog(
            featureName = stringResource(R.string.home_auto_record_in_app_calls),
            onContinue = {
                ExperimentalFeatures.markSeen(context, ExperimentalFeatures.CALL_RECORDING)
                viewModel.setAutoRecordCalls(true)
                close()
            },
            onCancel = close
        )
        ModsDialog.VIEW_ONCE_TRY -> ExperimentalFeatureDialog(
            featureName = stringResource(R.string.home_view_once_media),
            onContinue = {
                ExperimentalFeatures.markSeen(context, ExperimentalFeatures.VIEW_ONCE_LINKING)
                dialog = ModsDialog.VIEW_ONCE_ON
            },
            onCancel = close
        )
        ModsDialog.VIEW_ONCE_ON -> MessageDialog(
            title = stringResource(R.string.home_enable_view_once_media),
            text = stringResource(R.string.home_to_receive_and_save_view_once) + stringResource(R.string.home_wupp_will_sign_out_this_session_2) +
                stringResource(R.string.home_re_linking_uses_qr_code_only) + stringResource(R.string.home_your_local_chats_and_saved_media) +
                stringResource(R.string.home_experimental_linking_as_android_can_carry),
            confirm = stringResource(R.string.home_re_link_as_android),
            onConfirm = { viewModel.relinkForViewOnceMode(true) },
            onDismiss = close
        )
        ModsDialog.VIEW_ONCE_OFF -> MessageDialog(
            title = stringResource(R.string.home_turn_off_view_once_media),
            text = stringResource(R.string.home_turning_off_view_once_media_switches) +
                stringResource(R.string.home_wupp_will_sign_out_this_session) + stringResource(R.string.home_both_qr_code_and_phone_number),
            confirm = stringResource(R.string.home_re_link_as_standard),
            onConfirm = { viewModel.relinkForViewOnceMode(false) },
            onDismiss = close
        )
        null -> Unit
    }
}

// ---- Pages ----

@Composable
private fun HubPage(links: ModsLinks, open: (ModsPage) -> Unit, onShare: () -> Unit) {
    Card {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { open(ModsPage.ABOUT) }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(painterResource(R.drawable.wupp_logo), contentDescription = null, modifier = Modifier.size(64.dp).clip(CircleShape))
            Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(stringResource(R.string.app_name), color = LocalWaColors.current.textPrimary, fontSize = 20.sp)
                Text(stringResource(R.string.mods_version, BuildConfig.VERSION_NAME), color = LocalWaColors.current.textSecondary, fontSize = 13.sp)
            }
            Chevron()
        }
    }
    Card {
        HubRow(Icons.Rounded.Security, Color(0xFF29B6F6), ModsPage.PRIVACY.title) { open(ModsPage.PRIVACY) }
        HubDivider()
        HubRow(Icons.Rounded.Palette, Color(0xFFAB47BC), ModsPage.THEMES.title) { open(ModsPage.THEMES) }
        HubDivider()
        HubRow(Icons.Rounded.Tune, Color(0xFF5C6BC0), ModsPage.UNIVERSAL.title) { open(ModsPage.UNIVERSAL) }
    }
    Card {
        HubRow(Icons.Rounded.Home, Color(0xFF4DB6AC), ModsPage.HOME.title) { open(ModsPage.HOME) }
        HubDivider()
        HubRow(Icons.Rounded.Forum, Color(0xFF81C784), ModsPage.CHAT.title) { open(ModsPage.CHAT) }
        HubDivider()
        HubRow(Icons.Rounded.DonutLarge, Color(0xFF26A69A), ModsPage.STATUS.title) { open(ModsPage.STATUS) }
        HubDivider()
        HubRow(Icons.Rounded.Call, Color(0xFF66BB6A), ModsPage.CALLS.title) { open(ModsPage.CALLS) }
        HubDivider()
        HubRow(Icons.Rounded.Notifications, Color(0xFFFFB74D), ModsPage.NOTIFY.title) { open(ModsPage.NOTIFY) }
    }
    Card {
        HubRow(Icons.AutoMirrored.Rounded.Reply, Color(0xFF42A5F5), ModsPage.AUTO_REPLY.title) { open(ModsPage.AUTO_REPLY) }
        HubDivider()
        HubRow(Icons.Rounded.PersonSearch, Color(0xFFEC407A), ModsPage.ONLINE.title) { open(ModsPage.ONLINE) }
        HubDivider()
        HubRow(Icons.Rounded.Schedule, Color(0xFF7E57C2), R.string.ui_chat_scheduled_messages, links.scheduled)
        HubDivider()
        HubRow(Icons.Rounded.Groups, Color(0xFFFF8A65), R.string.multi_send_title, links.multiSend)
        HubDivider()
        HubRow(Icons.Rounded.Inventory2, Color(0xFF8D6E63), ModsPage.SAVED.title) { open(ModsPage.SAVED) }
    }
    Card {
        HubRow(Icons.Rounded.Update, Color(0xFFE57373), ModsPage.HELP.title) { open(ModsPage.HELP) }
        HubDivider()
        HubRow(Icons.Outlined.Info, Color(0xFFBA68C8), ModsPage.ABOUT.title) { open(ModsPage.ABOUT) }
        HubDivider()
        HubRow(Icons.Rounded.Share, Color(0xFF2979FF), R.string.mods_share, onShare)
    }
}

@Composable
private fun PrivacyPage(
    mods: ModsConfig,
    s: GlobalStealthConfig,
    set: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit,
    screenshots: Boolean,
    viewOnceOn: Boolean,
    setOffline: (Boolean) -> Unit,
    show: (ModsDialog) -> Unit
) {
    val context = LocalContext.current
    Card {
        CardTitle(R.string.mods_privacy)
        SwitchRow(R.string.mods_freeze_last_seen, R.string.mods_freeze_last_seen_sub, s.ghostPresence) { on -> set { it.copy(ghostPresence = on) } }
        RowDivider()
        SwitchRow(R.string.mods_disable_forwarded, R.string.mods_disable_forwarded_sub, s.hideForwardedFlag) { on -> set { it.copy(hideForwardedFlag = on) } }
        RowDivider()
        SwitchRow(R.string.mods_airplane_mode, R.string.mods_show_airplane_sub, s.offlineMode, setOffline)
        RowDivider()
        SwitchRow(R.string.mods_two_profiles, R.string.mods_two_profiles_sub, s.ghostProfilesEnabled) { on -> set { it.copy(ghostProfilesEnabled = on) } }
        if (s.ghostPresence) {
            RowDivider()
            SwitchRow(R.string.mods_ask_before_send, R.string.mods_ask_before_send_sub, s.ghostOutboundGuardPrompt) { on -> set { it.copy(ghostOutboundGuardPrompt = on) } }
        }
        GroupTitle(R.string.nav_chats)
        SwitchRow(R.string.mods_anti_delete, R.string.mods_anti_delete_sub, s.antiDeleteEnabled) { on -> set { it.copy(antiDeleteEnabled = on) } }
        RowDivider()
        SwitchRow(R.string.mods_keep_disappearing, R.string.mods_keep_disappearing_sub, s.disappearingImmunity) { on -> set { it.copy(disappearingImmunity = on) } }
        // Test builds only; a release shows it just to switch back.
        if (WaRealtimeService.shouldShowViewOnceModeToggle(WaRealtimeService.isAndroidCompanionModeAvailable, viewOnceOn)) {
            RowDivider()
            SwitchRow(R.string.home_view_once_media, null, viewOnceOn) { on ->
                show(
                    when {
                        !on -> ModsDialog.VIEW_ONCE_OFF
                        ExperimentalFeatures.hasSeen(context, ExperimentalFeatures.VIEW_ONCE_LINKING) -> ModsDialog.VIEW_ONCE_ON
                        else -> ModsDialog.VIEW_ONCE_TRY
                    }
                )
            }
        }
        RowDivider()
        SwitchRow(R.string.mods_blue_after_reply, R.string.mods_blue_after_reply_sub, s.blueTicksAfterReply) { on -> set { it.copy(blueTicksAfterReply = on) } }
        RowDivider()
        SwitchRow(R.string.mods_hide_blue_ticks, R.string.mods_hide_blue_ticks_sub, s.hideReadReceipts) { on -> set { it.copy(hideReadReceipts = on) } }
        RowDivider()
        SwitchRow(R.string.mods_hide_blue_mic, R.string.mods_hide_blue_mic_sub, s.hidePlayedReceipts) { on -> set { it.copy(hidePlayedReceipts = on) } }
        RowDivider()
        SwitchRow(R.string.mods_hide_their_reads, R.string.mods_hide_their_reads_sub, mods.hideIncomingReads) { on -> ModsOptions.update { it.copy(hideIncomingReads = on) } }
        RowDivider()
        SwitchRow(R.string.mods_hide_typing, R.string.mods_hide_typing_sub, s.hideTypingRecording) { on -> set { it.copy(hideTypingRecording = on) } }
        GroupTitle(R.string.mods_security)
        ValueRow(R.string.mods_app_lock, stringResource(R.string.mods_app_lock_sub)) { show(ModsDialog.APP_LOCK) }
        RowDivider()
        SwitchRow(R.string.settings_allow_screenshots_title, null, screenshots) { AppLockManager.setAllowScreenshots(it) }
    }
}

@Composable
private fun CallsPage(
    s: GlobalStealthConfig,
    set: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit,
    viewModel: MainViewModel,
    show: (ModsDialog) -> Unit
) {
    val context = LocalContext.current
    Card {
        ValueRow(R.string.mods_who_can_call, stringResource(s.antiCallMode.titleRes)) { show(ModsDialog.CALLS) }
        RowDivider()
        ValueRow(R.string.mods_call_setup, s.callBackendMode.title) { show(ModsDialog.CALL_SETUP) }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val allowed = onEachReturn { FullScreenCallAccess.isAllowed(context) }
            RowDivider()
            ValueRow(R.string.call_full_screen_title, stringResource(if (allowed) R.string.call_full_screen_on else R.string.call_full_screen_off)) {
                FullScreenCallAccess.openSettings(context)
            }
        }
        RowDivider()
        SwitchRow(R.string.mods_official_rings, R.string.mods_official_rings_sub, s.suppressIncomingRingWhenOfficialInstalled) { on ->
            set {
                it.copy(
                    suppressIncomingRingWhenOfficialInstalled = on,
                    officialCallMuteConfirmed = if (on) false else it.officialCallMuteConfirmed
                )
            }
            CallStateManager.onConfigChanged(StealthMatrixManager.config.value)
        }
        RowDivider()
        ValueRow(R.string.mods_small_video_tap, s.callPipTapAction.title) {
            set {
                it.copy(
                    callPipTapAction = if (it.callPipTapAction == CallPipTapAction.SWAP_LAYOUT) CallPipTapAction.FLIP_CAMERA else CallPipTapAction.SWAP_LAYOUT
                )
            }
        }
        RowDivider()
        SwitchRow(R.string.mods_record_calls, R.string.mods_record_calls_sub, s.autoRecordCalls) { on ->
            if (on && !ExperimentalFeatures.hasSeen(context, ExperimentalFeatures.CALL_RECORDING)) show(ModsDialog.RECORDING)
            else viewModel.setAutoRecordCalls(on)
        }
    }
}

@Composable
private fun StatusPage(mods: ModsConfig, s: GlobalStealthConfig, set: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit, show: (ModsDialog) -> Unit) {
    Card {
        SwitchRow(R.string.mods_status_cards, R.string.mods_status_cards_sub, !s.statusVerticalLayout) { on -> set { it.copy(statusVerticalLayout = !on) } }
        RowDivider()
        SwitchRow(R.string.mods_show_channels, R.string.mods_show_channels_sub, !s.hideChannels) { on ->
            set { it.copy(hideChannels = !on, separateChannelsTab = it.separateChannelsTab && on) }
        }
        if (!s.hideChannels) {
            RowDivider()
            SwitchRow(R.string.settings_look_separate_channels_title, null, s.separateChannelsTab) { on -> set { it.copy(separateChannelsTab = on) } }
        }
        RowDivider()
        SwitchRow(R.string.settings_status_auto_advance_title, null, s.statusAutoAdvance) { on -> set { it.copy(statusAutoAdvance = on) } }
        RowDivider()
        ValueRow(R.string.mods_status_speeds, mods.statusSpeeds.joinToString(", ") { StatusSpeeds.label(it) }) { show(ModsDialog.STATUS_SPEEDS) }
        RowDivider()
        ValueRow(R.string.settings_status_keep_title, statusKeepLabel(s.statusKeepHours)) { show(ModsDialog.STATUS_KEEP) }
        RowDivider()
        val context = LocalContext.current
        remember { HiddenStatuses.ensureLoaded(context) }
        val hidden by HiddenStatuses.people.collectAsStateWithLifecycle()
        ValueRow(
            R.string.mods_hidden_statuses,
            if (hidden.isEmpty()) stringResource(R.string.mods_hidden_statuses_how) else hidden.size.toString()
        ) { if (hidden.isNotEmpty()) show(ModsDialog.HIDDEN_STATUSES) }
    }
}

@Composable
private fun SavedPage(
    s: GlobalStealthConfig,
    set: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit,
    links: ModsLinks,
    show: (ModsDialog) -> Unit
) {
    Card {
        NavRow(R.string.home_deleted_amp_edited_message_history, links.history)
        RowDivider()
        NavRow(R.string.home_media_vault_amp_call_recordings, links.vault)
        RowDivider()
        NavRow(R.string.ui_sticker_studio_sticker_studio, links.stickers)
    }
    Card {
        ValueRow(R.string.chat_backup_title, stringResource(R.string.chat_backup_row_sub)) { show(ModsDialog.CHAT_BACKUP) }
        RowDivider()
        ValueRow(R.string.chat_restore_title, stringResource(R.string.chat_restore_row_sub)) { show(ModsDialog.CHAT_RESTORE) }
    }
    Card {
        SwitchRow(R.string.settings_in_app_camera_title, R.string.mods_camera_sub, s.useInAppCamera) { on -> set { it.copy(useInAppCamera = on) } }
        if (s.mediaVisibilityInGallery) {
            RowDivider()
            ValueRow(R.string.home_hide_contact_media_from_gallery, s.hiddenGalleryJids.size.toString()) { show(ModsDialog.HIDE_MEDIA) }
        }
    }
}

@Composable
private fun NotifyPage(s: GlobalStealthConfig, set: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit, show: (ModsDialog) -> Unit) {
    val context = LocalContext.current
    val bannerHidden = onEachReturn { WaRealtimeService.isRealtimeStatusNotificationHidden(context) }
    val batteryFree = onEachReturn { WaRealtimeService.isIgnoringBatteryOptimizations(context) }
    Card {
        ValueRow(R.string.settings_read_popup_title, s.readPopupScope.title) { show(ModsDialog.READ_SCOPE) }
        if (s.readPopupScope != ReadPopupScope.OFF) {
            RowDivider()
            ValueRow(R.string.settings_read_popup_position_title, s.readPopupPosition.title) { show(ModsDialog.READ_POSITION) }
        }
        RowDivider()
        SwitchRow(R.string.settings_notify_group_bundle_title, null, s.groupMessageNotifications) { on -> set { it.copy(groupMessageNotifications = on) } }
    }
    Card {
        SwitchRow(R.string.mods_hide_banner, R.string.mods_hide_banner_sub, bannerHidden) { hide ->
            if (hide) show(ModsDialog.HIDE_BANNER)
            else WaRealtimeService.openNotificationChannelSettings(context = context, channelId = WaRealtimeService.CHANNEL_ID)
        }
        RowDivider()
        SwitchRow(R.string.mods_battery, R.string.mods_battery_sub, batteryFree) { WaRealtimeService.openBatteryOptimizationSettings(context) }
    }
}

@Composable
private fun AutoReplyPage(c: AutoReplyConfig, show: (ModsDialog) -> Unit) {
    Card {
        SwitchRow(R.string.mods_auto_reply, R.string.mods_auto_reply_sub, c.enabled) { on ->
            if (on && c.text.isBlank()) show(ModsDialog.REPLY_TEXT) else AutoReply.setEnabled(on)
        }
        RowDivider()
        ValueRow(R.string.mods_auto_reply_text, c.text.ifBlank { stringResource(R.string.mods_auto_reply_empty) }) { show(ModsDialog.REPLY_TEXT) }
        RowDivider()
        SwitchRow(R.string.mods_auto_reply_unsaved, null, c.includeUnsaved) { on -> AutoReply.update { it.copy(includeUnsaved = on) } }
    }
}

@Composable
private fun OnlinePage(c: OnlineAlertsConfig, lastSeenFrozen: Boolean, show: (ModsDialog) -> Unit) {
    Card {
        SwitchRow(R.string.mods_online_popup, R.string.mods_online_popup_sub, c.enabled) { on ->
            OnlineAlerts.setEnabled(on)
            if (on && c.people.isEmpty()) show(ModsDialog.ONLINE_PEOPLE)
        }
        RowDivider()
        ValueRow(R.string.mods_online_people, c.people.size.toString()) { show(ModsDialog.ONLINE_PEOPLE) }
    }
    if (c.enabled && lastSeenFrozen) Note(R.string.mods_online_needs_last_seen)
}

@Composable
private fun HelpPage(viewModel: MainViewModel, links: ModsLinks, show: (ModsDialog) -> Unit) {
    val context = LocalContext.current
    val early by viewModel.includePreReleases.collectAsStateWithLifecycle()
    val linkCount = onEachReturn { enabledLinkHostCount(context) }
    Card {
        ValueRow(R.string.home_check_for_updates, stringResource(R.string.mods_version, BuildConfig.VERSION_NAME)) { viewModel.checkForUpdates(silent = false) }
        RowDivider()
        SwitchRow(R.string.home_receive_pre_release_updates, null, early) { viewModel.setIncludePreReleases(it) }
    }
    Card {
        ValueRow(
            R.string.links_settings_title,
            when {
                linkCount < 0 -> stringResource(R.string.links_settings_subtitle)
                linkCount == 0 -> stringResource(R.string.links_settings_off)
                linkCount < WhatsAppLinks.HOSTS.size -> stringResource(R.string.links_settings_partial, linkCount, WhatsAppLinks.HOSTS.size)
                else -> stringResource(R.string.links_settings_on)
            }
        ) { openLinkDefaultsSettings(context) }
        RowDivider()
        NavRow(R.string.settings_account_limits_title) { show(ModsDialog.LIMITS) }
    }
    Card {
        NavRow(R.string.home_report_a_bug_issue) { links.feedback(GitHubFeedbackType.BUG) }
        RowDivider()
        NavRow(R.string.home_request_a_feature) { links.feedback(GitHubFeedbackType.FEATURE) }
        RowDivider()
        NavRow(R.string.ui_diagnostics_logs_diagnostics_crash_logs) { show(ModsDialog.LOGS) }
        RowDivider()
        NavRow(R.string.home_github_repository) {
            runCatching {
                context.startActivity(
                    android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/${BuildConfig.GITHUB_REPO}"))
                )
            }
        }
    }
}

/** A value read from the phone's own settings, read again each time the app comes back to the front. */
@Composable
private fun <T> onEachReturn(read: () -> T): T {
    var value by remember { mutableStateOf(read()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { value = read() }
    return value
}

@Composable
private fun ThemesPage(s: GlobalStealthConfig, setTheme: (WuppThemeMode) -> Unit, onAllThemes: () -> Unit, show: (ModsDialog) -> Unit) {
    val teal = s.themeMode.isTeal
    val standard = s.themeMode.isStandard && !teal
    Card {
        PickRow(R.string.theme_teal_label, R.string.theme_teal_tagline, teal) { if (!teal) setTheme(WuppThemeMode.TEAL) }
        RowDivider()
        PickRow(R.string.theme_standard_label, R.string.theme_standard_tagline, standard) { if (!standard) setTheme(WuppThemeMode.STANDARD) }
        RowDivider()
        ValueRow(R.string.mods_all_themes, s.themeMode.label, onAllThemes)
    }
    Card { ValueRow(R.string.mods_app_icon, stringResource(R.string.mods_app_icon_sub)) { show(ModsDialog.APP_ICON) } }
    val looks by SavedLooks.looks.collectAsStateWithLifecycle()
    Card {
        ValueRow(R.string.look_save, stringResource(R.string.look_save_sub)) { show(ModsDialog.SAVE_LOOK) }
        looks.forEach { look ->
            RowDivider()
            Row(
                modifier = Modifier.fillMaxWidth().clickable { SavedLooks.use(look) }.padding(start = 32.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RowTexts(look.name, null, Modifier.weight(1f))
                IconButton(onClick = { SavedLooks.delete(look) }) {
                    Icon(Icons.Rounded.Delete, stringResource(R.string.look_delete, look.name), tint = LocalWaColors.current.textSecondary)
                }
            }
        }
    }
    Card {
        ValueRow(R.string.mods_save_settings, stringResource(R.string.mods_save_settings_sub)) { show(ModsDialog.BACKUP) }
        RowDivider()
        ValueRow(R.string.mods_load_settings, stringResource(R.string.mods_load_settings_sub)) { show(ModsDialog.RESTORE) }
    }
    Card { ValueRow(R.string.mods_reset_look, stringResource(R.string.mods_reset_look_sub)) { show(ModsDialog.RESET) } }
}

@Composable
private fun UniversalPage(
    s: GlobalStealthConfig,
    set: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit,
    viewModel: MainViewModel,
    open: (ModsPage) -> Unit
) {
    val context = LocalContext.current
    var clock by remember { mutableStateOf(false) }
    val canReadContacts = onEachReturn { DeviceContactFallbackResolver.hasReadContactsPermission(context) }
    var granted by remember(canReadContacts) { mutableStateOf(canReadContacts) }
    val askContacts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        viewModel.setLocalContactFallbackEnabled(ok)
    }
    val phoneNames = s.localContactFallbackEnabled && granted
    Card {
        NavRow(ModsPage.STYLES.title) { open(ModsPage.STYLES) }
        RowDivider()
        SwitchRow(R.string.settings_system_font_title, null, s.useSystemFont) { viewModel.setUseSystemFont(it) }
        RowDivider()
        ValueRow(R.string.ui_home_time_format, s.clockFormat.label) { clock = true }
        RowDivider()
        SwitchRow(R.string.settings_look_seconds_title, null, s.showSecondsInTimestamps) { on -> set { it.copy(showSecondsInTimestamps = on) } }
    }
    Card {
        SwitchRow(R.string.mods_phone_names, R.string.mods_phone_names_sub, phoneNames) { on ->
            if (on && !granted) askContacts.launch(android.Manifest.permission.READ_CONTACTS) else viewModel.setLocalContactFallbackEnabled(on)
        }
        if (phoneNames) {
            RowDivider()
            SwitchRow(R.string.home_prefer_phonebook_contact_names, null, s.preferPhonebookContactNames) { viewModel.setPreferPhonebookContactNames(it) }
            RowDivider()
            ValueRow(R.string.home_refresh_phonebook_contacts, null) { viewModel.syncDeviceContactFallbacks(forceRefresh = true, notifyUser = true) }
        }
    }
    Card {
        SwitchRow(R.string.settings_look_refresh_title, null, s.highRefreshRate) { on -> set { it.copy(highRefreshRate = on) } }
        RowDivider()
        SwitchRow(R.string.mods_glass, R.string.mods_glass_sub, !s.classicFlatLook) { on -> set { it.copy(classicFlatLook = !on) } }
        if (!s.classicFlatLook) {
            RowDivider()
            SwitchRow(R.string.settings_look_smooth_mode_title, R.string.mods_smooth_sub, DevicePerformance.smoothModeActive(context, s.smoothMode)) { on ->
                set { it.copy(smoothMode = if (on) DevicePerformance.SMOOTH_ON else DevicePerformance.SMOOTH_OFF) }
            }
            if (!DevicePerformance.smoothModeActive(context, s.smoothMode)) {
                RowDivider()
                SliderRow(R.string.mods_glass_blur, null, s.glassBlurPercent.toFloat(), 20f..200f, "${s.glassBlurPercent}%") { v ->
                    set { it.copy(glassBlurPercent = v.roundToInt()) }
                }
            }
        }
    }
    if (clock) SettingsChoiceDialog(
        title = stringResource(R.string.ui_home_time_format),
        options = WuppClockFormat.entries.map { it to it.label },
        selected = s.clockFormat,
        onSelect = { format -> set { it.copy(clockFormat = format) } },
        onDismiss = { clock = false }
    )
}

@Composable
private fun StylesPage(s: GlobalStealthConfig, viewModel: MainViewModel, show: (ModsDialog) -> Unit) {
    Card { ValueRow(R.string.mods_emoji_style, null) { show(ModsDialog.EMOJI) } }
    Card { StyleStudio(s, viewModel) }
}

@Composable
private fun StyleStudio(s: GlobalStealthConfig, viewModel: MainViewModel) {
    StyleStudioSection(
        iconPack = s.iconPack,
        onSelectIconPack = { viewModel.setIconPack(it) },
        tickStyle = s.tickStyle,
        onSelectTickStyle = { viewModel.setTickStyle(it) },
        bubbleStyle = s.bubbleStyle,
        onSelectBubbleStyle = { viewModel.setBubbleStyle(it) },
        themeMode = s.themeMode,
        modifier = Modifier.padding(16.dp)
    )
}

@Composable
private fun HomePage(
    mods: ModsConfig,
    s: GlobalStealthConfig,
    home: HomeAppearanceConfig,
    set: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit,
    editTabs: () -> Unit,
    open: (ModsPage) -> Unit,
    show: (ModsDialog) -> Unit
) {
    Card {
        NavRow(ModsPage.HOME_HEADER.title) { open(ModsPage.HOME_HEADER) }
        RowDivider()
        NavRow(ModsPage.HOME_ROWS.title) { open(ModsPage.HOME_ROWS) }
        RowDivider()
        ValueRow(R.string.mods_home_style, home.layoutPreset.label) { show(ModsDialog.HOME_LAYOUT) }
        RowDivider()
        NavRow(R.string.nav_edit_title, editTabs)
        RowDivider()
        NavRow(R.string.home_wallpaper_title) { show(ModsDialog.HOME_WALLPAPER) }
    }
    Card {
        SwitchRow(R.string.mods_separate_groups, R.string.mods_separate_groups_sub, s.separateGroupsAndChats) { on -> set { it.copy(separateGroupsAndChats = on) } }
        RowDivider()
        SwitchRow(R.string.mods_show_communities, null, mods.showCommunities) { on ->
            ModsOptions.update { it.copy(showCommunities = on) }
            if (on) setNavTabVisible(COMMUNITIES_TAB_ID, visible = true) {}
        }
        RowDivider()
        SwitchRow(R.string.settings_look_compact_rows_title, null, s.compactChatRows) { on -> set { it.copy(compactChatRows = on) } }
        RowDivider()
        SwitchRow(R.string.mods_swipe_chats, R.string.mods_swipe_chats_sub, mods.swipeChats) { on -> ModsOptions.update { it.copy(swipeChats = on) } }
        RowDivider()
        SwitchRow(R.string.mods_archived_tabs, R.string.mods_archived_tabs_sub, mods.archivedTabs) { on -> ModsOptions.update { it.copy(archivedTabs = on) } }
        RowDivider()
        SwitchRow(R.string.mods_status_strip, R.string.mods_status_strip_sub, mods.statusStrip) { on -> ModsOptions.update { it.copy(statusStrip = on) } }
        RowDivider()
        SwitchRow(R.string.home_chat_preview_on_long_press, null, s.chatPreviewOnLongPress) { on -> set { it.copy(chatPreviewOnLongPress = on) } }
        RowDivider()
        SwitchRow(R.string.mods_show_camera, null, !s.hideHomeCameraShortcut) { on -> set { it.copy(hideHomeCameraShortcut = !on) } }
        RowDivider()
        SwitchRow(R.string.settings_look_meta_ai_button_title, null, s.showHomeMetaAiButton) { on -> set { it.copy(showHomeMetaAiButton = on) } }
        RowDivider()
        SwitchRow(R.string.mods_privacy_badges, R.string.mods_privacy_badges_sub, !s.hideStealthStatusBadges) { on -> set { it.copy(hideStealthStatusBadges = !on) } }
        RowDivider()
        SwitchRow(R.string.mods_hide_plus, null, mods.hidePlusButton) { on -> ModsOptions.update { it.copy(hidePlusButton = on) } }
        RowDivider()
        SliderRow(
            R.string.mods_photo_corners, R.string.mods_photo_corners_sub,
            value = mods.photoCorners.toFloat(), range = 0f..100f, shown = mods.photoCorners.toString()
        ) { v -> ModsOptions.update { it.copy(photoCorners = v.roundToInt()) } }
    }
}

@Composable
private fun HomeHeaderPage(
    mods: ModsConfig,
    s: GlobalStealthConfig,
    set: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit,
    show: (ModsDialog) -> Unit
) {
    if (!s.themeMode.isTeal) TealOnlyNote()
    Card {
        HeaderColorRow(mods)
        RowDivider()
        SwitchRow(R.string.mods_own_name, R.string.mods_own_name_sub, mods.ownNameInHeader) { on -> ModsOptions.update { it.copy(ownNameInHeader = on) } }
        if (mods.ownNameInHeader) {
            RowDivider()
            ValueRow(R.string.mods_header_name, mods.headerName.ifBlank { stringResource(R.string.mods_header_name_sub) }) { show(ModsDialog.NAME) }
        }
        RowDivider()
        SwitchRow(R.string.mods_show_night, null, mods.showNightToggle) { on -> ModsOptions.update { it.copy(showNightToggle = on) } }
        RowDivider()
        SwitchRow(R.string.mods_show_airplane, R.string.mods_show_airplane_sub, mods.showAirplane) { on -> ModsOptions.update { it.copy(showAirplane = on) } }
        RowDivider()
        SwitchRow(R.string.mods_title_locked, R.string.mods_title_locked_sub, mods.titleOpensLocked) { on -> ModsOptions.update { it.copy(titleOpensLocked = on) } }
    }
}

@Composable
private fun HomeRowsPage(home: HomeAppearanceConfig) {
    Card {
        SliderRow(
            R.string.mods_name_size, null,
            value = home.titleScale, range = 0.85f..1.20f, shown = "${(home.titleScale * 17).roundToInt()}sp"
        ) { v -> HomeAppearanceManager.update { it.copy(titleScale = v) } }
        RowDivider()
        SliderRow(
            R.string.mods_preview_size, null,
            value = home.subtitleScale, range = 0.85f..1.15f, shown = "${(home.subtitleScale * 100).roundToInt()}%"
        ) { v -> HomeAppearanceManager.update { it.copy(subtitleScale = v) } }
        RowDivider()
        SliderRow(
            R.string.mods_photo_size, null,
            value = home.avatarSizeDp.toFloat(), range = 38f..58f, shown = "${home.avatarSizeDp}dp"
        ) { v -> HomeAppearanceManager.update { it.copy(avatarSizeDp = v.roundToInt()) } }
        RowDivider()
        SwitchRow(R.string.mods_hide_divider, R.string.mods_hide_divider_sub, !home.showRowDividers) { on -> HomeAppearanceManager.update { it.copy(showRowDividers = !on) } }
        RowDivider()
        SwitchRow(R.string.mods_two_lines, null, home.previewMaxLines > 1) { on -> HomeAppearanceManager.update { it.copy(previewMaxLines = if (on) 2 else 1) } }
    }
}

@Composable
private fun ChatPage(
    s: GlobalStealthConfig,
    set: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit,
    open: (ModsPage) -> Unit,
    show: (ModsDialog) -> Unit
) {
    Card {
        NavRow(ModsPage.CHAT_BAR.title) { open(ModsPage.CHAT_BAR) }
        RowDivider()
        NavRow(ModsPage.CHAT_BUBBLES.title) { open(ModsPage.CHAT_BUBBLES) }
        RowDivider()
        NavRow(ModsPage.CHAT_ENTRY.title) { open(ModsPage.CHAT_ENTRY) }
    }
    Card {
        SliderRow(
            R.string.settings_sticker_size_title, null,
            value = s.stickerSizeDp.toFloat(), range = STICKER_SIZE_MIN_DP.toFloat()..STICKER_SIZE_MAX_DP.toFloat(),
            shown = "${s.stickerSizeDp * 100 / STICKER_SIZE_DEFAULT_DP}%"
        ) { v -> set { it.copy(stickerSizeDp = v.roundToInt()) } }
        RowDivider()
        SwitchRow(R.string.mods_always_about, R.string.mods_always_about_sub, s.alwaysShowContactBio) { on -> set { it.copy(alwaysShowContactBio = on) } }
        RowDivider()
        SwitchRow(R.string.mods_confirm_sticker, null, s.confirmStickerSend) { on -> set { it.copy(confirmStickerSend = on) } }
        RowDivider()
        ValueRow(R.string.mods_reactions, s.quickReactionEmojis.joinToString(" ")) { show(ModsDialog.REACTIONS) }
    }
}

@Composable
private fun ChatBarPage(mods: ModsConfig, s: GlobalStealthConfig, set: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit) {
    if (!s.themeMode.isTeal) TealOnlyNote()
    Card {
        HeaderColorRow(mods)
        RowDivider()
        SwitchRow(R.string.mods_hide_photo, R.string.mods_hide_everywhere, s.hideChatProfilePictures) { on -> set { it.copy(hideChatProfilePictures = on) } }
        RowDivider()
        SwitchRow(R.string.mods_hide_name, R.string.mods_hide_everywhere, s.hideChatContactNames) { on -> set { it.copy(hideChatContactNames = on) } }
        RowDivider()
        SwitchRow(R.string.mods_hide_call_button, null, mods.hideCallButtons) { on -> ModsOptions.update { it.copy(hideCallButtons = on) } }
        RowDivider()
        SwitchRow(R.string.mods_hide_status_line, R.string.mods_hide_status_line_sub, mods.hideStatusLine) { on -> ModsOptions.update { it.copy(hideStatusLine = on) } }
    }
}

@Composable
private fun BubblesPage(s: GlobalStealthConfig, viewModel: MainViewModel) {
    Card { StyleStudio(s, viewModel) }
    Card {
        SliderRow(
            R.string.mods_text_size, null,
            value = s.chatFontScale, range = 0.85f..1.25f, shown = "${(s.chatFontScale * 100).roundToInt()}%"
        ) { v -> viewModel.updateGlobalStealth { it.copy(chatFontScale = v) } }
        RowDivider()
        SliderRow(
            R.string.mods_bubble_corners, null,
            value = s.bubbleCornerRadiusDp.toFloat(), range = 4f..24f, shown = "${s.bubbleCornerRadiusDp}dp"
        ) { v -> viewModel.setBubbleCornerRadiusDp(v.roundToInt()) }
        GroupTitle(R.string.mods_colors)
        SwatchRow(R.string.mods_my_bubble, OUT_COLORS, s.customOutgoingBubbleArgb, LocalWaColors.current.outgoingBubble) {
            viewModel.setCustomBubbleColors(it, s.customIncomingBubbleArgb)
        }
        RowDivider()
        SwatchRow(R.string.mods_their_bubble, IN_COLORS, s.customIncomingBubbleArgb, LocalWaColors.current.incomingBubble) {
            viewModel.setCustomBubbleColors(s.customOutgoingBubbleArgb, it)
        }
    }
}

@Composable
private fun EntryPage(s: GlobalStealthConfig, set: ((GlobalStealthConfig) -> GlobalStealthConfig) -> Unit) {
    Card {
        SwitchRow(R.string.mods_swap_buttons, null, s.composerSwapCameraAndAttach) { on -> set { it.copy(composerSwapCameraAndAttach = on) } }
        RowDivider()
        SwitchRow(R.string.settings_composer_attach_inside_title, null, s.composerAttachInsideField) { on -> set { it.copy(composerAttachInsideField = on) } }
        RowDivider()
        SwitchRow(R.string.mods_mic_tap_video, null, s.micTapSwitchesToVideo) { on -> set { it.copy(micTapSwitchesToVideo = on) } }
    }
}

@Composable
private fun AboutPage() {
    val colors = LocalWaColors.current
    Card {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.app_name), color = colors.textPrimary, fontSize = 20.sp)
            Text(stringResource(R.string.mods_version, BuildConfig.VERSION_NAME), color = colors.textSecondary, fontSize = 14.sp)
            Text(stringResource(R.string.mods_about_text), color = colors.textPrimary, fontSize = 15.sp, lineHeight = 21.sp)
        }
    }
}

// ---- Previews ----

/** What the home header shows as its name: the app's, the account's own or a typed one. */
@Composable
internal fun homeHeaderTitle(mods: ModsConfig, ownName: String): String {
    val app = stringResource(R.string.app_name)
    return if (mods.ownNameInHeader) mods.headerName.ifBlank { ownName }.ifBlank { app } else app
}

@Composable
private fun HeaderPreview(mods: ModsConfig, s: GlobalStealthConfig, home: HomeAppearanceConfig, ownName: String) {
    TopTabsHomeHeader(
        title = homeHeaderTitle(mods, ownName),
        tabs = resolveHomeTabOrder(s.separateGroupsAndChats, false, if (mods.showCommunities) home.hiddenNavTabs else home.hiddenNavTabs + COMMUNITIES_TAB_ID, home.navTabOrder),
        currentTab = 0,
        livePosition = null,
        unreadChats = 7,
        unreadGroups = 0,
        mods = mods,
        airplaneOn = false,
        showCamera = !s.hideHomeCameraShortcut,
        searchQuery = "",
        actions = TopTabsHeaderActions(),
        menu = emptyList(),
        interactive = false,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
private fun RowPreview(home: HomeAppearanceConfig) {
    val colors = LocalWaColors.current
    Column(modifier = Modifier.padding(bottom = 12.dp).background(colors.appSurface)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PersonPhoto(home.avatarSizeDp)
            Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                Text(stringResource(R.string.mods_sample_name), color = colors.textPrimary, fontSize = (17 * home.titleScale).sp, fontWeight = FontWeight.Medium)
                Text(
                    stringResource(R.string.mods_sample_long),
                    color = colors.textSecondary,
                    fontSize = (14 * home.subtitleScale).sp,
                    maxLines = home.previewMaxLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(modifier = Modifier.padding(start = 10.dp).size(21.dp).clip(CircleShape).background(colors.brightGreen), contentAlignment = Alignment.Center) {
                Text("2", color = Color.White, fontSize = 12.sp, lineHeight = 12.sp)
            }
        }
        if (home.showRowDividers) {
            Box(Modifier.fillMaxWidth().padding(start = (home.avatarSizeDp + 30).dp).height(0.5.dp).background(colors.divider))
        }
    }
}

@Composable
private fun PersonPhoto(sizeDp: Int) {
    val mods by ModsOptions.config.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier.size(sizeDp.dp).clip(RoundedCornerShape(mods.photoCorners / 2)).background(Color(0xFFB8C4CC)),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size((sizeDp * 0.7f).dp)) }
}

@Composable
private fun ChatBarPreview(mods: ModsConfig, s: GlobalStealthConfig) {
    Row(
        modifier = Modifier.padding(bottom = 12.dp).fillMaxWidth().height(56.dp)
            .background(tealBarColor(LocalWaColors.current.isDark)).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White)
        if (!s.hideChatProfilePictures) PersonPhoto(36)
        Column(modifier = Modifier.weight(1f)) {
            if (!s.hideChatContactNames) Text(stringResource(R.string.mods_sample_name), color = Color.White, fontSize = 18.sp, maxLines = 1)
            if (!mods.hideStatusLine) Text(stringResource(R.string.mods_sample_online), color = Color.White.copy(alpha = 0.82f), fontSize = 12.5.sp, maxLines = 1)
        }
        if (!mods.hideCallButtons) {
            Icon(Icons.Outlined.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.padding(horizontal = 6.dp))
            Icon(Icons.Outlined.Call, contentDescription = null, tint = Color.White, modifier = Modifier.padding(horizontal = 6.dp).size(22.dp))
        }
        Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = Color.White)
    }
}

@Composable
private fun BubblesPreview(s: GlobalStealthConfig) {
    val colors = LocalWaColors.current
    Column(
        modifier = Modifier.padding(bottom = 12.dp).fillMaxWidth().background(colors.chatCanvas).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SampleBubble(s, mine = false, text = stringResource(R.string.mods_sample_theirs))
        SampleBubble(s, mine = true, text = stringResource(R.string.mods_sample_mine))
    }
}

@Composable
private fun SampleBubble(s: GlobalStealthConfig, mine: Boolean, text: String) {
    val colors = LocalWaColors.current
    val shape = styledBubbleShape(
        style = LocalWuppBubbleStyle.current,
        isFromMe = mine,
        showTail = s.bubbleTails,
        isFirstInCluster = true,
        isLastInCluster = true,
        cornerRadiusDp = s.bubbleCornerRadiusDp,
        tailOnTop = true,
        wedgeTail = true
    )
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Row(
            modifier = Modifier.widthIn(max = 300.dp).clip(shape)
                .background(if (mine) colors.outgoingBubble else colors.incomingBubble)
                .padding(start = if (mine) 12.dp else 19.dp, end = if (mine) 19.dp else 12.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text, color = colors.textPrimary, fontSize = (16 * s.chatFontScale).sp, modifier = Modifier.weight(1f, fill = false))
            Text("7:11", color = colors.textSecondary, fontSize = 12.sp)
            if (mine) ReceiptGlyph(ReceiptLevel.READ, LocalWuppTickStyle.current, colors.blueTick, "", Modifier.padding(bottom = 2.dp))
        }
    }
}

// ---- Building blocks ----

private val OUT_COLORS = listOf(0L, 0xFFE1FFC7L, 0xFFD3E9FFL, 0xFFFFE0EBL, 0xFFFFF1C2L, 0xFF005C4BL, 0xFF1F4B7AL, 0xFF5B2A54L)
private val IN_COLORS = listOf(0L, 0xFFFFFFFFL, 0xFFF1F3F5L, 0xFFFFF7E0L, 0xFFE8F1FFL, 0xFF202C33L, 0xFF2B2B2BL, 0xFF33304AL)

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    val hub = hubColors()
    val shape = RoundedCornerShape(22.dp)
    Column(modifier = Modifier.fillMaxWidth().clip(shape).background(hub.card).border(0.5.dp, hub.border, shape), content = content)
}

@Composable
private fun HubRow(icon: ImageVector, tint: Color, @StringRes title: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        }
        Text(stringResource(title), color = LocalWaColors.current.textPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Chevron()
    }
}

@Composable
private fun Chevron() {
    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = LocalWaColors.current.textSecondary, modifier = Modifier.size(22.dp))
}

@Composable
private fun HubDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 72.dp, end = 18.dp).height(0.5.dp).background(LocalWaColors.current.divider))
}

@Composable
private fun RowDivider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 28.dp).height(0.5.dp).background(LocalWaColors.current.divider))
}

@Composable
private fun CardTitle(@StringRes title: Int) {
    Text(
        stringResource(title).uppercase(), color = LocalWaColors.current.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun GroupTitle(@StringRes title: Int) {
    Text(
        stringResource(title), color = hubColors().teal, fontSize = 14.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 32.dp, top = 18.dp, bottom = 4.dp)
    )
}

@Composable
private fun RowTexts(title: String, sub: String?, modifier: Modifier = Modifier) {
    val colors = LocalWaColors.current
    Column(modifier = modifier) {
        Text(title, color = colors.textPrimary, fontSize = 16.sp)
        if (!sub.isNullOrBlank()) Text(sub, color = colors.textSecondary, fontSize = 13.sp, lineHeight = 17.sp)
    }
}

private val RowPad = Modifier.padding(horizontal = 32.dp, vertical = 14.dp)

@Composable
private fun NavRow(@StringRes title: Int, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).then(RowPad), verticalAlignment = Alignment.CenterVertically) {
        RowTexts(stringResource(title), null, Modifier.weight(1f))
        Chevron()
    }
}

@Composable
private fun ValueRow(@StringRes title: Int, value: String?, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).then(RowPad)) { RowTexts(stringResource(title), value) }
}

@Composable
private fun SwitchRow(@StringRes title: Int, @StringRes sub: Int?, on: Boolean, onChange: (Boolean) -> Unit) {
    val teal = hubColors().teal
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(start = 32.dp, end = 24.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowTexts(stringResource(title), sub?.let { stringResource(it) }, Modifier.weight(1f).padding(end = 14.dp))
        Switch(
            checked = on,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = teal,
                checkedThumbColor = Color.White,
                uncheckedThumbColor = LocalWaColors.current.textSecondary,
                uncheckedBorderColor = LocalWaColors.current.textSecondary,
                uncheckedTrackColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun PickRow(@StringRes title: Int, @StringRes sub: Int, selected: Boolean, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).then(RowPad), verticalAlignment = Alignment.CenterVertically) {
        RowTexts(stringResource(title), stringResource(sub), Modifier.weight(1f))
        if (selected) Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.home_appearance_selected), tint = hubColors().teal)
    }
}

@Composable
private fun SliderRow(
    @StringRes title: Int,
    @StringRes sub: Int?,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    shown: String,
    onChange: (Float) -> Unit
) {
    val colors = LocalWaColors.current
    val teal = hubColors().teal
    val name = stringResource(title)
    Column(modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 12.dp, bottom = 4.dp)) {
        Row {
            RowTexts(name, sub?.let { stringResource(it) }, Modifier.weight(1f))
            Text(shown, color = colors.textSecondary, fontSize = 14.sp)
        }
        Slider(
            value = value.coerceIn(range),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = teal, activeTrackColor = teal, inactiveTrackColor = colors.divider),
            modifier = Modifier.semantics { contentDescription = name }
        )
    }
}

@Composable
private fun HeaderColorRow(mods: ModsConfig) {
    SwatchRow(R.string.mods_header_color, ModsConfig.HEADER_COLORS, mods.headerArgb, Color(ModsConfig.HEADER_TEAL)) { argb ->
        ModsOptions.update { it.copy(headerArgb = argb) }
    }
}

/** A line of color dots. 0 stands for the theme's own color, drawn as [themeColor]. */
@Composable
private fun SwatchRow(@StringRes title: Int, choices: List<Long>, picked: Long, themeColor: Color, onPick: (Long) -> Unit) {
    val colors = LocalWaColors.current
    val name = stringResource(title)
    Column(modifier = Modifier.padding(vertical = 14.dp)) {
        Text(name, color = colors.textPrimary, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 32.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            choices.forEachIndexed { i, argb ->
                val fill = if (argb == 0L) themeColor else Color(argb)
                val on = argb == picked
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape)
                        .border(if (on) 2.5.dp else 1.dp, if (on) hubColors().teal else colors.textSecondary.copy(alpha = 0.35f), CircleShape)
                        .padding(4.dp).clip(CircleShape).background(fill)
                        .clickable { onPick(argb) }
                        .semantics { contentDescription = "$name ${i + 1}" }
                )
            }
        }
    }
}

/** The bar color only shows in the Teal theme, so say it before someone wonders why nothing changed. */
@Composable
private fun TealOnlyNote() {
    Note(R.string.mods_teal_only)
}

@Composable
private fun Note(@StringRes text: Int) {
    Text(
        stringResource(text), color = LocalWaColors.current.textSecondary, fontSize = 13.sp,
        modifier = Modifier.padding(horizontal = 32.dp)
    )
}

@Composable
private fun <T> ChoiceDialog(title: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(title, color = colors.textPrimary) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { onSelect(value) }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = value == selected, onClick = { onSelect(value) })
                        Text(label, color = colors.textPrimary, fontSize = 16.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) } }
    )
}

@Composable
private fun MessageDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(title, color = colors.textPrimary) },
        text = { Text(text, color = colors.textSecondary, fontSize = 15.sp, lineHeight = 21.sp) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onConfirm()
            }) { Text(confirm, color = colors.brightGreen) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) } }
    )
}

@Composable
private fun TextDialog(title: String, current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    val colors = LocalWaColors.current
    var text by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(title, color = colors.textPrimary) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }, minLines = 3, maxLines = 6) },
        confirmButton = {
            TextButton(onClick = { onSave(text.trim()) }, enabled = text.isNotBlank()) {
                Text(stringResource(R.string.common_save), color = colors.brightGreen.copy(alpha = if (text.isBlank()) 0.4f else 1f))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) } }
    )
}

/** Tick the speeds the button on a video status steps through. */
@Composable
private fun SpeedsDialog(picked: List<Float>, onToggle: (Float) -> Unit, onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(stringResource(R.string.mods_status_speeds), color = colors.textPrimary) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(StatusSpeeds.ALL) { speed ->
                    val on = speed in picked
                    // The last one can't be turned off.
                    val canChange = !on || picked.size > 1
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = canChange) { onToggle(speed) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = on, enabled = canChange, onCheckedChange = { onToggle(speed) })
                        Text(StatusSpeeds.label(speed), color = colors.textPrimary, fontSize = 16.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_done), color = colors.brightGreen) } }
    )
}

@Composable
private fun AppIconDialog(onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val current = remember { AppIcons.current(context) }
    var picked by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(stringResource(R.string.mods_app_icon), color = colors.textPrimary) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.mods_app_icon_note), color = colors.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                AppIcon.entries.forEach { icon ->
                    val pick = { picked = icon }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = pick).padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // The launcher crops an icon to the middle two thirds of its picture.
                        Box(modifier = Modifier.size(44.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                            Image(painterResource(icon.background), null, modifier = Modifier.requiredSize(66.dp))
                            Image(painterResource(icon.foreground), null, modifier = Modifier.requiredSize(66.dp))
                        }
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(stringResource(icon.label), color = colors.textPrimary, fontSize = 16.sp)
                            if (icon.colorName != icon.label) Text(stringResource(icon.colorName), color = colors.textSecondary, fontSize = 13.sp)
                        }
                        RadioButton(selected = icon == picked, onClick = pick)
                    }
                }
            }
        },
        // Android closes the app's window when the icon it was opened with goes away.
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                if (picked != current) AppIcons.use(context, picked)
            }) { Text(stringResource(R.string.common_done), color = colors.brightGreen) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) } }
    )
}

@Composable
private fun HiddenStatusesDialog(onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val people by HiddenStatuses.people.collectAsStateWithLifecycle()
    LaunchedEffect(people.isEmpty()) { if (people.isEmpty()) onDismiss() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(stringResource(R.string.mods_hidden_statuses), color = colors.textPrimary) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(people.entries.toList(), key = { it.key }) { (user, name) ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(name.ifBlank { user }, color = colors.textPrimary, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        TextButton(onClick = { HiddenStatuses.show(context, user) }) { Text(stringResource(R.string.status_show_again), color = colors.brightGreen) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_done), color = colors.brightGreen) } }
    )
}

/** Pick people from your one-to-one chats. */
@Composable
private fun PeoplePickDialog(title: String, chats: List<ChatEntity>, picked: Set<String>, onToggle: (String) -> Unit, onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    var query by rememberSaveable { mutableStateOf("") }
    // Picked people first, in the order they had when the list opened.
    val first = remember { picked }
    val people = remember(chats, query) {
        chats.filter { !it.isGroup && (it.jid.endsWith("@s.whatsapp.net") || it.jid.endsWith("@lid")) && it.name.contains(query.trim(), ignoreCase = true) }
            .sortedByDescending { it.jid in first }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(title, color = colors.textPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.ui_home_appearance_search)) }, modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(people, key = { it.jid }) { chat ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onToggle(chat.jid) }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ContactAvatar(jid = chat.jid, avatarPath = chat.avatarPath, isGroup = false, size = 36.dp)
                            Text(
                                chatListTitle(chat), color = colors.textPrimary, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                            )
                            Checkbox(checked = chat.jid in picked, onCheckedChange = { onToggle(chat.jid) })
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_done), color = colors.brightGreen) } }
    )
}

@Composable
private fun NameDialog(
    current: String,
    ownName: String,
    onDismiss: () -> Unit,
    @StringRes title: Int = R.string.mods_header_name,
    onSave: (String) -> Unit
) {
    val colors = LocalWaColors.current
    var name by rememberSaveable { mutableStateOf(current.ifBlank { ownName }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(stringResource(title), color = colors.textPrimary) },
        text = { OutlinedTextField(value = name, onValueChange = { name = it.replace("\n", "") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onSave(name.trim()) }) { Text(stringResource(R.string.common_save), color = colors.brightGreen) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) } }
    )
}
