package com.wa.beastclient.ui.screens

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wa.beastclient.core.i18n.appString

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.MissedVideoCall
import androidx.compose.material.icons.automirrored.rounded.PhoneCallback
import androidx.compose.material.icons.automirrored.rounded.PhoneForwarded
import androidx.compose.material.icons.automirrored.rounded.PhoneMissed
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.HorizontalDivider
import com.wa.beastclient.ui.icons.Icon
import com.wa.beastclient.ui.icons.WuppGlyphs
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.wa.beastclient.domain.drafts.ChatDraftManager
import com.wa.beastclient.domain.mentions.UnreadMentionManager
import com.wa.beastclient.domain.appearance.HomeAppearanceConfig
import com.wa.beastclient.domain.appearance.HomeAppearanceManager
import com.wa.beastclient.core.service.MutedStatuses
import com.wa.beastclient.ui.COMMUNITIES_TAB_ID
import com.wa.beastclient.domain.appearance.ModsOptions
import com.wa.beastclient.ui.icons.StockIcons
import com.wa.beastclient.ui.theme.LocalTealLook
import com.wa.beastclient.domain.appearance.DEFAULT_NAV_TAB_ORDER
import com.wa.beastclient.domain.appearance.sanitizeNavTabOrder
import com.wa.beastclient.domain.appearance.moveNavTab
import com.wa.beastclient.ui.components.NavBarEditorDialog
import com.wa.beastclient.ui.components.setNavTabVisible
import com.wa.beastclient.domain.appearance.HomeBadgeStyle
import com.wa.beastclient.domain.appearance.HomeLayoutPreset
import com.wa.beastclient.domain.appearance.HomeNavStyle
import com.wa.beastclient.domain.appearance.HomeNewChatStyle
import com.wa.beastclient.domain.appearance.HomeSectionKind
import com.wa.beastclient.domain.appearance.HomeSurfaceTone
import com.wa.beastclient.ui.components.HomeAppearanceSheet
import com.wa.beastclient.ui.components.WuppBrandMark
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.foundation.interaction.PressInteraction
import kotlinx.coroutines.Job
import com.wa.beastclient.BuildConfig
import com.wa.beastclient.R
import com.wa.beastclient.core.calling.CallStateManager
import com.wa.beastclient.core.calling.extractDialablePhoneDigits
import com.wa.beastclient.core.logging.AppLogManager
import com.wa.beastclient.core.service.OwnProfileUi
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.ui.applyLocalPins
import com.wa.beastclient.ui.withLocalPins
import com.wa.beastclient.core.update.UpdateUiState
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.ContactEntity
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.data.db.StatusEntity
import com.wa.beastclient.domain.contacts.ContactDirectory
import com.wa.beastclient.domain.contacts.DeviceContactFallbackResolver
import com.wa.beastclient.domain.contacts.DirectoryPerson
import com.wa.beastclient.domain.security.AppLockManager
import com.wa.beastclient.domain.security.AppLockMode
import com.wa.beastclient.domain.stealth.AntiCallMode
import com.wa.beastclient.domain.stealth.AutoDownloadNetwork
import com.wa.beastclient.domain.stealth.CallBackendMode
import com.wa.beastclient.domain.stealth.CallPipTapAction
import com.wa.beastclient.domain.stealth.GlobalStealthConfig
import com.wa.beastclient.domain.stealth.ReadPopupPosition
import com.wa.beastclient.domain.stealth.ReadPopupScope
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.beastclient.ui.HomeFilterChip
import com.wa.beastclient.ui.calling.ActiveCallFloatingBar
import com.wa.beastclient.ui.calling.CallingSetupCard
import com.wa.beastclient.ui.calling.CallingSetupDialog
import com.wa.beastclient.ui.components.AppLanguageDialog
import com.wa.beastclient.ui.components.AppLockConfigDialog
import com.wa.beastclient.ui.components.AutoDownloadNetworkDialog
import com.wa.beastclient.ui.components.BlockedContactsDialog
import com.wa.beastclient.ui.components.ChatFontSizeDialog
import com.wa.beastclient.ui.components.CompanionScopeInfoDialog
import com.wa.beastclient.ui.components.ContactQrCodeSheet
import com.wa.beastclient.ui.components.CallLogDayHeader
import com.wa.beastclient.ui.components.CallLogFilterPill
import com.wa.beastclient.ui.components.CallLogRow
import com.wa.beastclient.ui.components.callLogDayLabel
import com.wa.beastclient.ui.components.groupCallLogs
import com.wa.beastclient.ui.components.HomeWallpaperLayer
import com.wa.beastclient.ui.components.LocalHomeWallpaperOn
import com.wa.beastclient.ui.components.withEmojiFont
import androidx.compose.runtime.CompositionLocalProvider
import com.wa.beastclient.ui.components.parseCallLog
import com.wa.beastclient.ui.components.DiagnosticsLogsDialog
import com.wa.beastclient.ui.components.ExpressiveIconBadge
import com.wa.beastclient.ui.components.ExpressiveSegmentPosition
import com.wa.beastclient.ui.components.ExpressiveSegmentedActionRow
import com.wa.beastclient.ui.components.ExpressiveSegmentedContainer
import com.wa.beastclient.ui.components.ExpressiveSegmentedGroup
import com.wa.beastclient.ui.components.ExpressiveSegmentedSliderRow
import com.wa.beastclient.ui.components.ExpressiveSegmentedSwitchRow
import com.wa.beastclient.ui.components.FullScreenMediaViewer
import com.wa.beastclient.ui.components.FullScreenStatusViewer
import com.wa.beastclient.ui.components.GalleryVisibilityContactsDialog
import com.wa.beastclient.ui.components.ProfileEditorDialog
import com.wa.beastclient.ui.components.SettingsBackupDialog
import com.wa.beastclient.ui.components.SettingsBackupMode
import com.wa.beastclient.ui.components.SettingsProfileHeaderCard
import com.wa.beastclient.ui.components.StatusComposerMode
import com.wa.beastclient.ui.components.StatusComposerSheet
import com.wa.beastclient.ui.components.StatusGroup
import com.wa.beastclient.ui.components.StatusViewerIdentity
import com.wa.beastclient.ui.components.StorageUsageDialog
import com.wa.beastclient.ui.components.WhatsAppAccountPrivacyDialog
import com.wa.beastclient.ui.components.buildContactStatusSummaries
import com.wa.beastclient.ui.components.formatStatusRelativeTime
import com.wa.beastclient.ui.components.formatFontScaleLabel
import com.wa.beastclient.ui.components.isOwnStatusSender
import com.wa.beastclient.ui.components.partitionOwnAndContactStatuses
import androidx.compose.material.icons.rounded.ManageAccounts
import com.wa.beastclient.ui.components.AccountSwitcherSheet
import com.wa.beastclient.ui.components.GitHubFeedbackDialog
import com.wa.beastclient.ui.components.GitHubFeedbackType
import com.wa.beastclient.ui.MainViewModel
import com.wa.beastclient.ui.TOP_CHAT_PREWARM_COUNT
import com.wa.beastclient.ui.archivedThreadsFor
import com.wa.beastclient.ui.components.ChatLongPressBehavior
import com.wa.beastclient.ui.components.StatusPreview
import com.wa.beastclient.ui.components.StatusCardVideo
import com.wa.beastclient.ui.components.ChatPeekPopupOverlay
import com.wa.beastclient.ui.components.resolveChatLongPressBehavior
import com.wa.beastclient.ui.components.ChatSelectionState
import com.wa.beastclient.ui.components.DeliveryTickIcon
import com.wa.beastclient.ui.components.FloatingChatSelectionMenuOverlay
import com.wa.beastclient.ui.components.MediaVaultSheet
import com.wa.beastclient.ui.components.applyChatLongPress
import com.wa.beastclient.ui.components.applyChatTapInSelection
import com.wa.beastclient.ui.components.MessageHistorySheet
import com.wa.beastclient.ui.components.ChatListEditorSheet
import com.wa.beastclient.ui.components.PerChatQuickControlsSheet
import com.wa.beastclient.ui.components.QuickContactDialog
import com.wa.beastclient.ui.components.ReactionEmojiCustomizerDialog
import com.wa.beastclient.ui.components.StickerStudioDialog
import com.wa.beastclient.ui.components.ThemePickerDialog
import com.wa.beastclient.ui.components.ThemeSelectorGrid
import com.wa.beastclient.ui.components.WallpaperPickerDialog
import com.wa.beastclient.ui.components.WuppGlassCircleButton
import com.wa.beastclient.ui.components.WuppGlassContainer
import com.wa.beastclient.ui.components.WuppGlassNavBar
import com.wa.beastclient.ui.components.horizontalScrollEdgeFade
import com.wa.beastclient.ui.components.WuppGlassTopBar
import com.wa.beastclient.ui.components.describeChatWallpaper
import com.wa.beastclient.ui.components.expressivePressScale
import com.wa.beastclient.ui.components.findFragmentActivity
import com.wa.beastclient.ui.components.formatDeletedLabel
import com.wa.beastclient.ui.components.formatMessageClock
import com.wa.beastclient.ui.components.launchDeviceAuthPrompt
import com.wa.beastclient.ui.components.rememberWuppBackdropState
import com.wa.beastclient.ui.components.wuppBackdropSource
import com.wa.beastclient.ui.theme.LocalStandardLook
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.LocalWaMonoFamily
import com.wa.beastclient.ui.theme.LocalWuppShowSeconds
import com.wa.beastclient.ui.theme.LocalWuppUse24Hour
import com.wa.beastclient.ui.theme.LocaleHelper
import com.wa.beastclient.ui.theme.contrastingContentColor
import com.wa.beastclient.ui.theme.WuppClockFormat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import com.wa.beastclient.ui.theme.WuppTextSize
import com.wa.beastclient.ui.theme.tightLetterSpacing
import com.wa.beastclient.ui.theme.WuppRadius

/**
 * Returns the bottom-bar tab IDs in the user's left-to-right order ([navTabOrder]), skipping
 * Groups and Channels when they are not split out, and omitting [hiddenNavTabs].
 */
internal fun resolveHomeTabOrder(
    separateGroupsAndChats: Boolean,
    separateChannelsTab: Boolean = false,
    hiddenNavTabs: Set<Int> = emptySet(),
    navTabOrder: List<Int> = DEFAULT_NAV_TAB_ORDER
): List<Int> {
    val full = sanitizeNavTabOrder(navTabOrder).filter { id ->
        when (id) {
            4 -> separateGroupsAndChats
            6 -> separateChannelsTab
            else -> true
        }
    }
    val filtered = full.filterNot { it in hiddenNavTabs }
    return filtered.ifEmpty { listOf(0) }
}

internal fun filterChannelsByQuery(
    channels: List<ChatEntity>,
    searchQuery: String
): List<ChatEntity> {
    val q = searchQuery.trim().lowercase()
    return if (q.isEmpty()) {
        channels
    } else {
        channels.filter {
            it.name.lowercase().contains(q) ||
                it.lastMessagePreview.lowercase().contains(q) ||
                it.aboutText.lowercase().contains(q)
        }
    }
}

internal fun resolvePagerIndexForTab(tabOrder: List<Int>, tabId: Int): Int =
    tabOrder.indexOf(tabId).let { if (it >= 0) it else 0 }

internal fun resolveTabIdForPagerIndex(tabOrder: List<Int>, pageIndex: Int): Int =
    tabOrder.getOrElse(pageIndex) { tabOrder.firstOrNull() ?: 0 }

/**
 * The page the top bar, the tab pill and the new-chat button show. During a swipe or a tab-tap
 * slide that's where the pager is heading ([targetPage]), so they change with the page instead of
 * waiting for it to settle. At rest it's the page on screen.
 */
internal fun resolveHomeChromePage(isScrollInProgress: Boolean, currentPage: Int, targetPage: Int): Int =
    if (isScrollInProgress) targetPage else currentPage

/** What the home top bar and tab pill read from the pager. */
@androidx.compose.runtime.Stable
internal class HomePagerChrome(
    /** The tab the top bar, the pill and the new-chat button show. See [resolveHomeChromePage]. */
    val chromeTab: androidx.compose.runtime.State<Int>,
    /** Page + offset while a finger swipe (or its fling) runs, else null. For the pill. */
    val livePagerPosition: () -> Float?
)

@Composable
internal fun rememberHomePagerChrome(
    pagerState: androidx.compose.foundation.pager.PagerState,
    tabOrder: List<Int>
): HomePagerChrome {
    val latestTabOrder = rememberUpdatedState(tabOrder)
    val chromeTab = remember(pagerState) {
        derivedStateOf {
            resolveTabIdForPagerIndex(
                latestTabOrder.value,
                resolveHomeChromePage(
                    isScrollInProgress = pagerState.isScrollInProgress,
                    currentPage = pagerState.currentPage,
                    targetPage = pagerState.targetPage
                )
            )
        }
    }
    // Only finger swipes (and the fling after them) move the pill with the page. A tab tap
    // slides the pager too, but there the pill already springs to the tapped tab on its own.
    val userSwiping = remember(pagerState) { mutableStateOf(false) }
    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { interaction ->
            if (interaction is androidx.compose.foundation.interaction.DragInteraction.Start) userSwiping.value = true
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }.collect { scrolling ->
            if (!scrolling) userSwiping.value = false
        }
    }
    return remember(pagerState) {
        HomePagerChrome(
            chromeTab = chromeTab,
            livePagerPosition = {
                if (userSwiping.value && pagerState.isScrollInProgress) {
                    pagerState.currentPage + pagerState.currentPageOffsetFraction
                } else {
                    null
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenChat: (String) -> Unit,
    onOpenContactInfo: (String) -> Unit = {},
    currentTab: Int = 0,
    onSelectTab: (Int) -> Unit = {},
    chatsListState: LazyListState = rememberLazyListState(),
    groupsListState: LazyListState = rememberLazyListState(),
    updatesListState: LazyListState = rememberLazyListState(),
    channelsListState: LazyListState = rememberLazyListState(),
    communitiesListState: LazyListState = rememberLazyListState(),
    callsListState: LazyListState = rememberLazyListState(),
    toolsListState: LazyListState = rememberLazyListState(),
    pendingShortcutAction: com.wa.beastclient.core.shortcuts.AppShortcutManager.StaticShortcutAction? = null,
    onShortcutActionConsumed: () -> Unit = {},
    onCameraCaptured: (List<com.wa.beastclient.ui.camera.CapturedMedia>) -> Unit = {}
) {
    val colors = LocalWaColors.current
    val mono = LocalWaMonoFamily.current

    val chats by viewModel.filteredChats.collectAsStateWithLifecycle()
    val groupsChats by viewModel.filteredGroups.collectAsStateWithLifecycle()
    val allChats by viewModel.allChats.collectAsStateWithLifecycle()
    val allContacts by viewModel.allContacts.collectAsStateWithLifecycle()
    val lastSenderNicknames by viewModel.lastSenderNicknames.collectAsStateWithLifecycle()
    val unsavedGroupSenders by viewModel.groupsWithUnsavedLastSender.collectAsStateWithLifecycle()
    val participantMeta by viewModel.participantMeta.collectAsStateWithLifecycle()
    val channels by viewModel.channels.collectAsStateWithLifecycle()
    val selectedChip by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val selectedGroupsChip by viewModel.selectedGroupsFilter.collectAsStateWithLifecycle()
    val chatLists by viewModel.chatLists.collectAsStateWithLifecycle()
    val selectedListId by viewModel.selectedListId.collectAsStateWithLifecycle()
    val selectedGroupsListId by viewModel.selectedGroupsListId.collectAsStateWithLifecycle()
    // Editor for your own chat lists (#279): Pair(list or null for a new one, opened from the Groups tab).
    var chatListEditor by remember { mutableStateOf<Pair<com.wa.beastclient.domain.lists.ChatList?, Boolean>?>(null) }
    // Open "Find by username" dialog (#98), holding what to search for; null = closed.
    var usernameLookupQuery by remember { mutableStateOf<String?>(null) }
    val searchQuery by viewModel.homeSearchQuery.collectAsStateWithLifecycle()
    val ftsHits by viewModel.ftsSearchResults.collectAsStateWithLifecycle()
    val mediaHits by viewModel.mediaSearchResults.collectAsStateWithLifecycle()
    var searchScope by rememberSaveable { mutableStateOf(SearchScope.ALL) }
    val stealth by viewModel.stealthConfig.collectAsStateWithLifecycle()
    val appLockConfig by viewModel.appLockConfig.collectAsStateWithLifecycle()
    val archivedScreenOpen by viewModel.archivedScreenOpen.collectAsStateWithLifecycle()
    val archivedChats by viewModel.archivedChats.collectAsStateWithLifecycle()
    val allArchivedThreads by viewModel.allArchivedThreads.collectAsStateWithLifecycle()
    val archivedScreenGroupFilter by viewModel.archivedScreenGroupFilter.collectAsStateWithLifecycle()
    val lockedChatsRevealed by viewModel.lockedChatsRevealed.collectAsStateWithLifecycle()
    val hiddenLockedCount by viewModel.hiddenLockedChatsCount.collectAsStateWithLifecycle()
    val hiddenLockedJids by viewModel.hiddenLockedJids.collectAsStateWithLifecycle()
    val showSeconds = LocalWuppShowSeconds.current
    val bridgeStatus by viewModel.bridgeStatus.collectAsStateWithLifecycle()
    val heartbeat by viewModel.heartbeatStatus.collectAsStateWithLifecycle()
    val statuses by viewModel.statuses.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogs.collectAsStateWithLifecycle()
    val downloadingMediaIds by viewModel.downloadingMediaIds.collectAsStateWithLifecycle()
    val failedMediaIds by viewModel.failedMediaIds.collectAsStateWithLifecycle()
    // Once Home has been quiet for a moment, load the newest messages of the top few chats so
    // they open without a stutter. Every list change restarts the wait, so this never runs during
    // a sync burst, and it stops while the app is in the background. Local database only.
    val homeLifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(chats, hiddenLockedJids, homeLifecycle) {
        val topJids = chats.asSequence()
            .map { it.jid }
            .filter { it !in hiddenLockedJids }
            .take(TOP_CHAT_PREWARM_COUNT)
            .toList()
        if (topJids.isEmpty()) return@LaunchedEffect
        homeLifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(HOME_IDLE_PREWARM_DELAY_MS)
            viewModel.prewarmTopChats(topJids)
        }
    }
    val voVault by viewModel.viewOnceVault.collectAsStateWithLifecycle()
    val deletedHistory by viewModel.deletedMessagesHistory.collectAsStateWithLifecycle()
    val editedHistory by viewModel.editedMessagesHistory.collectAsStateWithLifecycle()
    val allEditsHistory by viewModel.allMessageEdits.collectAsStateWithLifecycle()
    val customStickers by viewModel.customStickers.collectAsStateWithLifecycle()
    val presenceLogs by viewModel.presenceLogs.collectAsStateWithLifecycle()
    val profileHistory by viewModel.profileHistory.collectAsStateWithLifecycle()
    val bulkResult by viewModel.bulkVerifyOutput.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // One count for the tab badges and the Unread chips, the same rows the Unread chip lists.
    val homeUnreadCounts by viewModel.homeUnreadCounts.collectAsStateWithLifecycle()
    val unreadChatsCount = homeUnreadCounts.chats
    val unreadGroupsCount = homeUnreadCounts.groups

    val showChannelsTab = stealth.separateChannelsTab && !stealth.hideChannels

    var editProfileRequestNonce by remember { mutableIntStateOf(0) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var showPairingDialog by remember { mutableStateOf(false) }
    var confirmClearCalls by remember { mutableStateOf(false) }
    var showQuickContactPicker by remember { mutableStateOf(false) }
    var newGroupOpen by remember { mutableStateOf(false) }
    var newCommunityOpen by remember { mutableStateOf(false) }
    var communityOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var findChannelsOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var starredOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showMultiSendComposer by remember { mutableStateOf(false) }
    var showContactQrSheet by remember { mutableStateOf(false) }
    var contactQrInitialTab by remember { mutableIntStateOf(0) }
    var showHomeCrashDialog by remember { mutableStateOf(AppLogManager.hasPendingCrashNotice(context)) }
    var showHomeLogsViewer by remember { mutableStateOf(false) }
    var quickContactTarget by remember { mutableStateOf<ChatEntity?>(null) }
    val quickContactChat = remember(quickContactTarget, allChats) {
        quickContactTarget?.let { t -> allChats.firstOrNull { it.jid == t.jid } ?: t }
    }
    var activeStatusViewer by remember { mutableStateOf<StatusEntity?>(null) }
    var statusComposerInitialMode by remember { mutableStateOf<StatusComposerMode?>(null) }
    var statusToRepost by remember { mutableStateOf<StatusEntity?>(null) }
    var activeVaultViewer by remember { mutableStateOf<MessageEntity?>(null) }
    var activeFeedbackType by remember { mutableStateOf<GitHubFeedbackType?>(null) }
    var showThemePickerDialog by remember { mutableStateOf(false) }
    var showAccountSwitcherSheet by remember { mutableStateOf(false) }
    var showMediaVaultSheet by remember { mutableStateOf(false) }
    var showScheduledSheet by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var editingScheduledMessage by remember { mutableStateOf<com.wa.beastclient.domain.scheduling.ScheduledMessage?>(null) }
    var scheduleDialogChatJid by remember { mutableStateOf("") }
    var scheduleDialogChatTitle by remember { mutableStateOf("") }
    var showMessageHistorySheet by remember { mutableStateOf(false) }
    var messageHistoryChatFilter by remember { mutableStateOf<String?>(null) }
    var showStickerStudioDialog by remember { mutableStateOf(false) }
    var quickControlsChatTarget by remember { mutableStateOf<ChatEntity?>(null) }
    var quickControlsWallpaperChat by remember { mutableStateOf<ChatEntity?>(null) }
    var showLockedChatsPinPrompt by remember { mutableStateOf(false) }
    var chatSelectionState by remember { mutableStateOf(ChatSelectionState()) }
    // Menus read the chat with its Wupp-only pin applied, so a chat pinned past WhatsApp's
    // 3-pin limit shows "Unpin" instead of "Pin".
    val localPins = stealth.localPinnedChats
    val liveSingleSelectedChat = remember(chatSelectionState.singleTarget, allChats, allArchivedThreads, localPins) {
        chatSelectionState.singleTarget?.let { target ->
            (allChats.firstOrNull { it.jid == target.jid }
                ?: allArchivedThreads.firstOrNull { it.jid == target.jid }
                ?: target).withLocalPins(localPins, WaRealtimeService.persistedLidToPn)
        }
    }
    var selectionOverflowExpanded by remember { mutableStateOf(false) }
    var pendingDeleteJids by remember { mutableStateOf<List<String>>(emptyList()) }
    var peekChatTarget by remember { mutableStateOf<ChatEntity?>(null) }
    val peekChat = remember(peekChatTarget, allChats, allArchivedThreads, localPins) {
        peekChatTarget?.let { target ->
            (allChats.firstOrNull { it.jid == target.jid }
                ?: allArchivedThreads.firstOrNull { it.jid == target.jid }
                ?: target).withLocalPins(localPins, WaRealtimeService.persistedLidToPn)
        }
    }
    var lastPeekChat by remember { mutableStateOf<ChatEntity?>(null) }
    LaunchedEffect(peekChat) {
        if (peekChat != null) lastPeekChat = peekChat
    }
    // Where each chat row sits, for the long-press menu. A plain map: rows report their spot on
    // every scroll frame, and writing that into Compose state made the whole Home screen do extra
    // work while scrolling. Only the long-pressed row's spot is kept in state, so the menu follows it.
    val rowBoundsInRoot = remember { HashMap<String, Rect>() }
    val activeRowJid = remember { mutableStateOf<String?>(null) }
    val activeRowBounds = remember { mutableStateOf<Rect?>(null) }
    val recordRowBounds: (String, Rect) -> Unit = remember {
        { jid, rect ->
            rowBoundsInRoot[jid] = rect
            if (jid == activeRowJid.value && activeRowBounds.value != rect) activeRowBounds.value = rect
        }
    }
    var overlayOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var overlaySizePx by remember { mutableStateOf(IntSize.Zero) }
    val haptics = LocalHapticFeedback.current
    val homeScope = rememberCoroutineScope()
    var showHomeCallingSetupDialog by remember { mutableStateOf(false) }
    val launchHomeCall = com.wa.beastclient.ui.components.rememberCallLauncher(stealth) { showHomeCallingSetupDialog = true }

    val hostActivity = remember(context) { context.findFragmentActivity() }
    val lockedDeviceAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.setLockedChatsRevealed(true)
        }
    }
    val unlockPromptTitle = stringResource(R.string.applock_prompt_title)
    val unlockPromptSubtitle = stringResource(R.string.applock_prompt_subtitle)
    val unlockNoDeviceLock = stringResource(R.string.applock_no_device_lock)
    fun requestRevealLockedChats() {
        if (!appLockConfig.hideLockedChatsBehindLock || lockedChatsRevealed) {
            viewModel.setLockedChatsRevealed(true)
            return
        }
        when (appLockConfig.mode) {
            AppLockMode.DEVICE -> {
                val host = hostActivity
                if (host != null) {
                    launchDeviceAuthPrompt(
                        activity = host,
                        title = unlockPromptTitle,
                        subtitle = unlockPromptSubtitle,
                        cancelText = unlockNoDeviceLock,
                        keyguardFallbackLauncher = { intent -> lockedDeviceAuthLauncher.launch(intent) },
                        onAuthenticated = { viewModel.setLockedChatsRevealed(true) },
                        onErrorMessage = { msg ->
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    )
                } else {
                    viewModel.setLockedChatsRevealed(true)
                }
            }
            AppLockMode.CUSTOM_PIN -> {
                showLockedChatsPinPrompt = true
            }
            AppLockMode.OFF -> {
                viewModel.setLockedChatsRevealed(true)
            }
        }
    }
    // #468: long-press on New chat jumps to Locked chats (after the usual unlock). Not when a
    // secret code hides them, since a long-press would give away that they exist.
    val openLockedChatsFromNewChat: () -> Unit = {
        if (!appLockConfig.hasSecretCode) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            requestRevealLockedChats()
            if (currentTab == 4 && stealth.separateGroupsAndChats) {
                viewModel.selectGroupsFilter(HomeFilterChip.LOCKED)
            } else {
                viewModel.selectFilter(HomeFilterChip.LOCKED)
            }
        }
    }

    val selectedChats = remember(chatSelectionState, allChats, chats, groupsChats, allArchivedThreads, localPins) {
        val merged = applyLocalPins(
            allChats + chats + groupsChats + allArchivedThreads,
            localPins,
            WaRealtimeService.persistedLidToPn
        ).associateBy { it.jid }
        val jids = if (chatSelectionState.multiSelectedJids.isNotEmpty()) {
            chatSelectionState.multiSelectedJids
        } else {
            chatSelectionState.singleTarget?.let { setOf(it.jid) }.orEmpty()
        }
        jids.mapNotNull { merged[it] }
    }

    LaunchedEffect(currentTab) {
        if (peekChatTarget != null) {
            peekChatTarget = null
        }
        if (chatSelectionState.hasAnySelection) {
            chatSelectionState = ChatSelectionState()
            selectionOverflowExpanded = false
        }
    }

    // Back steps out one level at a time, like WhatsApp: another tab goes to Chats first,
    // and an active search clears before the app closes. Handlers below take priority.
    BackHandler(enabled = currentTab != 0 && !archivedScreenOpen) {
        onSelectTab(0)
    }
    BackHandler(enabled = searchQuery.isNotEmpty() && !archivedScreenOpen) {
        viewModel.updateHomeSearch("")
    }

    BackHandler(enabled = archivedScreenOpen) {
        viewModel.closeArchivedScreen()
    }

    BackHandler(enabled = peekChat != null) {
        peekChatTarget = null
    }

    BackHandler(enabled = chatSelectionState.hasAnySelection) {
        chatSelectionState = ChatSelectionState()
        selectionOverflowExpanded = false
    }

    val backdropState = rememberWuppBackdropState()
    val homeAppearance by HomeAppearanceManager.config.collectAsStateWithLifecycle()
    // Tabs on top have no You tab; Settings opens from the menu there.
    val showCommunities = ModsOptions.config.collectAsStateWithLifecycle().value.showCommunities
    val hiddenNavTabs = if (showCommunities) homeAppearance.hiddenNavTabs else homeAppearance.hiddenNavTabs + COMMUNITIES_TAB_ID
    val hiddenHomeTabs = if (homeAppearance.layoutPreset == HomeLayoutPreset.TOP_TABS) hiddenNavTabs + 3 else hiddenNavTabs
    val activeTabOrder = remember(
        stealth.separateGroupsAndChats,
        showChannelsTab,
        hiddenHomeTabs,
        homeAppearance.navTabOrder
    ) {
        resolveHomeTabOrder(
            separateGroupsAndChats = stealth.separateGroupsAndChats,
            separateChannelsTab = showChannelsTab,
            hiddenNavTabs = hiddenHomeTabs,
            navTabOrder = homeAppearance.navTabOrder
        )
    }
    LaunchedEffect(activeTabOrder, currentTab) {
        if (currentTab !in activeTabOrder) {
            onSelectTab(activeTabOrder.first())
        }
    }
    // Settings normally lives on the You tab. When that tab is hidden, the menu opens Settings
    // as its own screen instead of un-hiding the tab (#335).
    var settingsScreenOpen by rememberSaveable { mutableStateOf(false) }
    // Owned up here so the top bar and the tab pill can follow the swipe live, not just its result.
    val homePagerState = rememberPagerState(
        initialPage = resolvePagerIndexForTab(activeTabOrder, currentTab),
        pageCount = { activeTabOrder.size }
    )
    val homePagerChrome = rememberHomePagerChrome(homePagerState, activeTabOrder)
    val chromeTab by homePagerChrome.chromeTab
    val livePagerPosition = homePagerChrome.livePagerPosition
    LaunchedEffect(activeTabOrder, settingsScreenOpen) {
        if (settingsScreenOpen && 3 in activeTabOrder) {
            settingsScreenOpen = false
            onSelectTab(3)
        }
    }
    // The open tab can disappear when the theme or the bar changes; go to the first one then.
    LaunchedEffect(activeTabOrder, currentTab) {
        if (currentTab !in activeTabOrder) activeTabOrder.firstOrNull()?.let(onSelectTab)
    }
    // Photo or video first, then pick the chat (#297, #384). Wupp's own camera unless turned off.
    val homeCamera = com.wa.beastclient.ui.camera.rememberWuppCameraLauncher(onCaptured = onCameraCaptured)
    val openCameraToChat: () -> Unit = { homeCamera.open() }
    com.wa.beastclient.ui.camera.WuppCameraHost(homeCamera)
    LaunchedEffect(pendingShortcutAction, activeTabOrder) {
        when (pendingShortcutAction) {
            com.wa.beastclient.core.shortcuts.AppShortcutManager.StaticShortcutAction.CAMERA -> {
                settingsScreenOpen = false
                com.wa.beastclient.core.shortcuts.AppShortcutManager.reportCameraUsed(context)
                onShortcutActionConsumed()
                openCameraToChat()
            }
            com.wa.beastclient.core.shortcuts.AppShortcutManager.StaticShortcutAction.NEW_CHAT -> {
                settingsScreenOpen = false
                showQuickContactPicker = true
                com.wa.beastclient.core.shortcuts.AppShortcutManager.reportNewChatUsed(context)
                onShortcutActionConsumed()
            }
            com.wa.beastclient.core.shortcuts.AppShortcutManager.StaticShortcutAction.SETTINGS -> {
                if (3 in activeTabOrder) {
                    settingsScreenOpen = false
                    onSelectTab(3)
                } else {
                    settingsScreenOpen = true
                }
                com.wa.beastclient.core.shortcuts.AppShortcutManager.reportSettingsUsed(context)
                onShortcutActionConsumed()
            }
            null -> Unit
        }
    }
    BackHandler(enabled = settingsScreenOpen) {
        settingsScreenOpen = false
    }
    var showNavBarEditor by remember { mutableStateOf(false) }
    if (showNavBarEditor) {
        NavBarEditorDialog(
            separateGroupsAndChats = stealth.separateGroupsAndChats,
            channelsAvailable = showChannelsTab,
            onSetSeparateGroups = { split ->
                viewModel.updateGlobalStealth { c -> c.copy(separateGroupsAndChats = split) }
            },
            onDismiss = { showNavBarEditor = false }
        )
    }
    val isReducedMotion = remember(homeAppearance.reducedMotion, context) {
        HomeAppearanceManager.isReducedMotionEffective(context, homeAppearance)
    }
    val homeAccent = homeAppearance.accentStyle.resolve(colors.isDark)
    val effectiveAppSurface = when (homeAppearance.surfaceTone) {
        HomeSurfaceTone.OLED_PURE -> if (colors.isDark) Color(0xFF000000) else colors.appSurface
        HomeSurfaceTone.ELEVATED_CARDS -> if (colors.isDark) Color(0xFF101318) else Color(0xFFF6F7FA)
        HomeSurfaceTone.ADAPTIVE -> colors.appSurface
        HomeSurfaceTone.GRADIENT -> colors.appSurface
    }
    val useSurfaceGradient = homeAppearance.surfaceTone == HomeSurfaceTone.GRADIENT
    // Subtle, theme-derived vertical gradient for the Home background: a light accent wash at the
    // top, the flat surface through the middle, and a touch deeper at the base on dark themes.
    val surfaceGradientBrush = remember(effectiveAppSurface, colors.accentGreen, colors.isDark) {
        Brush.verticalGradient(
            listOf(
                lerp(effectiveAppSurface, colors.accentGreen, if (colors.isDark) 0.09f else 0.05f),
                effectiveAppSurface,
                if (colors.isDark) lerp(effectiveAppSurface, Color.Black, 0.22f)
                else lerp(effectiveAppSurface, colors.accentGreen, 0.03f)
            )
        )
    }
    var showHomeAppearanceSheet by remember { mutableStateOf(false) }
    val mods by ModsOptions.config.collectAsStateWithLifecycle()
    val topTabsHome = homeAppearance.layoutPreset == HomeLayoutPreset.TOP_TABS
    var modsOpen by rememberSaveable { mutableStateOf(false) }
    var messageNumberOpen by rememberSaveable { mutableStateOf(false) }
    var updatesSearchOpen by rememberSaveable { mutableStateOf(false) }
    var statusPrivacyOpen by remember { mutableStateOf(false) }
    val ownChatPhotoPath = remember(bridgeStatus.ownJid, allChats) {
        val ownUser = bridgeStatus.ownJid.substringBefore("@").substringBefore(":")
        allChats.firstOrNull { ch ->
            ownUser.isNotBlank() && !ch.avatarPath.isNullOrBlank() &&
                ch.jid.substringBefore("@").substringBefore(":") == ownUser
        }?.avatarPath
    }
    val ownPhotoPath = ownChatPhotoPath ?: rememberOwnPhotoFile(bridgeStatus.ownJid, bridgeStatus.isLoggedIn)
    val newStatusContext = LocalContext.current
    remember(newStatusContext) { MutedStatuses.ensureLoaded(newStatusContext) }
    val mutedPeople by MutedStatuses.people.collectAsStateWithLifecycle()
    val hasNewStatus = remember(statuses, bridgeStatus.ownJid, mutedPeople) {
        statuses.any { !it.isViewed && !isOwnStatusSender(it.senderJid, bridgeStatus.ownJid) && !MutedStatuses.isMuted(mutedPeople, it.senderJid) }
    }
    com.wa.beastclient.ui.theme.WhiteStatusBarIcons(topTabsHome && LocalTealLook.current && !modsOpen)
    // With a Home wallpaper the picture runs under the top bar too, so the bar goes see-through (#461).
    val homeWallpaperOn = stealth.homeWallpaperUri.startsWith("file:")

    val wuppAccounts by com.wa.beastclient.domain.accounts.AccountManager.accounts.collectAsStateWithLifecycle()
    val activeWuppAccountId by com.wa.beastclient.domain.accounts.AccountManager.activeAccountId.collectAsStateWithLifecycle()
    // Your own name comes from what Wupp already saved for this account; nothing is fetched for it.
    val ownPushName = wuppAccounts.firstOrNull { it.id == activeWuppAccountId }?.pushName.orEmpty()
    val selfChatIdentity = remember(bridgeStatus.ownJid, bridgeStatus.ownLid, ownPushName) {
        SelfChatIdentity(bridgeStatus.ownJid, bridgeStatus.ownLid, ownPushName)
    }
    CompositionLocalProvider(
        LocalHomeWallpaperOn provides homeWallpaperOn,
        LocalUnsavedGroupSenders provides unsavedGroupSenders,
        LocalLastSenderNicknames provides lastSenderNicknames,
        LocalSelfChatIdentity provides selfChatIdentity
    ) {
    Scaffold(
        containerColor = effectiveAppSurface,
        topBar = {
            val motionScheme = MaterialTheme.motionScheme
            Column(modifier = Modifier.background(if (homeWallpaperOn) Color.Transparent else colors.appSurface)) {
                val selectionTabActive = chromeTab in listOf(0, 1, 2, 4, 6)
                val topBarState = when {
                    settingsScreenOpen -> 4
                    selectionTabActive && chatSelectionState.multiSelectedJids.isNotEmpty() -> 2
                    selectionTabActive && liveSingleSelectedChat != null -> 1
                    archivedScreenOpen -> 3
                    else -> 0
                }
                AnimatedContent(
                    targetState = topBarState,
                    transitionSpec = {
                        (fadeIn(motionScheme.fastEffectsSpec()) + slideInVertically(motionScheme.fastSpatialSpec()) { -it / 4 }) togetherWith
                            (fadeOut(motionScheme.fastEffectsSpec()) + slideOutVertically(motionScheme.fastSpatialSpec()) { -it / 4 })
                    },
                    contentKey = { it },
                    label = "home_topbar_mode"
                ) { barState ->
                when (barState) {
                4 -> {
                    WuppGlassTopBar(
                        backdropState = backdropState,
                        classicMode = stealth.classicFlatLook,
                        showBottomDivider = false,
                        height = 56.dp,
                        leading = {
                            IconButton(
                                onClick = { settingsScreenOpen = false },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = appString(R.string.full_screen_status_viewer_back),
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.nav_settings),
                                fontSize = WuppTextSize.Headline,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                        }
                    )
                }
                3 -> {
                    WuppGlassTopBar(
                        backdropState = backdropState,
                        classicMode = stealth.classicFlatLook,
                        showBottomDivider = false,
                        height = 56.dp,
                        leading = {
                            IconButton(
                                onClick = { viewModel.closeArchivedScreen() },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = appString(R.string.full_screen_status_viewer_back),
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (archivedScreenGroupFilter == true) {
                                    stringResource(R.string.home_archived_groups)
                                } else {
                                    stringResource(R.string.home_archived_chats)
                                },
                                fontSize = WuppTextSize.Headline,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                        }
                    )
                }
                2 -> {
                    val selCount = chatSelectionState.multiSelectedJids.size
                    val allPinned = selectedChats.isNotEmpty() && selectedChats.all { it.isPinned }
                    val allMuted = selectedChats.isNotEmpty() && selectedChats.all { it.isMuted }
                    val allArchived = selectedChats.isNotEmpty() && selectedChats.all { it.isArchived }
                    val allFavorite = selectedChats.isNotEmpty() && selectedChats.all { it.isFavorite }
                    val anyUnread = selectedChats.any { it.unreadCount > 0 }
                    val targetJids = chatSelectionState.multiSelectedJids.toList()

                    WuppGlassTopBar(
                        backdropState = backdropState,
                        classicMode = stealth.classicFlatLook,
                        showBottomDivider = false,
                        height = 56.dp,
                        leading = {
                            IconButton(
                                onClick = {
                                    chatSelectionState = ChatSelectionState()
                                    selectionOverflowExpanded = false
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = appString(R.string.chat_clear_selection),
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD) selCount.toString()
                                else appString(R.string.chat_selected, selCount),
                                fontSize = WuppTextSize.TitleLarge,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                        },
                        trailing = {
                            IconButton(
                                onClick = {
                                    viewModel.pinChats(targetJids, !allPinned)
                                    chatSelectionState = ChatSelectionState()
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = if (allPinned) appString(R.string.unpin_message) else appString(R.string.pin_message),
                                    tint = if (allPinned) colors.brightGreen else colors.textPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.muteChats(targetJids, !allMuted)
                                    chatSelectionState = ChatSelectionState()
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = if (allMuted) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                                    contentDescription = if (allMuted) appString(R.string.chat_action_unmute) else appString(R.string.chat_action_mute),
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.archiveChats(targetJids, !allArchived)
                                    chatSelectionState = ChatSelectionState()
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = if (allArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                    contentDescription = if (allArchived) appString(R.string.home_unarchive) else appString(R.string.home_archive),
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = { pendingDeleteJids = targetJids },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = appString(R.string.home_delete_locally),
                                    tint = if (homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD) colors.textPrimary else colors.antiDeleteRed,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { selectionOverflowExpanded = true },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = appString(R.string.home_more_actions),
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = selectionOverflowExpanded,
                                    onDismissRequest = { selectionOverflowExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (anyUnread) appString(R.string.chat_peek_mark_read) else appString(R.string.chat_peek_mark_unread)) },
                                        onClick = {
                                            selectionOverflowExpanded = false
                                            viewModel.setChatsUnreadLocal(targetJids, !anyUnread)
                                            chatSelectionState = ChatSelectionState()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (allFavorite) appString(R.string.chat_peek_remove_favorite) else appString(R.string.chat_peek_add_favorite)) },
                                        onClick = {
                                            selectionOverflowExpanded = false
                                            viewModel.favoriteChats(targetJids, !allFavorite)
                                            chatSelectionState = ChatSelectionState()
                                        }
                                    )
                                    if (selectedChats.size == 1) {
                                        val only = selectedChats.first()
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.chat_privacy_and_look)) },
                                            onClick = {
                                                selectionOverflowExpanded = false
                                                chatSelectionState = ChatSelectionState()
                                                quickControlsChatTarget = only
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (only.jid.endsWith("@newsletter", ignoreCase = true)) appString(R.string.home_channel_info) else appString(R.string.home_view_contact)) },
                                            onClick = {
                                                selectionOverflowExpanded = false
                                                chatSelectionState = ChatSelectionState()
                                                if (homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD || only.jid.endsWith("@newsletter", ignoreCase = true)) {
                                                    onOpenContactInfo(only.jid)
                                                } else {
                                                    quickContactTarget = only
                                                }
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ui_home_select_all)) },
                                        onClick = {
                                            selectionOverflowExpanded = false
                                            val allVisible = when (chromeTab) {
                                                1, 6 -> channels
                                                4 -> groupsChats
                                                2 -> allChats.filter { it.isGroup && !it.isCommunityParent }
                                                else -> chats
                                            }
                                            chatSelectionState = when {
                                                allVisible.size > 1 -> ChatSelectionState(
                                                    singleTarget = null,
                                                    multiSelectedJids = allVisible.map { it.jid }.toSet()
                                                )
                                                allVisible.size == 1 -> ChatSelectionState(singleTarget = allVisible.first())
                                                else -> ChatSelectionState()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    )
                }
                1 -> {
                    WuppGlassTopBar(
                        backdropState = backdropState,
                        classicMode = stealth.classicFlatLook,
                        showBottomDivider = false,
                        height = 56.dp,
                        leading = {
                            IconButton(
                                onClick = {
                                    chatSelectionState = ChatSelectionState()
                                    selectionOverflowExpanded = false
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = appString(R.string.chat_clear_selection),
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.ui_chat_1_selected),
                                fontSize = WuppTextSize.Headline,
                                fontWeight = FontWeight.Normal,
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                        }
                    )
                }
                else -> {
                val iosCircleBg = if (colors.isDark) Color(0xFF1F2024) else Color(0xFFEBEBF0)
                val showTopBarNewChat = homeAppearance.newChatButtonStyle == HomeNewChatStyle.TOP_BAR_ONLY ||
                    homeAppearance.newChatButtonStyle == HomeNewChatStyle.BOTH
                val homeMenu: List<Pair<Int, () -> Unit>> = buildList {
                    add(R.string.group_new to { newGroupOpen = true })
                    add(R.string.ui_home_linked_devices to { showPairingDialog = true })
                    add(R.string.ui_home_starred_messages to {
                        starredOpen = true
                    })
                    if (chromeTab == 0 || chromeTab == 4) {
                        add(R.string.home_read_all to { viewModel.markAllChatsRead() })
                    }
                    if (chromeTab == 5) {
                        add(R.string.home_clear_calls to { confirmClearCalls = true })
                    }
                    add(R.string.home_archived_chats to {
                        viewModel.openArchivedScreen(
                            groupFilter = when (chromeTab) {
                                0 -> if (stealth.separateGroupsAndChats) false else null
                                4 -> true
                                else -> null
                            }
                        )
                    })
                    // The Standard menu stays as short as the stock one: these are all in Tealo settings.
                    val extras = homeAppearance.layoutPreset != HomeLayoutPreset.STANDARD
                    if (extras) {
                        add(R.string.multi_send_title to { showMultiSendComposer = true })
                        add(R.string.ui_chat_scheduled_messages to { showScheduledSheet = true })
                        add(R.string.ui_home_message_history to {
                            messageHistoryChatFilter = null
                            showMessageHistorySheet = true
                        })
                        add(R.string.ui_home_media_vault to { showMediaVaultSheet = true })
                    }
                    add(R.string.ui_home_switch_account to { showAccountSwitcherSheet = true })
                    add(R.string.mods_title to { modsOpen = true })
                    if (extras) {
                        add(R.string.theme_picker_theme to { showThemePickerDialog = true })
                        add(R.string.ui_home_check_for_updates to { viewModel.checkForUpdates(silent = false) })
                    }
                    add(R.string.nav_settings to {
                        if (3 in activeTabOrder) {
                            onSelectTab(3)
                        } else {
                            chatSelectionState = ChatSelectionState()
                            settingsScreenOpen = true
                        }
                    })
                }
                if (homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD) StandardHomeHeader(
                    tab = chromeTab,
                    accent = homeAccent,
                    background = if (homeWallpaperOn) Color.Transparent else effectiveAppSurface,
                    offline = stealth.offlineMode ||
                        (bridgeStatus.isLoggedIn && bridgeStatus.connectionState != "CONNECTED"),
                    showCamera = !stealth.hideHomeCameraShortcut && bridgeStatus.isLoggedIn,
                    onCamera = { openCameraToChat() },
                    onSearch = if (chromeTab == 1) ({
                        updatesSearchOpen = !updatesSearchOpen
                        if (!updatesSearchOpen) viewModel.updateHomeSearch("")
                    }) else null,
                    menu = homeMenu
                ) else if (topTabsHome) TopTabsHomeHeader(
                    title = homeHeaderTitle(mods, ownPushName),
                    tabs = activeTabOrder,
                    currentTab = chromeTab,
                    livePosition = livePagerPosition,
                    unreadChats = unreadChatsCount,
                    unreadGroups = unreadGroupsCount,
                    mods = mods,
                    airplaneOn = stealth.offlineMode,
                    showCamera = !stealth.hideHomeCameraShortcut && bridgeStatus.isLoggedIn,
                    searchQuery = searchQuery,
                    actions = TopTabsHeaderActions(
                        onToggleAirplane = { viewModel.toggleOfflineMode() },
                        onToggleNight = {
                            viewModel.setThemeMode(
                                if (colors.isDark) com.wa.beastclient.ui.theme.WuppThemeMode.TEAL_LIGHT
                                else com.wa.beastclient.ui.theme.WuppThemeMode.TEAL_DARK
                            )
                        },
                        onSearch = { viewModel.updateHomeSearch(it) },
                        onCamera = { openCameraToChat() },
                        onTitle = openLockedChatsFromNewChat,
                        onSelectTab = onSelectTab
                    ),
                    menu = homeMenu,
                    underStatusBar = true
                ) else Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (homeWallpaperOn) Color.Transparent else effectiveAppSurface)
                        .statusBarsPadding()
                        .padding(
                            horizontal = 16.dp,
                            vertical = if (homeAppearance.layoutPreset == HomeLayoutPreset.COMPACT) 4.dp else 6.dp
                        )
                ) {
                    // Row 1: iOS circular utility bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        // Left circular control
                        Box(modifier = Modifier.align(Alignment.CenterStart)) {
                            if (chromeTab == 3) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(iosCircleBg)
                                        .clickable { showThemePickerDialog = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = appString(R.string.theme_picker_theme),
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(iosCircleBg)
                                        .clickable { overflowExpanded = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = appString(R.string.home_menu),
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = overflowExpanded,
                                    onDismissRequest = { overflowExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ui_home_appearance_new_chat)) },
                                        leadingIcon = { Icon(Icons.Rounded.ChatBubbleOutline, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            showQuickContactPicker = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ui_home_linked_devices)) },
                                        leadingIcon = { Icon(Icons.Rounded.QrCode2, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            showPairingDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ui_home_switch_account)) },
                                        leadingIcon = { Icon(Icons.Rounded.ManageAccounts, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            showAccountSwitcherSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ui_home_starred_messages)) },
                                        leadingIcon = { Icon(Icons.Rounded.StarOutline, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            starredOpen = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.home_read_all)) },
                                        leadingIcon = { Icon(Icons.Rounded.MarkChatRead, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            viewModel.markAllChatsRead()
                                        }
                                    )
                                    if (chromeTab == 5) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.home_clear_calls)) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                                            onClick = {
                                                overflowExpanded = false
                                                confirmClearCalls = true
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(stringResource(R.string.home_archived_chats))
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            viewModel.openArchivedScreen(
                                                groupFilter = when (chromeTab) {
                                                    0 -> false
                                                    4 -> true
                                                    else -> null
                                                }
                                            )
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.nav_settings)) },
                                        leadingIcon = { Icon(Icons.Rounded.Settings, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            if (3 in activeTabOrder) {
                                                onSelectTab(3)
                                            } else {
                                                chatSelectionState = ChatSelectionState()
                                                settingsScreenOpen = true
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ui_home_check_for_updates)) },
                                        leadingIcon = { Icon(Icons.Rounded.SystemUpdate, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            viewModel.checkForUpdates(silent = false)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ui_home_report_bug_feedback)) },
                                        leadingIcon = { Icon(Icons.Rounded.BugReport, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            activeFeedbackType = GitHubFeedbackType.BUG
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(appString(R.string.home_home_appearance, homeAppearance.layoutPreset.label)) },
                                        leadingIcon = { Icon(Icons.Rounded.Tune, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            showHomeAppearanceSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.mods_title)) },
                                        leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            modsOpen = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(appString(R.string.home_theme, stealth.themeMode.label)) },
                                        leadingIcon = { Icon(Icons.Rounded.Palette, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            showThemePickerDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ui_home_message_history)) },
                                        leadingIcon = { Icon(Icons.Rounded.History, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            messageHistoryChatFilter = null
                                            showMessageHistorySheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.multi_send_title)) },
                                        leadingIcon = { Icon(Icons.Rounded.Campaign, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            showMultiSendComposer = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ui_chat_scheduled_messages)) },
                                        leadingIcon = { Icon(Icons.Rounded.Schedule, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            showScheduledSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ui_home_media_vault)) },
                                        leadingIcon = { Icon(Icons.Rounded.Shield, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            showMediaVaultSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ui_home_sticker_studio)) },
                                        leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null) },
                                        onClick = {
                                            overflowExpanded = false
                                            showStickerStudioDialog = true
                                        }
                                    )
                                }
                            }
                        }


                        // Right circular controls
                        Row(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (chromeTab) {
                                0, 4 -> {
                                    if (!stealth.hideHomeCameraShortcut) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(iosCircleBg)
                                                .clickable { showPairingDialog = true },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_camera_reply),
                                                contentDescription = appString(R.string.chat_camera),
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (showTopBarNewChat) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(homeAccent)
                                                .combinedClickable(
                                                    onClick = { showQuickContactPicker = true },
                                                    onLongClick = openLockedChatsFromNewChat,
                                                    onLongClickLabel = appString(R.string.home_open_locked_chats)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = appString(R.string.home_new_chat),
                                                tint = homeAccent.contrastingContentColor(),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                                5 -> {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(iosCircleBg)
                                            .clickable { showQuickContactPicker = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = appString(R.string.home_new_call),
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                                3 -> {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(iosCircleBg)
                                            .clickable { showAccountSwitcherSheet = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = appString(R.string.ui_home_switch_account),
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(iosCircleBg)
                                            .clickable { editProfileRequestNonce++ },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = appString(R.string.home_edit_profile),
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Row 2: Section title — large editorial for iOS-inspired, sleek branded bar for Classic, slim for Compact.
                    // Every tab has this row, Settings too, so the bar keeps one height while swiping.
                    // Settings used to drop it, and the height change shoved the whole page up or down.
                    Spacer(modifier = Modifier.height(if (homeAppearance.layoutPreset == HomeLayoutPreset.COMPACT) 2.dp else 6.dp))
                    AnimatedContent(
                        targetState = chromeTab,
                        transitionSpec = {
                            fadeIn(tween(durationMillis = 160, delayMillis = 40)) togetherWith
                                fadeOut(tween(durationMillis = 110)) using
                                androidx.compose.animation.SizeTransform(clip = false)
                        },
                        contentAlignment = Alignment.CenterStart,
                        label = "home_tab_title"
                    ) { titleTab ->
                        val titleText = when (titleTab) {
                            0 -> if (homeAppearance.layoutPreset == HomeLayoutPreset.CLASSIC) "Tealo" else stringResource(R.string.nav_chats)
                            4 -> stringResource(R.string.nav_groups)
                            1 -> stringResource(R.string.nav_updates)
                            6 -> stringResource(R.string.nav_channels)
                            2 -> stringResource(R.string.nav_communities)
                            3 -> stringResource(R.string.nav_settings)
                            else -> stringResource(R.string.nav_calls)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (homeAppearance.layoutPreset == HomeLayoutPreset.CLASSIC) {
                                WuppBrandMark(accent = homeAccent, size = 26.dp)
                            }
                            Text(
                                text = titleText,
                                color = colors.textPrimary,
                                fontSize = when (homeAppearance.layoutPreset) {
                                    HomeLayoutPreset.IOS_INSPIRED -> 32.sp
                                    HomeLayoutPreset.STANDARD, HomeLayoutPreset.TOP_TABS, HomeLayoutPreset.CLASSIC -> 24.sp
                                    HomeLayoutPreset.COMPACT -> 21.sp
                                    HomeLayoutPreset.AIRY -> 28.sp
                                    HomeLayoutPreset.CARDS -> 26.sp
                                    HomeLayoutPreset.EDITORIAL -> 34.sp
                                },
                                fontWeight = when (homeAppearance.layoutPreset) {
                                    HomeLayoutPreset.AIRY -> FontWeight.Light
                                    HomeLayoutPreset.EDITORIAL -> FontWeight.Black
                                    else -> FontWeight.ExtraBold
                                },
                                fontFamily = if (homeAppearance.layoutPreset == HomeLayoutPreset.EDITORIAL) {
                                    androidx.compose.ui.text.font.FontFamily.Serif
                                } else {
                                    null
                                },
                                letterSpacing = tightLetterSpacing(titleText, (-0.5).sp),
                                maxLines = 1
                            )
                            if (titleTab == 0) {
                                val badge = resolveTopBarConnectionBadge(
                                    connectionState = bridgeStatus.connectionState,
                                    offlineMode = stealth.offlineMode
                                )
                                val statusColor by animateColorAsState(
                                    targetValue = when (badge.tone) {
                                        TopBarStatusTone.LIVE -> colors.brightGreen
                                        TopBarStatusTone.SYNCING -> colors.warningAmber
                                        TopBarStatusTone.OFFLINE -> Color(0xFFE53935)
                                        TopBarStatusTone.IDLE -> colors.textSecondary.copy(alpha = 0.55f)
                                    },
                                    animationSpec = motionScheme.fastEffectsSpec(),
                                    label = "top_bar_status_dot"
                                )
                                val showBadge = !stealth.hideStealthStatusBadges ||
                                    badge.tone == TopBarStatusTone.OFFLINE
                                if (showBadge) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(statusColor.copy(alpha = 0.14f))
                                            .then(
                                                if (bridgeStatus.isLoggedIn) {
                                                    Modifier.clickable { viewModel.toggleOfflineMode() }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (badge.tone == TopBarStatusTone.OFFLINE) {
                                            Icon(
                                                imageVector = Icons.Rounded.Flight,
                                                contentDescription = appString(R.string.home_offline_mode),
                                                tint = statusColor,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.5.dp)
                                                    .clip(CircleShape)
                                                    .background(statusColor)
                                            )
                                        }
                                        Text(
                                            text = badge.label,
                                            color = statusColor,
                                            fontSize = WuppTextSize.Caption,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 12.sp
                                        )
                                    }
                                }
                                // #315: one tap flips between the saved Ghost and Visible profiles.
                                if (stealth.ghostProfilesEnabled && bridgeStatus.isLoggedIn) {
                                    val visibleLive = stealth.ghostProfileVisibleActive
                                    val chipTint = if (visibleLive) colors.brightGreen else colors.textSecondary
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(chipTint.copy(alpha = 0.14f))
                                            .clickable { viewModel.switchGhostProfile() }
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = WuppGlyphs.Ghost,
                                            contentDescription = appString(R.string.ghost_profiles_title),
                                            tint = chipTint,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (visibleLive) appString(R.string.ghost_profile_visible) else appString(R.string.ghost_profile_ghost),
                                            color = chipTint,
                                            fontSize = WuppTextSize.Caption,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
                }
                }
            }
        },
        floatingActionButton = {
            val showFab = (chromeTab == 0 || chromeTab == 4) &&
                !archivedScreenOpen &&
                !settingsScreenOpen &&
                !chatSelectionState.hasAnySelection &&
                (homeAppearance.newChatButtonStyle == HomeNewChatStyle.FLOATING_CIRCLE ||
                    homeAppearance.newChatButtonStyle == HomeNewChatStyle.EXTENDED_PILL ||
                    homeAppearance.newChatButtonStyle == HomeNewChatStyle.BOTH)
            if (chromeTab == 1 && stealth.statusVerticalLayout && !archivedScreenOpen && !settingsScreenOpen &&
                !chatSelectionState.hasAnySelection
            ) {
                StatusListButtons(
                    accent = homeAccent,
                    onText = { statusComposerInitialMode = StatusComposerMode.TEXT },
                    onCamera = { statusComposerInitialMode = StatusComposerMode.MEDIA }
                )
            } else if (showFab) {
                val newChatFabInteraction = remember { MutableInteractionSource() }
                val onNewChatFabClick = rememberFabClickWithLongPress(
                    interactionSource = newChatFabInteraction,
                    onLongPress = openLockedChatsFromNewChat,
                    onClick = { showQuickContactPicker = true }
                )
                if (homeAppearance.newChatButtonStyle == HomeNewChatStyle.EXTENDED_PILL) {
                    ExtendedFloatingActionButton(
                        onClick = onNewChatFabClick,
                        interactionSource = newChatFabInteraction,
                        containerColor = homeAccent,
                        contentColor = homeAccent.contrastingContentColor(),
                        shape = RoundedCornerShape(WuppRadius.XLarge),
                        icon = { Icon(Icons.Rounded.Edit, contentDescription = appString(R.string.ui_home_appearance_new_chat)) },
                        text = { Text(stringResource(R.string.ui_home_appearance_new_chat), fontWeight = FontWeight.SemiBold) }
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // #560: Meta AI above New chat, like WhatsApp. Only when a working Meta AI
                        // chat already exists here; the old fixed address no longer answers.
                        val metaAiChatJid = if (stealth.showHomeMetaAiButton && bridgeStatus.isLoggedIn) {
                            remember(allChats) { findHomeMetaAiChatJid(allChats) }
                        } else {
                            null
                        }
                        if (metaAiChatJid != null) {
                            androidx.compose.material3.SmallFloatingActionButton(
                                onClick = { onOpenChat(metaAiChatJid) },
                                containerColor = colors.elevatedBar,
                                contentColor = colors.textPrimary,
                                shape = CircleShape
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = appString(R.string.home_meta_ai_button),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        // #384: a separate camera button above New chat (hidden with the camera shortcut setting).
                        if (!stealth.hideHomeCameraShortcut && bridgeStatus.isLoggedIn &&
                            homeAppearance.layoutPreset != HomeLayoutPreset.STANDARD && !topTabsHome
                        ) {
                            androidx.compose.material3.SmallFloatingActionButton(
                                onClick = { openCameraToChat() },
                                containerColor = colors.elevatedBar,
                                contentColor = colors.textPrimary,
                                shape = RoundedCornerShape(WuppRadius.Large)
                            ) {
                                Icon(
                                    imageVector = WuppGlyphs.AttachCamera,
                                    contentDescription = appString(R.string.chat_camera),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (topTabsHome) {
                            if (!mods.hidePlusButton) PlusShortcutsButton(
                                lastSeenHidden = stealth.ghostPresence,
                                onNewChat = onNewChatFabClick,
                                onMessageNumber = { messageNumberOpen = true },
                                onToggleLastSeen = { viewModel.updateGlobalStealth { c -> c.copy(ghostPresence = !c.ghostPresence) } },
                                onMods = { modsOpen = true }
                            )
                        } else FloatingActionButton(
                            onClick = onNewChatFabClick,
                            interactionSource = newChatFabInteraction,
                            containerColor = homeAccent,
                            contentColor = homeAccent.contrastingContentColor(),
                            shape = RoundedCornerShape(
                                if (homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD) WuppRadius.Large else WuppRadius.XLarge
                            )
                        ) {
                            Icon(
                                if (homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD) StockIcons.NewChat else Icons.Rounded.Edit,
                                contentDescription = appString(R.string.ui_home_appearance_new_chat))
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!archivedScreenOpen && !settingsScreenOpen && !topTabsHome) WuppGlassNavBar(
                hasNewUpdates = hasNewStatus,
                ownPhoto = ownPhotoPath?.let { path ->
                    { size -> ContactAvatar(jid = bridgeStatus.ownJid, avatarPath = path, isGroup = false, size = size) }
                },
                currentTab = chromeTab,
                unreadChatsCount = unreadChatsCount,
                onSelectTab = onSelectTab,
                backdropState = backdropState,
                classicMode = homeAppearance.navBarStyle != HomeNavStyle.SOLID_PILL &&
                    (stealth.classicFlatLook || homeAppearance.navBarStyle == HomeNavStyle.DOCKED_BAR),
                solidPill = homeAppearance.navBarStyle == HomeNavStyle.SOLID_PILL,
                showLabels = homeAppearance.showNavLabels && homeAppearance.navBarStyle != HomeNavStyle.COMPACT_ICONS,
                compactIcons = homeAppearance.navBarStyle == HomeNavStyle.COMPACT_ICONS,
                hiddenNavTabs = hiddenNavTabs,
                navTabOrder = homeAppearance.navTabOrder,
                onMoveTab = { tabId, step ->
                    HomeAppearanceManager.update { cfg ->
                        cfg.copy(navTabOrder = moveNavTab(cfg.navTabOrder, activeTabOrder, tabId, step))
                    }
                },
                onHideTab = { tabId ->
                    setNavTabVisible(tabId, visible = false) { split ->
                        viewModel.updateGlobalStealth { c -> c.copy(separateGroupsAndChats = split) }
                    }
                },
                onEditTabs = { showNavBarEditor = true },
                separateGroupsAndChats = stealth.separateGroupsAndChats,
                unreadGroupsCount = unreadGroupsCount,
                separateChannelsTab = showChannelsTab,
                chatsLabel = stringResource(R.string.nav_chats),
                groupsLabel = stringResource(R.string.nav_groups),
                updatesLabel = stringResource(R.string.nav_updates),
                channelsLabel = stringResource(R.string.nav_channels),
                communitiesLabel = stringResource(R.string.nav_communities),
                callsLabel = stringResource(R.string.nav_calls),
                youLabel = stringResource(R.string.nav_you),
                livePagerPosition = livePagerPosition,
                pagerTabOrder = activeTabOrder
            )
        }
    ) { innerPadding ->
        val contentBottomPad = innerPadding.calculateBottomPadding() + 14.dp
        val mergedChatsByJid = remember(allChats, chats, groupsChats, allArchivedThreads) {
            (allChats + chats + groupsChats + allArchivedThreads).associateBy { it.jid }
        }
        // The Standard look puts every action in the bar on top, also for a single chat.
        val barOnly = homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD
        val toggleSelection: (ChatEntity) -> Unit = { chat ->
            chatSelectionState = applyChatTapInSelection(
                state = chatSelectionState,
                target = chat,
                allChatsByJid = mergedChatsByJid
            ).let { if (barOnly) it.inBar() else it }
            selectionOverflowExpanded = false
        }
        val handleLongClick: (ChatEntity) -> Unit = { chat ->
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            when (resolveChatLongPressBehavior(stealth.chatPreviewOnLongPress, chatSelectionState.hasAnySelection)) {
                // The preview would show a locked chat without asking.
                ChatLongPressBehavior.PREVIEW -> if (chat.isLocked && AppLockManager.isLockActive()) {
                    chatSelectionState = ChatSelectionState(singleTarget = chat)
                } else {
                    peekChatTarget = chat
                }
                ChatLongPressBehavior.SELECT -> {
                    chatSelectionState = applyChatLongPress(
                        state = chatSelectionState,
                        target = chat,
                        allChatsByJid = mergedChatsByJid
                    ).let { if (barOnly) it.inBar() else it }
                }
            }
            selectionOverflowExpanded = false
        }
        val handleAvatarClick: (ChatEntity) -> Unit = { chat ->
            if (chatSelectionState.hasAnySelection) toggleSelection(chat) else quickContactTarget = chat
        }
        val handleChatClick: (ChatEntity) -> Unit = { chat ->
            if (chatSelectionState.hasAnySelection) {
                toggleSelection(chat)
            } else {
                // Names start loading while the chat slides in, not after it has opened.
                viewModel.prewarmChatNames(chat.jid)
                onOpenChat(chat.jid)
            }
        }
        val revealIfLockedFilter: (HomeFilterChip) -> Unit = { chip ->
            if (chip == HomeFilterChip.LOCKED &&
                appLockConfig.hideLockedChatsBehindLock &&
                !lockedChatsRevealed
            ) {
                requestRevealLockedChats()
            }
        }
        // Same Settings page for the You tab and for the stand-alone screen used while that tab is hidden.
        val settingsPage: @Composable (isActive: Boolean) -> Unit = { isActive ->
            ToolsVaultTab(
                viewModel = viewModel,
                listState = toolsListState,
                bottomPadding = contentBottomPad,
                editProfileRequestNonce = editProfileRequestNonce,
                isTabActive = isActive,
                onOpenStarredChats = {
                    starredOpen = true
                },
                onOpenContactQr = {
                    contactQrInitialTab = 0
                    showContactQrSheet = true
                },
                onOpenTealoSettings = { modsOpen = true }
            )
        }

        // The background and wallpaper fill the whole screen, under the top bar as well;
        // only the content below starts under the bar (#461).
        val contentTopPad = innerPadding.calculateTopPadding()
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!stealth.classicFlatLook) Modifier.wuppBackdropSource(backdropState) else Modifier)
                    .then(
                        if (useSurfaceGradient) Modifier.background(surfaceGradientBrush)
                        else Modifier.background(effectiveAppSurface)
                    )
            ) {
                // Optional picture behind the lists, darkened and blurred to taste (#388).
                if (homeWallpaperOn) {
                    HomeWallpaperLayer(stealth.homeWallpaperUri, stealth.homeWallpaperDim, stealth.homeWallpaperBlur)
                }
                val tabOrder = activeTabOrder
                val pagerState = homePagerState
                val latestTabOrder by rememberUpdatedState(tabOrder)
                val latestCurrentTab by rememberUpdatedState(currentTab)
                val latestOnSelectTab by rememberUpdatedState(onSelectTab)

                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.settledPage }
                        .distinctUntilChanged()
                        .drop(1)
                        .collect { settled ->
                            val resolvedTab = resolveTabIdForPagerIndex(latestTabOrder, settled)
                            if (resolvedTab != latestCurrentTab) {
                                latestOnSelectTab(resolvedTab)
                            }
                        }
                }

                var lastSyncedTabOrder by remember { mutableStateOf(tabOrder) }
                LaunchedEffect(currentTab, tabOrder) {
                    val targetPage = resolvePagerIndexForTab(tabOrder, currentTab)
                    // A reorder or hidden tab moves the open page; jump there instead of sliding past other tabs.
                    val orderChanged = lastSyncedTabOrder != tabOrder
                    lastSyncedTabOrder = tabOrder
                    if (pagerState.currentPage != targetPage && pagerState.targetPage != targetPage) {
                        if (orderChanged) {
                            pagerState.scrollToPage(targetPage)
                        } else {
                            pagerState.animateScrollToPage(targetPage)
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize().padding(top = contentTopPad)) {
                    ActiveCallFloatingBar()
                    if (mods.statusStrip && (chromeTab == 0 || chromeTab == 4)) {
                        com.wa.beastclient.ui.components.HomeStatusStrip(
                            bridge = bridgeStatus,
                            offline = stealth.offlineMode,
                            unreadChats = unreadChatsCount + if (stealth.separateGroupsAndChats) unreadGroupsCount else 0
                        )
                    }
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        userScrollEnabled = !chatSelectionState.hasAnySelection && peekChat == null &&
                            !archivedScreenOpen && !settingsScreenOpen,
                        key = { pageIndex -> resolveTabIdForPagerIndex(tabOrder, pageIndex) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { pageIndex ->
                        when (resolveTabIdForPagerIndex(tabOrder, pageIndex)) {
                            0, 4 -> {
                                val tabIndex = resolveTabIdForPagerIndex(tabOrder, pageIndex)
                                val isGroupsTab = tabIndex == 4 && stealth.separateGroupsAndChats
                                val tabGroupFilterMode: Boolean? = when {
                                    isGroupsTab -> true
                                    stealth.separateGroupsAndChats -> false
                                    else -> null
                                }
                                ChatsTabContent(
                                    chats = if (isGroupsTab) groupsChats else chats,
                                    allChats = allChats,
                                    selectedChip = if (isGroupsTab) selectedGroupsChip else selectedChip,
                                    unreadChipCount = if (isGroupsTab) unreadGroupsCount else unreadChatsCount,
                                    ftsHits = ftsHits,
                                    mediaHits = mediaHits,
                                    searchScope = searchScope,
                                    onSearchScope = { searchScope = it },
                                    swipeChats = mods.swipeChats && !chatSelectionState.hasAnySelection,
                                    onSwipePin = { viewModel.togglePinChat(it) },
                                    onSwipeArchive = { viewModel.archiveChats(listOf(it.jid), true) },
                                    searchQuery = searchQuery,
                                    listState = if (isGroupsTab) groupsListState else chatsListState,
                                    searchContactMatches = if (isGroupsTab || searchQuery.isBlank()) emptyList() else remember(allContacts, allChats, searchQuery) {
                                        com.wa.beastclient.ui.searchContactsWithoutChat(allContacts, allChats.mapTo(HashSet()) { it.jid }, searchQuery)
                                    },
                                    selectedChatJids = chatSelectionState.multiSelectedJids,
                                    singleSelectedChatJid = liveSingleSelectedChat?.jid,
                                    onRowBoundsChanged = recordRowBounds,
                                    onDismissSelection = { chatSelectionState = ChatSelectionState() },
                                    bottomPadding = contentBottomPad,
                                    archivedCount = archivedThreadsFor(allArchivedThreads, tabGroupFilterMode).size,
                                    archivedUnreadCount = archivedThreadsFor(allArchivedThreads, tabGroupFilterMode).count { it.unreadCount > 0 },
                                    hiddenLockedCount = hiddenLockedCount,
                                    hideLockedBehindLock = appLockConfig.hideLockedChatsBehindLock,
                                    hasSecretCode = appLockConfig.hasSecretCode,
                                    lockedChatsRevealed = lockedChatsRevealed,
                                    compactRows = stealth.compactChatRows,
                                    homeAppearance = homeAppearance,
                                    reducedMotion = isReducedMotion,
                                    showSeconds = showSeconds,
                                    hideStealthBadges = stealth.hideStealthStatusBadges,
                                    groupFilterMode = tabGroupFilterMode,
                                    chatLists = chatLists,
                                    selectedListId = if (isGroupsTab) selectedGroupsListId else selectedListId,
                                    onSelectList = { id -> viewModel.selectChatList(id, groupsTab = isGroupsTab) },
                                    onEditList = { list -> chatListEditor = list to isGroupsTab },
                                    onSearchChange = { viewModel.updateHomeSearch(it) },
                                    heartbeat = heartbeat,
                                    bridgeStatus = bridgeStatus,
                                    onSelectChip = { chip ->
                                        revealIfLockedFilter(chip)
                                        if (isGroupsTab) viewModel.selectGroupsFilter(chip) else viewModel.selectFilter(chip)
                                    },
                                    onOpenArchived = { viewModel.openArchivedScreen(groupFilter = tabGroupFilterMode) },
                                    onRequestRevealLockedChats = { requestRevealLockedChats() },
                                    onHideRevealedLockedChats = { viewModel.setLockedChatsRevealed(false) },
                                    onResetHeartbeat = { viewModel.recordPrimaryHeartbeatNow() },
                                    onSeedShowcase = { viewModel.seedShowcaseData() },
                                    onAvatarClick = handleAvatarClick,
                                    onChatClick = handleChatClick,
                                    onChatLongClick = handleLongClick
                                )
                            }

                            1 -> UpdatesStatusTab(
                                statuses = statuses,
                                channels = channels,
                                allChats = allChats,
                                allContacts = allContacts,
                                hiddenLockedJids = hiddenLockedJids,
                                preferPhonebookNames = stealth.preferPhonebookContactNames,
                                ownJid = bridgeStatus.ownJid,
                                searchQuery = searchQuery,
                                listState = updatesListState,
                                bottomPadding = contentBottomPad,
                                verticalStatusLayout = stealth.statusVerticalLayout,
                                hideChannels = stealth.hideChannels || showChannelsTab,
                                showSearch = !topTabsHome &&
                                    (homeAppearance.layoutPreset != HomeLayoutPreset.STANDARD || updatesSearchOpen),
                                onStatusPrivacy = { statusPrivacyOpen = true },
                                showSeconds = showSeconds,
                                selectedChatJids = chatSelectionState.multiSelectedJids,
                                singleSelectedChatJid = liveSingleSelectedChat?.jid,
                                onRowBoundsChanged = recordRowBounds,
                                onChannelLongClick = handleLongClick,
                                onDismissSelection = { chatSelectionState = ChatSelectionState() },
                                onSearchChange = { viewModel.updateHomeSearch(it) },
                                onOpenStatus = { activeStatusViewer = it },
                                onAddStatus = { mode -> statusComposerInitialMode = mode },
                                onOpenChannel = handleChatClick,
                                onFindChannels = { findChannelsOpen = true },
                                cardVideosAllowed = pagerState.currentPage == pageIndex &&
                                    !pagerState.isScrollInProgress &&
                                    activeStatusViewer == null &&
                                    statusComposerInitialMode == null &&
                                    peekChat == null &&
                                    !archivedScreenOpen &&
                                    !settingsScreenOpen &&
                                    !isReducedMotion
                            )

                            6 -> ChannelsTabContent(
                                channels = channels,
                                searchQuery = searchQuery,
                                listState = channelsListState,
                                bottomPadding = contentBottomPad,
                                selectedChatJids = chatSelectionState.multiSelectedJids,
                                singleSelectedChatJid = liveSingleSelectedChat?.jid,
                                onRowBoundsChanged = recordRowBounds,
                                onChannelLongClick = handleLongClick,
                                onDismissSelection = { chatSelectionState = ChatSelectionState() },
                                onOpenChannel = handleChatClick,
                                onFindChannels = { findChannelsOpen = true }
                            )

                            2 -> CommunitiesTab(
                                allChats = allChats,
                                listState = communitiesListState,
                                bottomPadding = contentBottomPad,
                                selectedChatJids = chatSelectionState.multiSelectedJids,
                                singleSelectedChatJid = liveSingleSelectedChat?.jid,
                                onRowBoundsChanged = recordRowBounds,
                                onGroupLongClick = handleLongClick,
                                onDismissSelection = { chatSelectionState = ChatSelectionState() },
                                onNewCommunity = { newCommunityOpen = true },
                                onOpenCommunity = { communityOpen = it },
                                onOpenGroup = handleChatClick
                            )

                            5 -> CallsTab(
                                ownJid = bridgeStatus.ownJid,
                                stealth = stealth,
                                callLogs = callLogs,
                                allChats = allChats,
                                allContacts = allContacts,
                                hiddenLockedJids = hiddenLockedJids,
                                searchQuery = searchQuery,
                                onSearchChange = { viewModel.updateHomeSearch(it) },
                                listState = callsListState,
                                bottomPadding = contentBottomPad,
                                showSeconds = showSeconds,
                                onOpenChat = onOpenChat,
                                onStartCall = launchHomeCall,
                                onNewCallClick = { showQuickContactPicker = true },
                                onOpenCallingSettings = { showHomeCallingSetupDialog = true }
                            )

                            else -> settingsPage(pagerState.settledPage == pageIndex)
                        }
                    }
                }
            }

            // These screens cover the tabs, so with a Home wallpaper they draw it again themselves,
            // full height and lined up with the one behind, instead of a plain dark fill (#507).
            val overlayBackdrop: @Composable BoxScope.() -> Unit = {
                Box(
                    Modifier
                        .matchParentSize()
                        .then(
                            if (useSurfaceGradient) Modifier.background(surfaceGradientBrush)
                            else Modifier.background(effectiveAppSurface)
                        )
                )
                if (homeWallpaperOn) {
                    HomeWallpaperLayer(stealth.homeWallpaperUri, stealth.homeWallpaperDim, stealth.homeWallpaperBlur)
                }
            }

            AnimatedVisibility(
                visible = settingsScreenOpen,
                enter = if (isReducedMotion) fadeIn() else slideInHorizontally { it } + fadeIn(),
                exit = if (isReducedMotion) fadeOut() else slideOutHorizontally { it } + fadeOut()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    overlayBackdrop()
                    Box(modifier = Modifier.fillMaxSize().padding(top = contentTopPad)) {
                        settingsPage(true)
                    }
                }
            }

            AnimatedVisibility(
                visible = archivedScreenOpen,
                enter = if (isReducedMotion) fadeIn() else slideInHorizontally { it } + fadeIn(),
                exit = if (isReducedMotion) fadeOut() else slideOutHorizontally { it } + fadeOut()
            ) {
              Box(modifier = Modifier.fillMaxSize()) {
                overlayBackdrop()
                Box(modifier = Modifier.fillMaxSize().padding(top = contentTopPad)) {
                ArchivedChatsContent(
                    allChats = archivedChats,
                    oneKind = archivedScreenGroupFilter != null,
                    emptyText = if (archivedScreenGroupFilter == true) {
                        stringResource(R.string.home_archived_groups_empty)
                    } else {
                        stringResource(R.string.home_archived_empty)
                    },
                    selectedChatJids = chatSelectionState.multiSelectedJids,
                    singleSelectedChatJid = liveSingleSelectedChat?.jid,
                    compactRows = stealth.compactChatRows,
                    homeAppearance = homeAppearance,
                    reducedMotion = isReducedMotion,
                    showSeconds = showSeconds,
                    hideStealthBadges = stealth.hideStealthStatusBadges,
                    background = Color.Transparent,
                    bottomPadding = contentBottomPad,
                    onRowBoundsChanged = recordRowBounds,
                    onAvatarClick = handleAvatarClick,
                    onChatClick = handleChatClick,
                    onChatLongClick = handleLongClick
                )
                }
              }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = contentTopPad)
                    .onGloballyPositioned { coords ->
                        overlayOriginInRoot = coords.positionInRoot()
                        overlaySizePx = coords.size
                    }
            ) {
                val activeSingle = if (currentTab in listOf(0, 1, 2, 4, 6) && chatSelectionState.multiSelectedJids.isEmpty()) {
                    liveSingleSelectedChat
                } else {
                    null
                }
                SideEffect {
                    val jid = activeSingle?.jid
                    if (activeRowJid.value != jid) {
                        activeRowJid.value = jid
                        activeRowBounds.value = jid?.let { rowBoundsInRoot[it] }
                    }
                }
                FloatingChatSelectionMenuOverlay(
                    targetChat = activeSingle,
                    rowBoundsInRoot = activeSingle?.let { active ->
                        activeRowBounds.value.takeIf { activeRowJid.value == active.jid } ?: rowBoundsInRoot[active.jid]
                    },
                    overlayOriginInRoot = overlayOriginInRoot,
                    overlaySizePx = overlaySizePx,
                    backdropState = backdropState,
                    classicMode = stealth.classicFlatLook,
                    onDismiss = { chatSelectionState = ChatSelectionState() },
                    onTogglePin = { viewModel.togglePinChat(it) },
                    onToggleMute = { viewModel.muteChats(listOf(it.jid), !it.isMuted) },
                    onToggleUnread = { viewModel.setChatsUnreadLocal(listOf(it.jid), it.unreadCount == 0) },
                    onToggleArchive = { viewModel.archiveChats(listOf(it.jid), !it.isArchived) },
                    onToggleFavorite = { viewModel.toggleFavoriteChat(it) },
                    onQuickControls = { quickControlsChatTarget = it },
                    onOpenInfo = {
                        if (it.jid.endsWith("@newsletter", ignoreCase = true)) {
                            onOpenContactInfo(it.jid)
                        } else {
                            quickContactTarget = it
                        }
                    },
                    onDeleteChat = { pendingDeleteJids = listOf(it.jid) }
                )
            }
        }
    }
    }

    quickContactChat?.let { target ->
        val cachedBio = remember(target.jid, target.aboutText, allContacts) {
            target.aboutText.takeIf { it.isNotBlank() }
                ?: allContacts.firstOrNull { it.jid == target.jid }?.aboutText.orEmpty()
        }
        QuickContactDialog(
            chat = target,
            aboutOverride = if (stealth.alwaysShowContactBio) cachedBio else "",
            onDismiss = { quickContactTarget = null },
            onOpenChat = { onOpenChat(target.jid) },
            onOpenInfo = {
                val jid = target.jid
                quickContactTarget = null
                onOpenContactInfo(jid)
            },
            onAudioCall = {
                val safeTitle = target.name.ifBlank { target.jid.substringBefore("@") }
                quickContactTarget = null
                launchHomeCall(target.jid, safeTitle, target.avatarPath, false)
            },
            onVideoCall = {
                val safeTitle = target.name.ifBlank { target.jid.substringBefore("@") }
                quickContactTarget = null
                launchHomeCall(target.jid, safeTitle, target.avatarPath, true)
            },
            onRequestFullAvatar = { viewModel.requestFullProfilePicture(target.jid) },
            onSaveAvatar = {
                val safeName = target.name.ifBlank { target.jid.substringBefore("@") }
                viewModel.exportMediaToGallery(target.avatarPath, "${safeName}_avatar.jpg", "image/jpeg")
            }
        )
    }

    if (showHomeAppearanceSheet) {
        HomeAppearanceSheet(onDismiss = { showHomeAppearanceSheet = false })
    }

    if (messageNumberOpen) {
        MessageNumberDialog(
            onDismiss = { messageNumberOpen = false },
            onOpen = { jid ->
                messageNumberOpen = false
                onOpenChat(jid)
            }
        )
    }

    if (statusPrivacyOpen) {
        AlertDialog(
            onDismissRequest = { statusPrivacyOpen = false },
            containerColor = colors.elevatedBar,
            title = { Text(stringResource(R.string.status_privacy_button), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.status_post_audience_note), color = colors.textSecondary, fontSize = WuppTextSize.Body) },
            confirmButton = {
                TextButton(onClick = { statusPrivacyOpen = false }) { Text(stringResource(R.string.common_done), color = colors.brightGreen) }
            }
        )
    }

    AnimatedVisibility(
        visible = modsOpen,
        enter = if (isReducedMotion) fadeIn() else slideInHorizontally { it } + fadeIn(),
        exit = if (isReducedMotion) fadeOut() else slideOutHorizontally { it } + fadeOut()
    ) {
        ModsScreen(
            viewModel = viewModel,
            ownName = ownPushName,
            links = ModsLinks(
                allThemes = { showThemePickerDialog = true },
                history = {
                    messageHistoryChatFilter = null
                    showMessageHistorySheet = true
                },
                vault = { showMediaVaultSheet = true },
                stickers = { showStickerStudioDialog = true },
                editTabs = { showNavBarEditor = true },
                multiSend = { showMultiSendComposer = true },
                scheduled = { showScheduledSheet = true },
                feedback = { activeFeedbackType = it }
            ),
            onClose = { modsOpen = false }
        )
    }

    if (showLockedChatsPinPrompt) {
        var pinAttempt by remember { mutableStateOf("") }
        var pinErr by remember { mutableStateOf<String?>(null) }
        val wrongMsg = stringResource(R.string.applock_wrong_pin)
        val colors = LocalWaColors.current
        AlertDialog(
            onDismissRequest = { showLockedChatsPinPrompt = false },
            containerColor = colors.elevatedBar,
            title = {
                Text(
                    text = stringResource(R.string.applock_prompt_title),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinAttempt,
                        onValueChange = { raw ->
                            pinErr = null
                            val clean = raw.filter { it.isDigit() }.take(8)
                            pinAttempt = clean
                            if (clean.length >= 4 && AppLockManager.verifyCustomPin(clean)) {
                                viewModel.setLockedChatsRevealed(true)
                                showLockedChatsPinPrompt = false
                            }
                        },
                        label = { Text(stringResource(R.string.applock_pin_enter_label)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!pinErr.isNullOrBlank()) {
                        Text(pinErr.orEmpty(), color = colors.antiDeleteRed, fontSize = WuppTextSize.Label)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showLockedChatsPinPrompt = false }) {
                    Text(stringResource(R.string.common_cancel), color = colors.textSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (AppLockManager.verifyCustomPin(pinAttempt)) {
                            viewModel.setLockedChatsRevealed(true)
                            showLockedChatsPinPrompt = false
                        } else {
                            pinErr = wrongMsg
                            pinAttempt = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentGreen)
                ) {
                    Text(stringResource(R.string.applock_unlock_button), color = colors.accentGreen.contrastingContentColor())
                }
            }
        )
    }

    if (showMultiSendComposer) {
        val lockedAnnounce by com.wa.beastclient.core.service.WaRealtimeService.announceLockedGroups.collectAsStateWithLifecycle()
        val hiddenLocked by viewModel.hiddenLockedJids.collectAsStateWithLifecycle()
        com.wa.beastclient.ui.components.MultiSendComposerDialog(
            allChats = remember(allChats, hiddenLocked) { allChats.filter { it.jid !in hiddenLocked } },
            announceLockedGroups = lockedAnnounce,
            colors = colors,
            onDismiss = { showMultiSendComposer = false },
            onSend = { targets, text -> viewModel.sendTextToMany(targets, text) }
        )
    }

    if (confirmClearCalls) {
        AlertDialog(
            onDismissRequest = { confirmClearCalls = false },
            containerColor = colors.elevatedBar,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text(stringResource(R.string.home_clear_calls_title)) },
            text = { Text(stringResource(R.string.home_clear_calls_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearCalls = false
                    viewModel.clearCallHistory()
                }) { Text(stringResource(R.string.home_clear_calls_confirm), color = colors.antiDeleteRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearCalls = false }) {
                    Text(stringResource(R.string.common_cancel), color = colors.textSecondary)
                }
            }
        )
    }

    if (showPairingDialog) {
        LinkCompanionDialog(
            bridgeStatus = bridgeStatus,
            onDismiss = { showPairingDialog = false },
            onPairPhone = { digits, cb -> viewModel.pairWithPhoneNumber(digits, cb) },
            onReconnect = { viewModel.reconnectSocket() }
        )
    }

    AnimatedVisibility(
        visible = showQuickContactPicker,
        enter = slideInHorizontally { it / 5 } + fadeIn(tween(160)),
        exit = slideOutHorizontally { it / 5 } + fadeOut(tween(120))
    ) {
        SelectContactScreen(
            ownJid = bridgeStatus.ownJid,
            chats = allChats,
            contacts = allContacts,
            onBack = { showQuickContactPicker = false },
            onSelectChat = { jid ->
                showQuickContactPicker = false
                onOpenChat(jid)
            },
            onNewGroup = {
                showQuickContactPicker = false
                newGroupOpen = true
            },
            onOpenQrScanner = {
                showQuickContactPicker = false
                contactQrInitialTab = 1
                showContactQrSheet = true
            },
            onFindUsername = { initial ->
                showQuickContactPicker = false
                usernameLookupQuery = initial
            }
        )
    }

    SocialPages(
        viewModel = viewModel,
        chats = allChats,
        channels = channels,
        newCommunity = newCommunityOpen,
        community = communityOpen,
        findChannels = findChannelsOpen && !stealth.hideChannels,
        onNewCommunity = { newCommunityOpen = it },
        onCommunity = { communityOpen = it },
        onFindChannels = { findChannelsOpen = it },
        onOpenChat = onOpenChat
    )

    AnimatedVisibility(
        visible = starredOpen,
        enter = slideInHorizontally { it / 5 } + fadeIn(tween(160)),
        exit = slideOutHorizontally { it / 5 } + fadeOut(tween(120))
    ) {
        val starred by remember { viewModel.observeStarredMessages() }.collectAsStateWithLifecycle(initialValue = null)
        starred?.let { messages ->
            StarredScreen(
                messages = messages,
                chats = allChats,
                preview = { m -> chatPreviewBase(ChatEntity(jid = m.chatJid, name = "", lastMessagePreview = m.body, lastMessageType = m.msgType)) },
                time = { com.wa.beastclient.ui.components.formatChatListTime(it) },
                onBack = { starredOpen = false },
                onOpen = { m ->
                    ChatJumpRequest.target = m.chatJid to m.id
                    onOpenChat(m.chatJid)
                }
            )
        }
    }

    AnimatedVisibility(
        visible = newGroupOpen,
        enter = slideInHorizontally { it / 5 } + fadeIn(tween(160)),
        exit = slideOutHorizontally { it / 5 } + fadeOut(tween(120))
    ) {
        NewGroupScreen(
            ownJid = bridgeStatus.ownJid,
            chats = allChats,
            contacts = allContacts,
            onBack = { newGroupOpen = false },
            onCreate = { name, photo, people ->
                val jid = viewModel.createGroup(name, photo, people.map { it.phoneJid ?: it.jid })
                if (jid != null) {
                    newGroupOpen = false
                    onOpenChat(jid)
                }
                jid != null
            }
        )
    }

    usernameLookupQuery?.let { initial ->
        com.wa.beastclient.ui.components.UsernameLookupDialog(
            initialQuery = initial,
            onLookup = { username, key -> viewModel.findByUsername(username, key) },
            onOpenChat = { jid ->
                usernameLookupQuery = null
                onOpenChat(jid)
            },
            onDismiss = { usernameLookupQuery = null }
        )
    }

    if (showHomeLogsViewer) {
        DiagnosticsLogsDialog(
            onDismiss = {
                AppLogManager.dismissCrashNotice(context)
                showHomeLogsViewer = false
            }
        )
    }

    if (showHomeCrashDialog) {
        AlertDialog(
            onDismissRequest = {
                AppLogManager.dismissCrashNotice(context)
                showHomeCrashDialog = false
            },
            containerColor = colors.elevatedBar,
            title = {
                Text(
                    text = stringResource(R.string.ui_home_crash_log_captured),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.ui_home_wupp_saved_a_crash_report),
                    color = colors.textSecondary,
                    fontSize = WuppTextSize.Body
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppLogManager.dismissCrashNotice(context)
                        showHomeCrashDialog = false
                        showHomeLogsViewer = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brightGreen,
                        contentColor = colors.brightGreen.contrastingContentColor()
                    )
                ) {
                    Text(stringResource(R.string.ui_home_view_share_logs))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        AppLogManager.dismissCrashNotice(context)
                        showHomeCrashDialog = false
                    }
                ) {
                    Text(stringResource(R.string.ui_home_dismiss))
                }
            }
        )
    }

    if (showContactQrSheet) {
        val ownAvatarPath = remember(bridgeStatus.ownJid, allChats) {
            val ownUser = bridgeStatus.ownJid.substringBefore("@").substringBefore(":")
            allChats.firstOrNull { ch ->
                !ch.avatarPath.isNullOrBlank() &&
                    ownUser.isNotBlank() &&
                    ch.jid.substringBefore("@").substringBefore(":") == ownUser
            }?.avatarPath
        }
        val ownDisplayChat = remember(bridgeStatus.ownJid, allChats) {
            val ownUser = bridgeStatus.ownJid.substringBefore("@").substringBefore(":")
            allChats.firstOrNull { ch ->
                ownUser.isNotBlank() && ch.jid.substringBefore("@").substringBefore(":") == ownUser
            }
        }
        ContactQrCodeSheet(
            ownJid = bridgeStatus.ownJid,
            ownName = ownDisplayChat?.name.orEmpty(),
            ownPhone = "",
            ownAvatarPath = ownAvatarPath,
            colors = colors,
            initialTab = contactQrInitialTab,
            onDismiss = { showContactQrSheet = false },
            onStartChat = { jid ->
                showContactQrSheet = false
                onOpenChat(jid)
            }
        )
    }

    if (showThemePickerDialog) {
        ThemePickerDialog(
            selectedTheme = stealth.themeMode,
            onSelectTheme = { viewModel.setThemeMode(it) },
            extraContent = {
                com.wa.beastclient.ui.components.StyleStudioSection(
                    iconPack = stealth.iconPack,
                    onSelectIconPack = { viewModel.setIconPack(it) },
                    tickStyle = stealth.tickStyle,
                    onSelectTickStyle = { viewModel.setTickStyle(it) },
                    bubbleStyle = stealth.bubbleStyle,
                    onSelectBubbleStyle = { viewModel.setBubbleStyle(it) },
                    themeMode = stealth.themeMode
                )
            },
            onDismiss = { showThemePickerDialog = false },
            selectedAccent = stealth.accentColor,
            onSelectAccent = { viewModel.setAccentColor(it) },
            pureBlackOled = stealth.pureBlackOled,
            onTogglePureBlackOled = { viewModel.setPureBlackOled(it) },
            dynamicMaterialYou = stealth.dynamicMaterialYou,
            onToggleDynamicMaterialYou = { viewModel.setDynamicMaterialYou(it) },
            bubbleCornerRadiusDp = stealth.bubbleCornerRadiusDp,
            onBubbleCornerRadiusChange = { viewModel.setBubbleCornerRadiusDp(it) },
            bubbleTails = stealth.bubbleTails,
            onToggleBubbleTails = { viewModel.setBubbleTails(it) },
            bubbleTailOnTop = stealth.bubbleTailOnTop,
            onToggleBubbleTailOnTop = { on -> viewModel.updateGlobalStealth { c -> c.copy(bubbleTailOnTop = on) } },
            customOutgoingBubbleArgb = stealth.customOutgoingBubbleArgb,
            customIncomingBubbleArgb = stealth.customIncomingBubbleArgb,
            onCustomBubbleColorsChange = { outArgb, inArgb -> viewModel.setCustomBubbleColors(outArgb, inArgb) },
            selectedFontStyle = stealth.fontStyle,
            hasImportedFont = stealth.customFontPath.isNotBlank(),
            onSelectFontStyle = { viewModel.setFontStyle(it) },
            onImportCustomFontUri = { viewModel.importCustomFontFromUri(it) }
        )
    }

    if (showMessageHistorySheet) {
        LaunchedEffect(deletedHistory, editedHistory) {
            val histJids = (deletedHistory + editedHistory)
                .asSequence()
                .filter { !it.isFromMe }
                .map { it.senderJid }
                .filter { it.contains("@") }
                .distinct()
                .toList()
            if (histJids.isNotEmpty()) viewModel.resolveParticipantsLocally(histJids)
        }
        MessageHistorySheet(
            deletedMessages = deletedHistory,
            editedMessages = editedHistory,
            allEdits = allEditsHistory,
            chats = allChats,
            initialChatJid = messageHistoryChatFilter,
            onJumpToChat = { targetJid -> onOpenChat(targetJid) },
            onDeleteEntry = { viewModel.deleteMessageHistoryItem(it) },
            onClearAll = { scoped -> viewModel.clearAllMessageHistory(scoped) },
            onDismiss = {
                showMessageHistorySheet = false
                messageHistoryChatFilter = null
            },
            participantMeta = participantMeta,
            contacts = allContacts,
            ownJid = bridgeStatus.ownJid,
            ownLid = bridgeStatus.ownLid
        )
    }

    chatListEditor?.let { (editing, fromGroupsTab) ->
        val tabGroupMode: Boolean? = when {
            fromGroupsTab && stealth.separateGroupsAndChats -> true
            stealth.separateGroupsAndChats -> false
            else -> null
        }
        val pickable = remember(allChats, tabGroupMode) {
            allChats.filter {
                !it.jid.endsWith("@newsletter") &&
                    !it.jid.endsWith("@broadcast") &&
                    !it.isCommunityParent &&
                    !it.isPhantomEmptyDm() &&
                    (tabGroupMode == null || it.isGroup == tabGroupMode)
            }
        }
        ChatListEditorSheet(
            existing = editing,
            chats = pickable,
            titleFor = { chatListTitle(it) },
            avatar = { chat ->
                ContactAvatar(
                    jid = chat.jid,
                    avatarPath = chat.avatarPath,
                    isGroup = chat.isGroup,
                    size = 40.dp,
                    hideAvatar = stealth.hidesDpsIn(chat.jid)
                )
            },
            onSave = { name, jids ->
                if (editing == null) {
                    viewModel.createChatList(name, jids, groupsTab = fromGroupsTab && stealth.separateGroupsAndChats)
                } else {
                    viewModel.updateChatList(editing.id, name, jids)
                }
                chatListEditor = null
            },
            onDelete = {
                editing?.let { viewModel.deleteChatList(it.id) }
                chatListEditor = null
            },
            onDismiss = { chatListEditor = null },
            onMuteAll = editing?.let { list ->
                { muted -> viewModel.muteChatList(list.chatJids, muted) }
            }
        )
    }

    if (showMediaVaultSheet) {
        MediaVaultSheet(
            viewOnceMessages = voVault,
            statuses = statuses,
            vaultLockEnabled = stealth.vaultLockEnabled,
            appLockConfig = appLockConfig,
            onToggleVaultLock = { viewModel.setVaultLockEnabled(it) },
            onExportFileToGallery = { file, name, mime ->
                viewModel.exportMediaToGallery(file.absolutePath, name, mime)
            },
            onDeleteFiles = { viewModel.deleteVaultFiles(it) },
            onDismiss = { showMediaVaultSheet = false }
        )
    }

    if (showScheduledSheet) {
        com.wa.beastclient.ui.components.ScheduledMessagesSheet(
            colors = colors,
            onDismiss = { showScheduledSheet = false },
            onOpenComposer = { jid, title ->
                editingScheduledMessage = null
                scheduleDialogChatJid = jid
                scheduleDialogChatTitle = title
                showScheduleDialog = true
            },
            onEditMessage = { msg ->
                editingScheduledMessage = msg
                scheduleDialogChatJid = msg.chatJid
                scheduleDialogChatTitle = msg.chatTitle
                showScheduleDialog = true
            },
            onPauseMessage = { viewModel.pauseScheduledMessage(it) },
            onResumeMessage = { viewModel.resumeScheduledMessage(it) },
            onDeleteMessage = { viewModel.deleteScheduledMessage(it) },
            onRetryMessage = { viewModel.retryScheduledMessage(it) }
        )
    }

    if (showScheduleDialog) {
        com.wa.beastclient.ui.components.ScheduleMessageDialog(
            chatJid = scheduleDialogChatJid,
            chatTitle = scheduleDialogChatTitle,
            initialMessage = editingScheduledMessage,
            colors = colors,
            onDismiss = {
                showScheduleDialog = false
                editingScheduledMessage = null
            },
            onSave = { msg ->
                if (editingScheduledMessage != null) {
                    viewModel.updateScheduledMessage(msg)
                } else {
                    viewModel.scheduleMessage(msg)
                }
                showScheduleDialog = false
                editingScheduledMessage = null
            }
        )
    }

    if (showStickerStudioDialog) {
        StickerStudioDialog(
            canSendNow = false,
            onSaveToPack = { bmp, label -> viewModel.saveCustomSticker(bmp, label) },
            onDismiss = { showStickerStudioDialog = false }
        )
    }

    if (showAccountSwitcherSheet) {
        val accounts by viewModel.accounts.collectAsStateWithLifecycle()
        val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
        val isSwitchingAccount by viewModel.isSwitchingAccount.collectAsStateWithLifecycle()
        AccountSwitcherSheet(
            accounts = accounts,
            activeAccountId = activeAccountId,
            isSwitching = isSwitchingAccount,
            onSelectAccount = { viewModel.switchAccount(it) },
            onAddAccount = { viewModel.addAndSwitchAccount(it) },
            onRenameAccount = { id, label -> viewModel.renameAccount(id, label) },
            onRemoveAccount = { viewModel.removeInactiveAccount(it) },
            onDismiss = { showAccountSwitcherSheet = false }
        )
    }

    quickControlsChatTarget?.let { target ->
        val liveTarget = remember(target.jid, allChats, localPins) {
            (allChats.firstOrNull { it.jid == target.jid } ?: target)
                .withLocalPins(localPins, WaRealtimeService.persistedLidToPn)
        }
        val effectivePrivacy by remember(liveTarget.jid) {
            viewModel.observeEffectivePrivacy(liveTarget.jid)
        }.collectAsStateWithLifecycle(initialValue = null)
        val chatSavedCount = remember(deletedHistory, editedHistory, liveTarget.jid) {
            (deletedHistory.asSequence().filter { it.chatJid == liveTarget.jid }.map { it.id } +
                editedHistory.asSequence().filter { it.chatJid == liveTarget.jid }.map { it.id }).toSet().size
        }
        PerChatQuickControlsSheet(
            chat = liveTarget,
            chatJid = liveTarget.jid,
            effectivePrivacy = effectivePrivacy,
            stealthConfig = stealth,
            savedHistoryCount = chatSavedCount,
            onSavePrivacyOverride = { r, p, t -> viewModel.saveChatPrivacyOverride(liveTarget.jid, r, p, t) },
            onClearPrivacyOverride = { viewModel.clearChatPrivacyOverride(liveTarget.jid) },
            onSetGalleryVisibility = { viewModel.setChatMediaVisibility(liveTarget.jid, it) },
            onTogglePin = { viewModel.togglePinChat(liveTarget) },
            onToggleMute = { viewModel.muteChats(listOf(liveTarget.jid), !liveTarget.isMuted) },
            onToggleFavorite = { viewModel.toggleFavoriteChat(liveTarget) },
            onToggleLock = { viewModel.setChatLock(liveTarget.jid, !liveTarget.isLocked) },
            onOpenWallpaper = { quickControlsWallpaperChat = liveTarget },
            onOpenChatHistory = {
                messageHistoryChatFilter = liveTarget.jid
                showMessageHistorySheet = true
            },
            onSetHideChatNames = { enabled -> viewModel.setChatHideNames(liveTarget.jid, enabled) },
            onSetHideChatDps = { enabled -> viewModel.setChatHideDps(liveTarget.jid, enabled) },
            onSetTextDirection = { mode -> viewModel.setPerChatTextDirection(liveTarget.jid, mode) },
            onSetHideChatNamesAndDps = { enabled -> viewModel.setChatHideNamesAndDps(liveTarget.jid, enabled) },
            onSetKeepHistory = { keep -> viewModel.setChatKeepsHistory(liveTarget.jid, keep) },
            onDismiss = { quickControlsChatTarget = null }
        )
    }

    quickControlsWallpaperChat?.let { target ->
        val effectiveWp = remember(target.jid, stealth) {
            StealthMatrixManager.resolveChatWallpaper(target.jid, cfg = stealth)
        }
        val hasWpOverride = remember(target.jid, stealth) {
            StealthMatrixManager.hasChatWallpaperOverride(target.jid, cfg = stealth)
        }
        WallpaperPickerDialog(
            currentUri = stealth.chatWallpaperUri,
            currentDim = stealth.chatWallpaperDim,
            showDoodleOnPresets = stealth.chatWallpaperShowDoodle,
            currentScale = stealth.chatWallpaperScale,
            currentOffsetX = stealth.chatWallpaperOffsetX,
            currentOffsetY = stealth.chatWallpaperOffsetY,
            onSelectUri = { viewModel.setChatWallpaper(it) },
            onPickCustomImage = { viewModel.importChatWallpaperFromUri(it) },
            onDimChange = { viewModel.setChatWallpaperDim(it) },
            onToggleDoodle = { viewModel.setChatWallpaperShowDoodle(it) },
            onPositionChange = { s, ox, oy -> viewModel.setChatWallpaperPosition(s, ox, oy) },
            onDismiss = { quickControlsWallpaperChat = null },
            chatTitle = target.name.ifBlank { target.jid.substringBefore("@") },
            hasChatOverride = hasWpOverride,
            chatUri = effectiveWp.uri,
            chatDim = effectiveWp.dim,
            chatShowDoodle = effectiveWp.showDoodle,
            chatScale = effectiveWp.scale,
            chatOffsetX = effectiveWp.offsetXFraction,
            chatOffsetY = effectiveWp.offsetYFraction,
            onSelectChatUri = { viewModel.setPerChatWallpaper(target.jid, it) },
            onPickChatCustomImage = { viewModel.importPerChatWallpaperFromUri(target.jid, it) },
            onChatDimChange = { viewModel.setPerChatWallpaperDim(target.jid, it) },
            onToggleChatDoodle = { viewModel.setPerChatWallpaperShowDoodle(target.jid, it) },
            onChatPositionChange = { s, ox, oy -> viewModel.setPerChatWallpaperPosition(target.jid, s, ox, oy) },
            onResetChatToGlobal = { viewModel.clearPerChatWallpaper(target.jid) }
        )
    }

    statusComposerInitialMode?.let { mode ->
        StatusComposerSheet(
            initialMode = mode,
            onDismiss = { statusComposerInitialMode = null }
        )
    }
    statusToRepost?.let { status ->
        StatusComposerSheet(initialMode = StatusComposerMode.MEDIA, repost = status, onDismiss = { statusToRepost = null })
    }

    activeStatusViewer?.let { st ->
        val myStatusLabel = stringResource(R.string.status_my_status)
        val lockedSenderOrder = remember(st.id) {
            val (_, initialContacts) = partitionOwnAndContactStatuses(statuses, bridgeStatus.ownJid, filterExpired = true, keepWindowMs = StealthMatrixManager.statusKeepWindowMs(stealth.statusKeepHours))
            buildContactStatusSummaries(initialContacts, com.wa.beastclient.core.service.LocallySeenStatuses.ids.value).map { it.senderKey }
        }
        val preferPhonebookStatusNames = stealth.preferPhonebookContactNames
        // Only muted people play after a muted one, and only the others after the rest.
        val mutedAtOpen = remember(st.id) { MutedStatuses.people.value }
        val statusGroups = remember(statuses, allChats, allContacts, preferPhonebookStatusNames, bridgeStatus.ownJid, myStatusLabel, st.id, lockedSenderOrder) {
            val (chatsByJid, chatsByUser) = buildStatusChatLookup(allChats)
            val (contactsByJid, contactsByUser) = buildStatusContactLookup(allContacts)
            val (ownStatuses, contactStatuses) = partitionOwnAndContactStatuses(statuses, bridgeStatus.ownJid, filterExpired = true, keepWindowMs = StealthMatrixManager.statusKeepWindowMs(stealth.statusKeepHours))
            val viewedOwn = isOwnStatusSender(st.senderJid, bridgeStatus.ownJid)

            fun toStatusGroup(senderJid: String, items: List<StatusEntity>, isOwn: Boolean): StatusGroup {
                val sortedItems = items.sortedBy { it.timestamp }
                val senderChat = resolveStatusSenderChat(senderJid, chatsByJid, chatsByUser)
                val firstItem = sortedItems.firstOrNull()
                return StatusGroup(
                    senderJid = senderJid,
                    senderName = if (isOwn) {
                        myStatusLabel
                    } else {
                        // #568: the same saved contact name the status list shows.
                        val nameJid = firstItem?.senderJid ?: senderJid
                        val norm = normalizeStatusSenderJid(nameJid)
                        resolveStatusDisplayName(
                            senderJid = nameJid,
                            storedName = firstItem?.senderName.orEmpty(),
                            senderChat = senderChat,
                            senderContact = contactsByJid[nameJid] ?: contactsByJid[norm]
                                ?: contactsByUser[norm.substringBefore("@").trim()],
                            preferPhonebookNames = preferPhonebookStatusNames
                        )
                    },
                    senderAvatarPath = senderChat?.avatarPath,
                    items = sortedItems,
                    isOwn = isOwn
                )
            }

            if (viewedOwn) {
                val ownItems = ownStatuses.ifEmpty { listOf(st) }
                listOf(toStatusGroup(normalizeStatusSenderJid(st.senderJid), ownItems, isOwn = true))
            } else {
                val openedMuted = MutedStatuses.isMuted(mutedAtOpen, st.senderJid)
                val bySender = contactStatuses
                    .filter { MutedStatuses.isMuted(mutedAtOpen, it.senderJid) == openedMuted }
                    .groupBy { normalizeStatusSenderJid(it.senderJid) }
                val rankBySender = lockedSenderOrder.withIndex().associate { it.value to it.index }
                val groupsList = bySender.entries
                    .sortedBy { (senderJid, _) -> rankBySender[senderJid] ?: Int.MAX_VALUE }
                    .map { (senderJid, items) ->
                        toStatusGroup(senderJid, items, isOwn = false)
                    }
                groupsList.ifEmpty {
                    val normSender = normalizeStatusSenderJid(st.senderJid)
                    listOf(toStatusGroup(normSender, listOf(st), isOwn = false))
                }
            }
        }
        val initialGroupIdx = remember(statusGroups, st.senderJid) {
            val targetSender = normalizeStatusSenderJid(st.senderJid)
            statusGroups.indexOfFirst { it.senderJid == targetSender || it.senderJid == st.senderJid }.coerceAtLeast(0)
        }
        val initialStoryIdx = remember(statusGroups, initialGroupIdx, st.id) {
            statusGroups.getOrNull(initialGroupIdx)?.items?.indexOfFirst { it.id == st.id }?.coerceAtLeast(0) ?: 0
        }
        val viewerChatLookup = remember(allChats) { buildStatusChatLookup(allChats) }
        FullScreenStatusViewer(
            groups = statusGroups,
            initialGroupIndex = initialGroupIdx,
            initialStoryIndex = initialStoryIdx,
            downloadingStatusIds = downloadingMediaIds,
            failedStatusIds = failedMediaIds,
            onRequestDownload = { target ->
                viewModel.requestStatusMediaDownload(target, userInitiated = true)
            },
            onStatusViewed = { viewed ->
                viewModel.markStatusViewed(viewed)
            },
            onDismiss = { activeStatusViewer = null },
            onOpenSenderProfile = { senderJid ->
                if (senderJid.isNotBlank() && !isOwnStatusSender(senderJid, bridgeStatus.ownJid)) {
                    val resolved = allChats.firstOrNull { it.jid == senderJid }
                        ?: statusGroups.firstOrNull { it.senderJid == senderJid }?.let { g ->
                            ChatEntity(jid = senderJid, name = g.senderName, avatarPath = g.senderAvatarPath)
                        }
                    if (resolved != null) {
                        activeStatusViewer = null
                        quickContactTarget = resolved
                    }
                }
            },
            onSaveToGallery = { target ->
                val ext = if (target.mimeType.contains("mp4", ignoreCase = true)) "mp4" else "png"
                viewModel.exportMediaToGallery(
                    target.localMediaPath,
                    "WA_Status_${target.id}.$ext",
                    target.mimeType.ifBlank { "image/png" }
                )
            },
            onReply = { target ->
                if (target.senderJid.isNotBlank() && !isOwnStatusSender(target.senderJid, bridgeStatus.ownJid)) {
                    onOpenChat(target.senderJid)
                }
            },
            onSendReply = { target, text ->
                if (target.senderJid.isNotBlank() && !isOwnStatusSender(target.senderJid, bridgeStatus.ownJid)) {
                    viewModel.sendStatusReply(target, text)
                }
            },
            onSendReaction = { target, emoji ->
                if (target.senderJid.isNotBlank() && !isOwnStatusSender(target.senderJid, bridgeStatus.ownJid)) {
                    viewModel.sendStatusReaction(target, emoji)
                }
            },
            onAddStatus = { statusComposerInitialMode = StatusComposerMode.MEDIA },
            onRepost = { statusToRepost = it },
            viewersFor = { statusId -> viewModel.observeStatusViewers(statusId) },
            viewerIdentityFor = { viewer ->
                val (byJid, byUser) = viewerChatLookup
                val chat = resolveStatusSenderChat(viewer.jid, byJid, byUser)
                val contact = allContacts.firstOrNull { it.jid == viewer.jid }
                StatusViewerIdentity(
                    name = resolveStatusDisplayName(
                        senderJid = viewer.jid,
                        storedName = viewer.storedName,
                        senderChat = chat,
                        senderContact = contact
                    ),
                    avatarPath = chat?.avatarPath
                )
            }
        )
    }

    activeVaultViewer?.let { msg ->
        val chatName = remember(allChats, msg.chatJid, msg.senderName) {
            allChats.firstOrNull { it.jid == msg.chatJid }?.name ?: msg.senderName
        }
        FullScreenMediaViewer(
            msg = msg,
            senderDisplayName = chatName,
            onDismiss = { activeVaultViewer = null },
            onSaveToGallery = { item ->
                val ext = if (item.mimeType.contains("mp4", ignoreCase = true)) "mp4" else "png"
                viewModel.exportMediaToGallery(
                    item.localMediaPath,
                    "WA_ViewOnce_${item.id}.$ext",
                    item.mimeType.ifBlank { "image/png" }
                )
            },
            onReply = { item ->
                if (item.chatJid.isNotBlank()) {
                    onOpenChat(item.chatJid)
                }
            }
        )
    }

    activeFeedbackType?.let { fbType ->
        GitHubFeedbackDialog(
            initialType = fbType,
            onDismiss = { activeFeedbackType = null }
        )
    }

    if (pendingDeleteJids.isNotEmpty()) {
        val count = pendingDeleteJids.size
        val hasSyncableChats = pendingDeleteJids.any { !it.endsWith("@newsletter") && !it.endsWith("@broadcast") }
        var alsoDeleteOnWhatsApp by remember(pendingDeleteJids) { mutableStateOf(hasSyncableChats) }
        AlertDialog(
            onDismissRequest = { pendingDeleteJids = emptyList() },
            title = { Text(if (count == 1) appString(R.string.home_delete_this_chat) else appString(R.string.home_delete_chats, count)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (alsoDeleteOnWhatsApp && hasSyncableChats) {
                            if (count == 1) appString(R.string.home_delete_chat_sync_one) else appString(R.string.home_delete_chat_sync_many)
                        } else {
                            if (count == 1) appString(R.string.home_delete_chat_local_one) else appString(R.string.home_delete_chat_local_many)
                        }
                    )
                    if (hasSyncableChats) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { alsoDeleteOnWhatsApp = !alsoDeleteOnWhatsApp },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = alsoDeleteOnWhatsApp,
                                onCheckedChange = { alsoDeleteOnWhatsApp = it }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.ui_home_also_delete_on_whatsapp),
                                fontSize = WuppTextSize.Body,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteChats(pendingDeleteJids, syncToWhatsApp = alsoDeleteOnWhatsApp && hasSyncableChats)
                        pendingDeleteJids = emptyList()
                        chatSelectionState = ChatSelectionState()
                    }
                ) {
                    Text(stringResource(R.string.chat_peek_delete), color = colors.antiDeleteRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteJids = emptyList() }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (showHomeCallingSetupDialog) {
        CallingSetupDialog(
            ownJid = bridgeStatus.ownJid,
            stealth = stealth,
            onDismiss = { showHomeCallingSetupDialog = false }
        )
    }

    AnimatedVisibility(
        visible = peekChat != null,
        enter = fadeIn(animationSpec = tween(durationMillis = if (isReducedMotion) 0 else 180)),
        exit = fadeOut(animationSpec = tween(durationMillis = if (isReducedMotion) 0 else 140))
    ) {
        lastPeekChat?.let { activePeek ->
            val recentPeekMessages by remember(activePeek.jid) {
                viewModel.observeRecentMessages(activePeek.jid, limit = 20)
            }.collectAsStateWithLifecycle(initialValue = emptyList())
            ChatPeekPopupOverlay(
                chat = activePeek,
                recentMessagesDescending = recentPeekMessages,
                showSeconds = showSeconds,
                backdropState = backdropState,
                classicMode = stealth.classicFlatLook,
                onDismiss = { peekChatTarget = null },
                onOpenChat = {
                    val jid = activePeek.jid
                    peekChatTarget = null
                    onOpenChat(jid)
                },
                onToggleUnread = {
                    viewModel.setChatsUnreadLocal(listOf(activePeek.jid), activePeek.unreadCount == 0)
                },
                onTogglePin = { viewModel.togglePinChat(activePeek) },
                onToggleMute = { viewModel.muteChats(listOf(activePeek.jid), !activePeek.isMuted) },
                onToggleFavorite = { viewModel.toggleFavoriteChat(activePeek) },
                onToggleArchive = { viewModel.archiveChats(listOf(activePeek.jid), !activePeek.isArchived) },
                onSelectChat = {
                    chatSelectionState = ChatSelectionState(singleTarget = activePeek)
                },
                onQuickControls = {
                    peekChatTarget = null
                    quickControlsChatTarget = activePeek
                },
                onDeleteChat = {
                    peekChatTarget = null
                    pendingDeleteJids = listOf(activePeek.jid)
                }
            )
        }
    }
}

/**
 * Material FABs only take a click. This watches the button's presses and runs [onLongPress]
 * after the usual hold time; the returned click handler then skips the tap that ends that hold.
 */
@Composable
private fun rememberFabClickWithLongPress(
    interactionSource: MutableInteractionSource,
    onLongPress: () -> Unit,
    onClick: () -> Unit
): () -> Unit {
    val holdMs = LocalViewConfiguration.current.longPressTimeoutMillis
    val latestLongPress by rememberUpdatedState(onLongPress)
    val latestClick by rememberUpdatedState(onClick)
    val longPressFired = remember { booleanArrayOf(false) }
    LaunchedEffect(interactionSource, holdMs) {
        var holdJob: Job? = null
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    holdJob?.cancel()
                    longPressFired[0] = false
                    holdJob = launch {
                        delay(holdMs)
                        longPressFired[0] = true
                        latestLongPress()
                    }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> holdJob?.cancel()
            }
        }
    }
    return remember {
        {
            if (longPressFired[0]) longPressFired[0] = false else latestClick()
        }
    }
}

/** How solid the search field and small circles stay over a Home wallpaper (#461). */
private const val HOME_WALLPAPER_SURFACE_ALPHA = 0.55f

/** How long Home must sit without list changes before the top chats are pre-loaded. */
private const val HOME_IDLE_PREWARM_DELAY_MS = 1_500L

@Composable
internal fun IosInlineSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = appString(R.string.ui_home_appearance_search),
    modifier: Modifier = Modifier,
    /** Spacing of the stock Chats list, where the filters sit right below. */
    stockSpacing: Boolean = false
) {
    val colors = LocalWaColors.current
    val standard = LocalStandardLook.current
    val solidFill = when {
        standard -> colors.pillInactiveBg
        colors.isDark -> Color(0xFF1C1C1E)
        else -> Color(0xFFEBEBF0)
    }
    // Let the Home wallpaper show through instead of a solid block (#461).
    val fill = if (LocalHomeWallpaperOn.current) solidFill.copy(alpha = HOME_WALLPAPER_SURFACE_ALPHA) else solidFill
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (stockSpacing) Modifier.padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 17.dp)
                else Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            .height(if (standard) 48.dp else 40.dp)
            .clip(if (standard) CircleShape else RoundedCornerShape(WuppRadius.Medium))
            .background(fill)
            .padding(horizontal = if (standard) 13.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = appString(R.string.ui_home_appearance_search),
            tint = colors.textSecondary,
            modifier = Modifier.size(if (standard) 22.dp else 18.dp)
        )
        Spacer(modifier = Modifier.width(if (standard) 10.dp else 8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = colors.textPrimary, fontSize = WuppTextSize.Title),
            cursorBrush = SolidColor(colors.brightGreen),
            decorationBox = { innerTextField ->
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = colors.textSecondary,
                        fontSize = WuppTextSize.Title
                    )
                }
                innerTextField()
            },
            modifier = Modifier.weight(1f)
        )
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(colors.textSecondary.copy(alpha = 0.28f))
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = appString(R.string.ui_home_clear_search),
                    tint = colors.appSurface,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun CallsTab(
    ownJid: String,
    stealth: GlobalStealthConfig,
    callLogs: List<MessageEntity>,
    allChats: List<ChatEntity>,
    allContacts: List<ContactEntity>,
    hiddenLockedJids: Set<String> = emptySet(),
    searchQuery: String,
    onSearchChange: (String) -> Unit = {},
    listState: LazyListState,
    bottomPadding: Dp,
    showSeconds: Boolean,
    onOpenChat: (String) -> Unit,
    onStartCall: (peerJid: String, peerName: String, avatarPath: String?, isVideo: Boolean) -> Unit,
    onNewCallClick: () -> Unit = {},
    onOpenCallingSettings: () -> Unit
) {
    val colors = LocalWaColors.current
    val use24Hour = LocalWuppUse24Hour.current
    val isCallingReady = stealth.callBackendMode != CallBackendMode.OFF
    // 0 = all, 1 = missed, 2 = favourites
    var callFilter by remember { mutableIntStateOf(0) }

    AnimatedContent(
        targetState = isCallingReady,
        transitionSpec = {
            fadeIn(animationSpec = tween(durationMillis = 220)) togetherWith
                fadeOut(animationSpec = tween(durationMillis = 160))
        },
        label = "calls_tab_setup_or_list"
    ) { ready ->
        if (!ready) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        top = 14.dp,
                        end = 16.dp,
                        bottom = bottomPadding + 18.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CallingSetupCard(
                    ownJid = ownJid,
                    stealth = stealth,
                    showCloseButton = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            return@AnimatedContent
        }

        val chatLookup = remember(allChats) {
            val map = HashMap<String, ChatEntity>(allChats.size * 2)
            for (ch in allChats) {
                map[ch.jid] = ch
                val bare = ch.jid.substringBefore("@").substringBefore(":")
                if (bare.isNotBlank() && bare !in map) {
                    map[bare] = ch
                }
            }
            map
        }
        val contactLookup = remember(allContacts) {
            val map = HashMap<String, ContactEntity>(allContacts.size * 2)
            for (c in allContacts) {
                map[c.jid] = c
                val bare = c.jid.substringBefore("@").substringBefore(":")
                if (bare.isNotBlank() && bare !in map) {
                    map[bare] = c
                }
            }
            map
        }

        val normalizedQuery = searchQuery.trim().lowercase()
        val queryDigits = remember(searchQuery) { searchQuery.filter { it.isDigit() } }

        val visibleLogs = remember(callLogs, hiddenLockedJids) {
            if (hiddenLockedJids.isEmpty()) callLogs
            else callLogs.filter { log ->
                val bare = log.chatJid.substringBefore("@").substringBefore(":")
                log.chatJid !in hiddenLockedJids && bare !in hiddenLockedJids
            }
        }

        val filteredLogs = remember(visibleLogs, chatLookup, contactLookup, normalizedQuery, queryDigits) {
            if (normalizedQuery.isEmpty()) visibleLogs
            else visibleLogs.filter { log ->
                val bare = log.chatJid.substringBefore("@").substringBefore(":")
                val peerName = chatLookup[log.chatJid]?.name?.ifBlank { null }
                    ?: chatLookup[bare]?.name?.ifBlank { null }
                    ?: contactLookup[log.chatJid]?.name?.ifBlank { null }
                    ?: contactLookup[bare]?.name?.ifBlank { null }
                    ?: log.senderName.ifBlank { bare }
                peerName.lowercase().contains(normalizedQuery) ||
                    log.chatJid.lowercase().contains(normalizedQuery) ||
                    (queryDigits.length >= 3 && bare.contains(queryDigits))
            }
        }

        // One entry per person (hidden-number and phone records joined). With no search, only
        // people the user knows are offered; strangers from groups show up only when searched.
        val callDirectory = remember(allChats, allContacts, hiddenLockedJids, ownJid) {
            ContactDirectory.build(
                contacts = allContacts,
                chats = allChats,
                ownJid = ownJid,
                lidToPn = HashMap(WaRealtimeService.persistedLidToPn),
                skipJid = { jid -> jid in hiddenLockedJids || jid.substringBefore("@") in hiddenLockedJids }
            ).sortedWith(contactPickerOrder)
        }
        val callableContacts = remember(callDirectory, normalizedQuery, queryDigits) {
            val narrowed = if (normalizedQuery.isEmpty()) callDirectory.filter { it.isKnown }
            else callDirectory.filter { it.matchesPickerQuery(normalizedQuery, queryDigits) }
            narrowed.take(80).map { it.toPickerChat() }
        }

        val displayedLogs = remember(filteredLogs, callFilter, chatLookup) {
            when (callFilter) {
                1 -> filteredLogs.filter { parseCallLog(it).isMissed }
                2 -> filteredLogs.filter { log ->
                    val bare = log.chatJid.substringBefore("@").substringBefore(":")
                    chatLookup[log.chatJid]?.isFavorite == true || chatLookup[bare]?.isFavorite == true
                }
                else -> filteredLogs
            }
        }
        val groupedLogs = remember(displayedLogs) { groupCallLogs(displayedLogs) }
        val callsScope = rememberCoroutineScope()

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 2.dp, bottom = bottomPadding + 18.dp)
        ) {
            item(key = "calls_ios_search") {
                IosInlineSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = appString(R.string.ui_home_appearance_search)
                )
            }

            item(key = "calls_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val callFilterScroll = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            // Pills fade out before the dialpad and settings buttons instead of
                            // being cut mid-word ("Favorit"), so it's clear the row scrolls.
                            .horizontalScrollEdgeFade(callFilterScroll)
                            .horizontalScroll(callFilterScroll),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CallLogFilterPill(
                            label = appString(R.string.call_log_new_call),
                            selected = false,
                            emphasized = true,
                            leading = Icons.Rounded.Call,
                            onClick = onNewCallClick
                        )
                        listOf(
                            R.string.call_log_filter_all,
                            R.string.call_log_filter_missed,
                            R.string.call_log_filter_favorites
                        ).forEachIndexed { index, labelRes ->
                            CallLogFilterPill(
                                label = appString(labelRes),
                                selected = callFilter == index,
                                onClick = { callFilter = index }
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            callsScope.launch {
                                val targetIdx = (groupedLogs.size + 4).coerceAtLeast(3)
                                runCatching { listState.animateScrollToItem(targetIdx) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dialpad,
                            contentDescription = appString(R.string.home_filter_contacts),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(onClick = onOpenCallingSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = appString(R.string.home_setup),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            if (stealth.offlineMode) {
                item(key = "calls_mode_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(WuppRadius.Large))
                            .background(colors.warningAmber.copy(alpha = 0.14f))
                            .border(0.8.dp, colors.warningAmber.copy(alpha = 0.45f), RoundedCornerShape(WuppRadius.Large))
                            .clickable { onOpenCallingSettings() }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flight,
                            contentDescription = null,
                            tint = colors.warningAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.ui_home_offline_mode_active_calls_paused),
                            color = colors.textPrimary,
                            fontSize = WuppTextSize.Body,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.ui_home_mode),
                            color = colors.brightGreen,
                            fontSize = WuppTextSize.BodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (groupedLogs.isEmpty()) {
                item(key = "calls_recent_empty") {
                    Text(
                        text = when {
                            callFilter == 1 && normalizedQuery.isEmpty() -> appString(R.string.call_log_no_missed)
                            normalizedQuery.isNotEmpty() || callFilter != 0 -> appString(R.string.home_no_matching_call_history)
                            else -> appString(R.string.home_no_recent_calls_yet_tap_any)
                        },
                        color = colors.textSecondary,
                        fontSize = WuppTextSize.BodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            } else {
                groupedLogs.forEachIndexed { index, group ->
                    val log = group.head
                    val dayLabel = callLogDayLabel(log.timestamp)
                    val previousDay = groupedLogs.getOrNull(index - 1)?.let { callLogDayLabel(it.head.timestamp) }
                    if (dayLabel != previousDay) {
                        item(key = "call_day_${log.id}") { CallLogDayHeader(dayLabel) }
                    }
                    item(key = "call_log_${log.id}") {
                        val bare = log.chatJid.substringBefore("@").substringBefore(":")
                        val chatMatch = chatLookup[log.chatJid] ?: chatLookup[bare]
                        val contactMatch = contactLookup[log.chatJid] ?: contactLookup[bare]
                        val displayName = chatMatch?.name?.ifBlank { null }
                            ?: contactMatch?.name?.ifBlank { null }
                            ?: log.senderName.ifBlank { bare }
                        val avatarPath = chatMatch?.avatarPath?.takeIf { it.isNotBlank() } ?: contactMatch?.avatarPath
                        CallLogRow(
                            group = group,
                            displayName = displayName,
                            timeText = formatMessageClock(log.timestamp, includeSeconds = showSeconds, use24Hour = use24Hour),
                            avatar = {
                                ContactAvatar(
                                    jid = log.chatJid,
                                    avatarPath = avatarPath,
                                    isGroup = log.chatJid.endsWith("@g.us"),
                                    size = 44.dp
                                )
                            },
                            onOpen = { onOpenChat(log.chatJid) },
                            onCallBack = { isVideo -> onStartCall(log.chatJid, displayName, avatarPath, isVideo) }
                        )
                    }
                }
            }

            if (callableContacts.isNotEmpty()) {
                item(key = "calls_contacts_header") {
                    Text(
                        text = stringResource(R.string.ui_home_call_a_contact),
                        color = colors.textSecondary,
                        fontSize = WuppTextSize.BodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 8.dp
                        )
                    )
                }

                items(items = callableContacts, key = { "call_contact_${it.jid}" }) { peer ->
                    val displayName = peer.name.ifBlank { peer.jid.substringBefore("@") }
                    val subtitle = peer.aboutText.ifBlank {
                        peer.jid.substringBefore("@").substringBefore(":")
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStartCall(peer.jid, displayName, peer.avatarPath, false) }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactAvatar(
                            jid = peer.jid,
                            avatarPath = peer.avatarPath,
                            isGroup = false,
                            size = 44.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                color = colors.textPrimary,
                                fontSize = WuppTextSize.Title,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    color = colors.textSecondary,
                                    fontSize = WuppTextSize.BodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = { onStartCall(peer.jid, displayName, peer.avatarPath, false) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.brightGreen.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = appString(R.string.chat_voice_call),
                                    tint = colors.brightGreen,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onStartCall(peer.jid, displayName, peer.avatarPath, true) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.textSecondary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = appString(R.string.chat_video_call),
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun navItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = LocalWaColors.current.pillActiveText,
    selectedTextColor = LocalWaColors.current.textPrimary,
    indicatorColor = LocalWaColors.current.pillActiveBg,
    unselectedIconColor = LocalWaColors.current.textSecondary,
    unselectedTextColor = LocalWaColors.current.textSecondary
)

/** A profile picture being loaded: [done] is false until the phone has finished looking for it. */
internal class AvatarLoad(val key: String, val jid: String, val bitmap: ImageBitmap?, val done: Boolean)

/** [revision] goes up when the photo behind the same path was replaced. */
internal fun avatarCacheKey(jid: String, avatarPath: String?, revision: Int = 0): String =
    "$jid|${avatarPath.orEmpty()}" + if (revision > 0) "|$revision" else ""

/** Avatars are drawn at most this many pixels across, so bigger files are shrunk while decoding. */
internal const val AVATAR_MAX_DECODE_PX = 320

/** Power-of-two shrink factor that keeps both sides at least [maxPx] (the same rule BitmapFactory uses). */
internal fun avatarSampleSize(width: Int, height: Int, maxPx: Int = AVATAR_MAX_DECODE_PX): Int {
    if (width <= 0 || height <= 0 || maxPx <= 0) return 1
    var sample = 1
    while (width / (sample * 2) >= maxPx && height / (sample * 2) >= maxPx) sample *= 2
    return sample
}

/**
 * Decoded profile pictures, kept by size (a sixteenth of the heap, at most 24 MB). Before this,
 * every avatar was decoded at full size on the main thread each time a row appeared, which
 * stalled the slide into a chat and fast scrolling.
 */
private object AvatarBitmapCache {
    private val maxKb: Int = (Runtime.getRuntime().maxMemory() / 1024L / 16L)
        .coerceIn(4L * 1024L, 24L * 1024L).toInt()
    private val cache = object : android.util.LruCache<String, ImageBitmap>(maxKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width.toLong() * value.height.toLong() * 4L / 1024L).toInt().coerceAtLeast(1)
    }
    fun get(key: String): ImageBitmap? = cache.get(key)
    fun put(key: String, bmp: ImageBitmap) {
        cache.put(key, bmp)
    }
}

/**
 * The avatar folders, listed once and reused for a few seconds instead of listing them again
 * for every row on screen.
 */
private object AvatarDirIndex {
    private const val TTL_MS = 15_000L
    private const val MISS_REFRESH_MS = 2_000L
    private var files: List<File> = emptyList()
    private var listedAt = 0L

    @Synchronized
    fun find(context: android.content.Context, rawUser: String): File? {
        val now = android.os.SystemClock.elapsedRealtime()
        if (listedAt == 0L || now - listedAt > TTL_MS) relist(context, now)
        match(rawUser)?.let { return it }
        // A picture may have just been saved: look again, but not more than every 2 seconds.
        if (now - listedAt > MISS_REFRESH_MS) {
            relist(context, now)
            return match(rawUser)
        }
        return null
    }

    private fun relist(context: android.content.Context, now: Long) {
        files = listOf(File(context.filesDir, "media/avatars"), File(context.filesDir, "vault/avatars"))
            .filter { it.isDirectory }
            .flatMap { dir -> dir.listFiles()?.filter { it.isFile }.orEmpty() }
        listedAt = now
    }

    private fun match(rawUser: String): File? = files.firstOrNull {
        it.length() > 0L && (
            it.name.startsWith("${rawUser}_") ||
                it.name.contains("_${rawUser}_") ||
                it.name.contains("_${rawUser}.")
            )
    }
}

/** Two background threads for avatars, so a screen full of them can't crowd out other work. */
private val avatarDecodeDispatcher = Dispatchers.IO.limitedParallelism(2)

/**
 * Your own profile photo for people without a chat with themselves: that chat is where the path
 * is normally kept. Asks WhatsApp once when the phone has no copy, then looks for the saved file.
 */
@Composable
private fun rememberOwnPhotoFile(ownJid: String, loggedIn: Boolean): String? {
    val context = LocalContext.current.applicationContext
    val user = ownJid.substringBefore("@").substringBefore(":")
    return androidx.compose.runtime.produceState<String?>(null, user, loggedIn) {
        if (user.isBlank()) return@produceState
        suspend fun look() = withContext(Dispatchers.IO) { AvatarDirIndex.find(context, user)?.absolutePath }
        value = look()
        if (value != null || !loggedIn) return@produceState
        WaRealtimeService.requestAvatarIfNeeded("$user@s.whatsapp.net")
        while (value == null) {
            kotlinx.coroutines.delay(15_000L)
            value = look()
        }
    }.value
}

/** Finds and decodes one avatar, shrunk to [AVATAR_MAX_DECODE_PX]. Call off the main thread. */
private fun loadAvatarBitmap(context: android.content.Context, jid: String, avatarPath: String?): ImageBitmap? {
    val explicitFile = avatarPath?.takeIf { it.isNotBlank() }?.let { path ->
        File(path).takeIf { it.exists() && it.length() > 0 }
    }
    val file = explicitFile ?: run {
        val rawUser = jid.substringBefore("@").substringBefore(":")
        if (rawUser.isBlank()) null else AvatarDirIndex.find(context, rawUser)
    } ?: return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = avatarSampleSize(bounds.outWidth, bounds.outHeight)
        }
        BitmapFactory.decodeFile(file.absolutePath, opts)?.also { it.prepareToDraw() }?.asImageBitmap()
    }.getOrNull()
}

/**
 * Loads an avatar off the main thread. A picture already in memory shows on the first frame;
 * while a new picture of the same person loads, the old one stays up (no flash to initials).
 */
@Composable
private fun rememberAvatarLoad(jid: String, theirPath: String?): AvatarLoad {
    val own by com.wa.beastclient.domain.chat.PrivateLabels.data.collectAsStateWithLifecycle()
    val avatarPath = remember(own, jid, theirPath) { com.wa.beastclient.domain.chat.PrivateLabels.photo(jid) ?: theirPath }
    val context = LocalContext.current.applicationContext
    val revision by remember(jid) {
        androidx.compose.runtime.derivedStateOf { com.wa.beastclient.domain.contacts.AvatarRevisions.of(jid) }
    }
    val key = avatarCacheKey(jid, avatarPath, revision)
    val state = androidx.compose.runtime.produceState(
        initialValue = AvatarBitmapCache.get(key).let { AvatarLoad(key, jid, it, it != null) },
        key
    ) {
        val cached = AvatarBitmapCache.get(key)
        if (cached != null) {
            value = AvatarLoad(key, jid, cached, true)
            return@produceState
        }
        val bmp = withContext(avatarDecodeDispatcher) { loadAvatarBitmap(context, jid, avatarPath) }
        if (bmp != null) AvatarBitmapCache.put(key, bmp)
        value = AvatarLoad(key, jid, bmp, true)
    }
    val loaded = state.value
    return when {
        loaded.key == key -> loaded
        else -> {
            val cached = AvatarBitmapCache.get(key)
            when {
                cached != null -> AvatarLoad(key, jid, cached, true)
                loaded.jid == jid && loaded.bitmap != null -> AvatarLoad(key, jid, loaded.bitmap, false)
                else -> AvatarLoad(key, jid, null, false)
            }
        }
    }
}

@Composable
internal fun ContactAvatar(
    jid: String,
    avatarPath: String?,
    isGroup: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    initialChar: String? = null,
    hideAvatar: Boolean = false
) {
    val avatarLoad = if (hideAvatar) null else rememberAvatarLoad(jid = jid, theirPath = avatarPath)
    val avatarBmp = avatarLoad?.bitmap
    val avatarLookupDone = avatarLoad?.done == true
    // Ask WhatsApp for a picture only after the phone has looked and found none, never just
    // because the local file hasn't finished decoding yet.
    LaunchedEffect(jid, avatarBmp == null, avatarLookupDone, hideAvatar) {
        if (!hideAvatar && avatarLookupDone && avatarBmp == null && jid.isNotBlank() && jid != "status@broadcast" && !jid.endsWith("@broadcast")) {
            WaRealtimeService.requestAvatarIfNeeded(jid)
        }
    }
    val palette = remember(jid, isGroup) {
        val pairs = listOf(
            Color(0xFF4A2E2B) to Color(0xFFF2998E), // Warm terracotta brown / peach (e.g. Mom)
            Color(0xFF1E3A5F) to Color(0xFF78A9FF), // Deep slate blue / sky blue (e.g. Talha)
            Color(0xFF3E2742) to Color(0xFFD7AEFB), // Plum / lavender
            Color(0xFF1B3B36) to Color(0xFF81C995), // Deep teal / sage
            Color(0xFF423824) to Color(0xFFFDD663)  // Charcoal olive / warm amber
        )
        pairs[abs(jid.substringBefore("@").hashCode()) % pairs.size]
    }
    val isDarkAvatar = LocalWaColors.current.isDark
    // The Standard look gives each chat without a photo its own colour, for people and groups.
    val tinted = LocalStandardLook.current
    val tintBg = if (isDarkAvatar) palette.first else lerp(palette.second, Color.White, 0.6f)
    val tintFg = if (isDarkAvatar) palette.second else lerp(palette.first, palette.second, 0.35f)
    val photoShape = if (LocalTealLook.current) {
        RoundedCornerShape(percent = (ModsOptions.config.collectAsStateWithLifecycle().value.photoCorners / 2).coerceIn(0, 50))
    } else {
        CircleShape
    }
    val showsDefaultPerson = avatarBmp == null && !isGroup && (hideAvatar || initialChar.isNullOrBlank())
    Box(
        modifier = modifier
            .size(size)
            .clip(photoShape)
            .background(
                when {
                    // A real picture draws its own background. Pictures with see-through parts
                    // (Meta AI's ring) no longer sit on a coloured disc.
                    avatarBmp != null -> Color.Transparent
                    tinted && (isGroup || showsDefaultPerson) -> tintBg
                    isGroup -> Color(0xFF1F353D)
                    showsDefaultPerson -> if (isDarkAvatar) DEFAULT_AVATAR_BG_DARK else DEFAULT_AVATAR_BG_LIGHT
                    else -> palette.first
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (avatarBmp != null) {
            Image(
                bitmap = avatarBmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isGroup) {
            Icon(
                painter = painterResource(R.drawable.ic_avatar_community),
                contentDescription = null,
                tint = if (tinted) tintFg else Color(0xFF99B2BD),
                modifier = Modifier.size(size * 0.54f)
            )
        } else if (!hideAvatar && !initialChar.isNullOrBlank()) {
            Text(
                text = initialChar,
                color = palette.second,
                fontSize = (size.value * 0.44f).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        } else if (tinted) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = tintFg,
                modifier = Modifier.size(size * 0.62f)
            )
        } else {
            // No picture: a big filled silhouette whose shoulders run off the bottom of the
            // circle, like WhatsApp's default. Drawn filled whatever icon pack is picked.
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = if (isDarkAvatar) DEFAULT_AVATAR_FG_DARK else DEFAULT_AVATAR_FG_LIGHT,
                modifier = Modifier
                    .requiredSize(size * 1.2f)
                    .offset(y = size * 0.12f)
            )
        }
    }
}

private val DEFAULT_AVATAR_BG_DARK = Color(0xFF3B4A54)
private val DEFAULT_AVATAR_FG_DARK = Color(0xFF8696A0)
private val DEFAULT_AVATAR_BG_LIGHT = Color(0xFFDFE5E7)
private val DEFAULT_AVATAR_FG_LIGHT = Color(0xFFFFFFFF)

/** What a search on the home screen looks through. */
internal enum class SearchScope(@androidx.annotation.StringRes val label: Int) {
    ALL(R.string.home_filter_all), MESSAGES(R.string.wa_realtime_messages), MEDIA(R.string.search_scope_media)
}

@Composable
private fun SearchScopeRow(picked: SearchScope, onPick: (SearchScope) -> Unit) {
    val colors = LocalWaColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        SearchScope.entries.forEach { scope ->
            val on = scope == picked
            Text(
                stringResource(scope.label),
                color = if (on) colors.pillActiveText else colors.textSecondary,
                fontSize = WuppTextSize.BodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (on) colors.pillActiveBg else Color.Transparent)
                    .border(1.dp, colors.textSecondary.copy(alpha = 0.2f), CircleShape)
                    .clickable { onPick(scope) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun ChatsTabContent(
    chats: List<ChatEntity>,
    allChats: List<ChatEntity>,
    selectedChip: HomeFilterChip,
    /** Same number as this tab's badge in the bottom bar. */
    unreadChipCount: Int,
    ftsHits: List<MessageEntity>,
    mediaHits: List<MessageEntity>,
    searchScope: SearchScope,
    onSearchScope: (SearchScope) -> Unit,
    swipeChats: Boolean,
    onSwipePin: (ChatEntity) -> Unit,
    onSwipeArchive: (ChatEntity) -> Unit,
    searchQuery: String,
    listState: LazyListState,
    searchContactMatches: List<ContactEntity> = emptyList(),
    selectedChatJids: Set<String> = emptySet(),
    singleSelectedChatJid: String? = null,
    onRowBoundsChanged: (String, Rect) -> Unit = { _, _ -> },
    onDismissSelection: () -> Unit = {},
    bottomPadding: Dp = 96.dp,
    archivedCount: Int = 0,
    archivedUnreadCount: Int = 0,
    hiddenLockedCount: Int = 0,
    hideLockedBehindLock: Boolean = false,
    hasSecretCode: Boolean = false,
    lockedChatsRevealed: Boolean = false,
    compactRows: Boolean = false,
    homeAppearance: HomeAppearanceConfig = HomeAppearanceConfig(),
    reducedMotion: Boolean = false,
    showSeconds: Boolean = false,
    hideStealthBadges: Boolean = false,
    groupFilterMode: Boolean? = null,
    chatLists: List<com.wa.beastclient.domain.lists.ChatList> = emptyList(),
    selectedListId: String? = null,
    onSelectList: (String) -> Unit = {},
    onEditList: (com.wa.beastclient.domain.lists.ChatList?) -> Unit = {},
    onSearchChange: (String) -> Unit,
    heartbeat: com.wa.beastclient.domain.stealth.PrimaryHeartbeatStatus,
    bridgeStatus: com.wa.beastclient.core.service.BridgeStatus,
    onSelectChip: (HomeFilterChip) -> Unit,
    onOpenArchived: () -> Unit = {},
    onRequestRevealLockedChats: () -> Unit = {},
    onHideRevealedLockedChats: () -> Unit = {},
    onResetHeartbeat: () -> Unit,
    onSeedShowcase: () -> Unit,
    onAvatarClick: (ChatEntity) -> Unit,
    onChatClick: (ChatEntity) -> Unit,
    onChatLongClick: (ChatEntity) -> Unit
) {
    val colors = LocalWaColors.current
    val mono = LocalWaMonoFamily.current
    val refreshScope = rememberCoroutineScope()
    var showExtraFilters by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullToRefreshState()

    val nonCommunityChats = remember(allChats, groupFilterMode) {
        allChats.filter {
            !it.isCommunityParent &&
                !it.jid.endsWith("@newsletter") &&
                !it.isPhantomEmptyDm() &&
                !(it.name.startsWith("@") && it.lastMessagePreview.isBlank()) &&
                (groupFilterMode == null || it.isGroup == groupFilterMode)
        }
    }
    val hideLockedCurrently = (hideLockedBehindLock || hasSecretCode) && !lockedChatsRevealed
    val visibleChatsForCounts = remember(nonCommunityChats, hideLockedCurrently) {
        if (!hideLockedCurrently) nonCommunityChats
        else nonCommunityChats.filter { !it.isLocked }
    }
    val tabHiddenLockedCount = remember(nonCommunityChats, hideLockedCurrently, hiddenLockedCount) {
        if (!hideLockedCurrently) 0
        else nonCommunityChats.count { it.isLocked }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            if (!isRefreshing) {
                isRefreshing = true
                refreshScope.launch {
                    delay(700L)
                    isRefreshing = false
                }
            }
        },
        state = pullRefreshState,
        indicator = {
            @OptIn(ExperimentalMaterial3ExpressiveApi::class)
            PullToRefreshDefaults.LoadingIndicator(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                containerColor = colors.pillActiveBg,
                color = colors.brightGreen,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = Modifier.fillMaxSize()
    ) {
    val scope = if (searchQuery.isBlank()) SearchScope.ALL else searchScope
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (singleSelectedChatJid != null && selectedChatJids.isEmpty()) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissSelection
                    )
                } else Modifier
            ),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        // 14-Day Primary Heartbeat countdown warning banner (>= 10 days elapsed)
        if (heartbeat.isWarningActive) {
            item(key = "heartbeat_warning") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.warningAmber.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Warning, null, tint = colors.warningAmber)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ui_home_14_day_primary_heartbeat_alert),
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = WuppTextSize.Body
                            )
                            Text(
                                text = appString(R.string.home_d_elapsed_d_h_before_meta, heartbeat.elapsedDays, heartbeat.remainingDays, heartbeat.remainingHours),
                                color = colors.textSecondary,
                                fontSize = WuppTextSize.Label
                            )
                        }
                        TextButton(onClick = onResetHeartbeat) {
                            Text(stringResource(R.string.common_reset), color = colors.accentGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Customizable Section Order: Search bar, Filter chips, Archived row
        homeAppearance.sectionOrder.forEach { sectionKind ->
            when (sectionKind) {
                HomeSectionKind.SEARCH_BAR -> {
                    if (homeAppearance.showSearchBar) {
                        item(key = "inline_search_bar") {
                            IosInlineSearchBar(
                                query = searchQuery,
                                onQueryChange = onSearchChange,
                                placeholder = stringResource(
                                    if (homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD) R.string.ui_home_appearance_search else R.string.home_search_placeholder
                                ),
                                stockSpacing = homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD && homeAppearance.showFilterChips
                            )
                        }
                    }
                }
                HomeSectionKind.FILTER_CHIPS -> {
                    if (homeAppearance.showFilterChips && searchQuery.isBlank()) {
                        item(key = "filter_chips") {
                            val standardHome = homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD
                            val showCommunities = ModsOptions.config.collectAsStateWithLifecycle().value.showCommunities
                            val hasCommunityChats = showCommunities && standardHome && groupFilterMode == null &&
                                remember(allChats) { allChats.any { it.parentGroupJid.isNotBlank() } }
                            val hasLockedChats = remember(nonCommunityChats, hideLockedCurrently) {
                                !hideLockedCurrently && nonCommunityChats.any { it.isLocked }
                            }
                            val visibleChips = remember(showExtraFilters, hasLockedChats, groupFilterMode, hasCommunityChats) {
                                buildList {
                                    add(HomeFilterChip.ALL)
                                    add(HomeFilterChip.UNREAD)
                                    add(HomeFilterChip.FAVORITES)
                                    if (groupFilterMode == null) add(HomeFilterChip.GROUPS)
                                    if (hasCommunityChats) add(HomeFilterChip.COMMUNITIES)
                                    if (hasLockedChats) add(HomeFilterChip.LOCKED)
                                    if (showExtraFilters) {
                                        add(HomeFilterChip.DELETED)
                                        add(HomeFilterChip.EDITED)
                                    }
                                }
                            }
                            val chipAccent = homeAppearance.accentStyle.resolve(colors.isDark)
                            LazyRow(
                                contentPadding = if (standardHome) PaddingValues(horizontal = 17.dp) else PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = if (standardHome) Modifier.height(48.dp) else Modifier,
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (standardHome) 7.dp else 8.dp)
                            ) {
                                items(visibleChips) { chip ->
                                    val count = when (chip) {
                                        HomeFilterChip.ALL -> visibleChatsForCounts.size
                                        HomeFilterChip.UNREAD -> unreadChipCount
                                        HomeFilterChip.FAVORITES -> visibleChatsForCounts.count { it.isFavorite }
                                        HomeFilterChip.GROUPS -> visibleChatsForCounts.count { it.isGroup }
                                        HomeFilterChip.COMMUNITIES -> 0
                                        HomeFilterChip.LOCKED -> nonCommunityChats.count { it.isLocked }
                                        HomeFilterChip.DELETED -> visibleChatsForCounts.count { it.hasDeletedMessages || it.lastMessageIsDeleted }
                                        HomeFilterChip.EDITED -> visibleChatsForCounts.count { it.hasEditedMessages }
                                    }
                                    val active = chip == selectedChip && selectedListId == null
                                    val isClassicUi = com.wa.beastclient.ui.theme.LocalWuppClassicUi.current
                                    val chipRadius by animateDpAsState(
                                        targetValue = if (isClassicUi || standardHome) 20.dp else if (active) 12.dp else 20.dp,
                                        animationSpec = if (reducedMotion) tween(0) else MaterialTheme.motionScheme.fastSpatialSpec(),
                                        label = "filter_chip_radius_${chip.name}"
                                    )
                                    val chipBg by animateColorAsState(
                                        targetValue = if (active && standardHome) colors.pillActiveBg else if (active) chipAccent.copy(alpha = 0.18f) else Color.Transparent,
                                        animationSpec = if (reducedMotion) tween(0) else MaterialTheme.motionScheme.fastEffectsSpec(),
                                        label = "filter_chip_bg_${chip.name}"
                                    )
                                    val borderColor by animateColorAsState(
                                        targetValue = if (standardHome) {
                                            colors.textSecondary.copy(alpha = if (active) 0.25f else 0.2f)
                                        } else if (active) {
                                            chipAccent.copy(alpha = 0.55f)
                                        } else {
                                            colors.textSecondary.copy(alpha = 0.28f)
                                        },
                                        animationSpec = if (reducedMotion) tween(0) else MaterialTheme.motionScheme.fastEffectsSpec(),
                                        label = "filter_chip_border_${chip.name}"
                                    )
                                    val chipShape = RoundedCornerShape(chipRadius)
                                    Box(
                                        modifier = Modifier
                                            .clip(chipShape)
                                            .background(chipBg)
                                            .border(1.dp, borderColor, chipShape)
                                            .clickable { onSelectChip(chip) }
                                            .then(
                                                if (standardHome) Modifier.height(31.dp).padding(horizontal = 11.5.dp)
                                                else Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val baseLabel = when (chip) {
                                            HomeFilterChip.ALL -> stringResource(R.string.home_filter_all)
                                            HomeFilterChip.UNREAD -> stringResource(R.string.home_filter_unread)
                                            HomeFilterChip.FAVORITES -> stringResource(R.string.home_filter_favorites)
                                            HomeFilterChip.GROUPS -> stringResource(R.string.home_filter_groups)
                                            HomeFilterChip.LOCKED -> stringResource(R.string.home_filter_locked)
                                            HomeFilterChip.COMMUNITIES -> stringResource(R.string.nav_communities)
                                            HomeFilterChip.DELETED -> chip.label
                                            HomeFilterChip.EDITED -> chip.label
                                        }
                                        // Word/number order comes from the translation (Arabic puts the number first).
                                        val showCount = !standardHome && count > 0 && (
                                            chip == HomeFilterChip.UNREAD ||
                                                chip == HomeFilterChip.GROUPS ||
                                                chip == HomeFilterChip.LOCKED
                                            )
                                        val chipLabel = if (showCount) {
                                            stringResource(R.string.home_filter_with_count, baseLabel, count)
                                        } else {
                                            baseLabel
                                        }
                                        Text(
                                            text = chipLabel,
                                            fontSize = WuppTextSize.BodySmall,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active && standardHome) colors.pillActiveText else if (active) chipAccent else colors.textSecondary
                                        )
                                    }
                                }
                                // Your own lists (#279). Tap to show one; tap it again or long-press to edit.
                                items(chatLists, key = { "chat_list_${it.id}" }) { list ->
                                    val active = list.id == selectedListId
                                    val listShape = RoundedCornerShape(if (active) 12.dp else 20.dp)
                                    Box(
                                        modifier = Modifier
                                            .clip(listShape)
                                            .background(if (active) chipAccent.copy(alpha = 0.18f) else Color.Transparent)
                                            .border(
                                                1.dp,
                                                if (active) chipAccent.copy(alpha = 0.55f) else colors.textSecondary.copy(alpha = 0.28f),
                                                listShape
                                            )
                                            .combinedClickable(
                                                onClick = { if (active) onEditList(list) else onSelectList(list.id) },
                                                onLongClick = { onEditList(list) },
                                                onLongClickLabel = appString(R.string.chat_lists_edit_title)
                                            )
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = list.name,
                                            fontSize = WuppTextSize.BodySmall,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active) chipAccent else colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 160.dp)
                                        )
                                    }
                                }
                                if (showExtraFilters) {
                                    item(key = "new_chat_list_chip") {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(WuppRadius.XLarge))
                                                .border(1.dp, chipAccent.copy(alpha = 0.45f), RoundedCornerShape(WuppRadius.XLarge))
                                                .clickable { onEditList(null) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Add, null, tint = chipAccent, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.chat_lists_new_chip),
                                                fontSize = WuppTextSize.BodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = chipAccent
                                            )
                                        }
                                    }
                                }
                                item(key = "filter_plus_chip") {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(WuppRadius.XLarge))
                                            .background(if (showExtraFilters) chipAccent.copy(alpha = 0.18f) else Color.Transparent)
                                            .border(
                                                1.dp,
                                                if (showExtraFilters) chipAccent.copy(alpha = 0.45f) else colors.textSecondary.copy(alpha = if (standardHome) 0.2f else 0.28f),
                                                RoundedCornerShape(WuppRadius.XLarge)
                                            )
                                            .clickable { showExtraFilters = !showExtraFilters }
                                            .then(
                                                if (standardHome) Modifier.height(31.dp).padding(horizontal = 11.5.dp)
                                                else Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (showExtraFilters) Icons.Rounded.Close else Icons.Rounded.Add,
                                            contentDescription = appString(R.string.home_more_filters),
                                            tint = if (showExtraFilters) chipAccent else colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HomeSectionKind.ARCHIVED_BANNER -> {
                    if (archivedCount > 0 && searchQuery.isBlank()) {
                        item(key = "archived_banner_row") {
                            val archAccent = homeAppearance.accentStyle.resolve(colors.isDark)
                            if (homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD ||
                                homeAppearance.layoutPreset == HomeLayoutPreset.TOP_TABS
                            ) Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenArchived() }
                                    .height(49.dp)
                                    .padding(start = 25.dp, end = 19.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Archive,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(23.dp)
                                )
                                Text(
                                    text = stringResource(R.string.home_archived_chats),
                                    color = colors.textSecondary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f).padding(start = 25.dp)
                                )
                                if (archivedUnreadCount > 0) {
                                    Text(
                                        text = archivedUnreadCount.toString(),
                                        color = colors.textSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            } else Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenArchived() }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (LocalHomeWallpaperOn.current) {
                                                colors.elevatedBar.copy(alpha = HOME_WALLPAPER_SURFACE_ALPHA)
                                            } else {
                                                colors.elevatedBar
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Archive,
                                        contentDescription = null,
                                        tint = archAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = stringResource(R.string.home_archived_chats),
                                    color = colors.textPrimary,
                                    fontSize = WuppTextSize.BodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                // Only unread archived chats get a number; the total isn't news (#392).
                                if (archivedUnreadCount > 0) {
                                    Text(
                                        text = archivedUnreadCount.toString(),
                                        color = archAccent,
                                        fontSize = WuppTextSize.BodySmall,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = mono
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (tabHiddenLockedCount > 0 && !hasSecretCode) {
            item(key = "locked_chats_hidden_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRequestRevealLockedChats)
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.accentGreen.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.accentGreen,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.home_locked_chats_banner, tabHiddenLockedCount),
                            color = colors.textPrimary,
                            fontSize = WuppTextSize.BodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.home_locked_chats_unlock_action),
                            color = colors.accentGreen,
                            fontSize = WuppTextSize.Label
                        )
                    }
                }
            }
        } else if ((hideLockedBehindLock || hasSecretCode) && lockedChatsRevealed && nonCommunityChats.any { it.isLocked }) {
            item(key = "locked_chats_revealed_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onHideRevealedLockedChats)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = colors.accentGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(
                            if (hasSecretCode) R.string.home_secret_chats_unlocked_banner
                            else R.string.home_locked_chats_unlocked_banner
                        ),
                        color = colors.accentGreen,
                        fontSize = WuppTextSize.BodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (searchQuery.isNotBlank()) {
            item(key = "search_scope") { SearchScopeRow(searchScope, onSearchScope) }
        }

        // Empty state (not while searching: contact and message matches below may still show)
        if (chats.isEmpty() && searchQuery.isBlank()) {
            item(key = "empty_state") {
                val syncingNow = bridgeStatus.connectionState == "SYNCING" || bridgeStatus.connectionState == "CONNECTING"
                Surface(
                    shape = RoundedCornerShape(WuppRadius.Sheet),
                    color = colors.elevatedBar.copy(alpha = if (colors.isDark) 0.72f else 0.94f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 28.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (syncingNow) {
                            @OptIn(ExperimentalMaterial3ExpressiveApi::class)
                            ContainedLoadingIndicator(
                                containerColor = colors.pillActiveBg,
                                indicatorColor = colors.brightGreen,
                                modifier = Modifier.size(52.dp)
                            )
                        } else {
                            ExpressiveIconBadge(
                                icon = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                active = true,
                                modifier = Modifier.size(54.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = when {
                                syncingNow -> appString(R.string.home_syncing_your_conversations)
                                bridgeStatus.connectionState == "CONNECTED" -> appString(R.string.home_empty_chats)
                                else -> appString(R.string.home_your_chats_will_appear_here)
                            },
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = WuppTextSize.TitleLarge
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.ui_home_your_synced_conversations_will_appear),
                            color = colors.textSecondary,
                            fontSize = WuppTextSize.Body
                        )
                    }
                }
            }
        } else if (scope == SearchScope.ALL) {
            items(chats, key = { it.jid }) { chat ->
                // A chat that gets a new message glides to the top instead of jumping there.
                Column(modifier = Modifier.then(if (reducedMotion) Modifier else Modifier.animateItem(placementSpec = homeRowPlacementSpec()))) {
                    com.wa.beastclient.ui.components.ChatSwipeRow(
                        enabled = swipeChats,
                        archived = false,
                        onPin = { onSwipePin(chat) },
                        onArchive = { onSwipeArchive(chat) }
                    ) {
                    ChatListRow(
                        chat = chat,
                        selected = chat.jid == singleSelectedChatJid || chat.jid in selectedChatJids,
                        compactRows = compactRows,
                        homeAppearance = homeAppearance,
                        reducedMotion = reducedMotion,
                        showSeconds = showSeconds,
                        hideStealthBadges = hideStealthBadges,
                        onAvatarClick = { onAvatarClick(chat) },
                        onRowClick = { onChatClick(chat) },
                        onRowLongClick = { onChatLongClick(chat) },
                        onBoundsChanged = { rect -> onRowBoundsChanged(chat.jid, rect) }
                    )
                    }
                    if (homeAppearance.showRowDividers) {
                        HorizontalDivider(
                            color = colors.divider.copy(alpha = 0.65f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = (homeAppearance.avatarSizeDp + 26).dp, end = 16.dp)
                        )
                    }
                }
            }
        }

        // Matching contacts without a chat yet, then message matches last (#394)
        if (scope == SearchScope.ALL && searchContactMatches.isNotEmpty()) {
            item(key = "search_contacts_header") {
                Text(
                    text = appString(R.string.home_search_contacts_header),
                    fontSize = WuppTextSize.Label,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentGreen,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                )
            }
            items(searchContactMatches, key = { "search_contact_${it.jid}" }) { contact ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onChatClick(ChatEntity(jid = contact.jid, name = contact.name, avatarPath = contact.avatarPath)) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ContactAvatar(jid = contact.jid, avatarPath = contact.avatarPath, isGroup = false, size = 42.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = contact.name,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = WuppTextSize.BodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (contact.aboutText.isNotBlank()) {
                            Text(
                                text = contact.aboutText,
                                color = colors.textSecondary,
                                fontSize = WuppTextSize.BodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // FTS4 Search Matches when typing search query
        val hits = if (scope == SearchScope.MEDIA) mediaHits else ftsHits
        if (scope != SearchScope.ALL && hits.isEmpty()) {
            item(key = "search_nothing") {
                Text(
                    stringResource(R.string.search_nothing), color = colors.textSecondary, fontSize = WuppTextSize.Body,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
        }
        if (searchQuery.trim().length >= 2 && hits.isNotEmpty()) {
            if (scope != SearchScope.MEDIA) item(key = "fts_header") {
                Text(
                    text = appString(R.string.home_message_matches, hits.size),
                    fontSize = WuppTextSize.Label,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentGreen,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            items(if (scope == SearchScope.ALL) hits.take(6) else hits, key = { "fts_${it.id}" }) { hit ->
                val hitLabel = if (hit.isFromMe) {
                    "You"
                } else {
                    com.wa.beastclient.domain.contacts.ParticipantDisplayResolver.resolve(
                        rawJidOrText = hit.senderJid.ifBlank { hit.chatJid },
                        explicitName = hit.senderName,
                        lidToPn = com.wa.beastclient.core.service.WaRealtimeService.persistedLidToPn,
                        prefixPushWithTilde = false
                    ).primary
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            ChatJumpRequest.target = hit.chatJid to hit.id
                            onChatClick(ChatEntity(jid = hit.chatJid, name = hitLabel))
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = allChats.firstOrNull { it.jid == hit.chatJid }?.let { chat ->
                                val title = chatListTitle(chat)
                                if (chat.isGroup) "$hitLabel · $title" else title
                            } ?: hitLabel,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = WuppTextSize.Body,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (scope == SearchScope.MEDIA) localizeStoredPreview(com.wa.beastclient.data.db.WaDao.previewTextFor(hit))
                            else hit.body.ifBlank { hit.audioTranscript.orEmpty() },
                            color = colors.textSecondary,
                            fontSize = WuppTextSize.BodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatMessageClock(hit.timestamp, includeSeconds = showSeconds, use24Hour = LocalWuppUse24Hour.current),
                        fontFamily = mono,
                        fontSize = WuppTextSize.Caption,
                        color = colors.textSecondary
                    )
                }
            }
        }

    }
    }
}

/**
 * WaDao.previewTextFor saves media previews in English ("📷 Photo", "🎤 Voice message (0:12)"…).
 * Show those fixed words in the app's language. Anything else (captions, real text) is left as is.
 */
internal fun localizeStoredPreview(preview: String): String {
    fun withSuffix(prefix: String, label: String): String? =
        if (preview.startsWith(prefix)) label + preview.removePrefix(prefix) else null
    return when (preview) {
        "📷 Photo" -> appString(R.string.home_photo)
        "🎥 Video" -> appString(R.string.home_video)
        "📄 Document" -> appString(R.string.home_document)
        "💟 Sticker" -> appString(R.string.home_sticker)
        "📊 Poll" -> "📊 " + appString(R.string.poll_label)
        "📍 Location" -> "📍 " + appString(R.string.chat_location)
        "📞 Voice call" -> "📞 " + appString(R.string.chat_voice_call)
        "🚫 Deleted message" -> "🚫 " + appString(R.string.chat_preview_deleted_message)
        "⏳ Waiting for this message" -> "⏳ " + appString(R.string.chat_preview_waiting_message)
        "Opened" -> appString(R.string.chat_opened, "")
        "Opened · Photo" -> appString(R.string.chat_opened, appString(R.string.chat_photo_2))
        "Opened · Video" -> appString(R.string.chat_opened, appString(R.string.chat_video))
        "Opened · Voice message" -> appString(R.string.chat_opened, appString(R.string.chat_voice_message))
        else -> if (preview.startsWith("📞 ")) {
            "📞 " + com.wa.beastclient.ui.components.localizeCallBody(preview.removePrefix("📞 ").replace(" · ", "|"))
        } else withSuffix("🎤 Voice message", appString(R.string.home_voice_message))
            ?: withSuffix("🎵 Audio", appString(R.string.home_audio))
            ?: preview
    }
}

internal fun resolveChatSubtitlePreview(chat: ChatEntity): String {
    val base = chatPreviewBase(chat)
    val sender = chatPreviewSender(chat, base)
    return if (sender.isNotBlank()) "$sender: $base" else base
}

/** The last message's text alone, without the group sender in front. */
private fun chatPreviewBase(chat: ChatEntity): String {
    val isViewOncePreview = chat.lastMessageType.startsWith("VIEW_ONCE") ||
        chat.lastMessagePreview.startsWith("View once")

    val fallbackPreview = when (chat.lastMessageType) {
        "PTT" -> appString(R.string.home_voice_message)
        "AUDIO" -> appString(R.string.home_audio)
        "IMAGE" -> appString(R.string.home_photo)
        "VIDEO" -> appString(R.string.home_video)
        "STICKER" -> appString(R.string.home_sticker)
        "DOCUMENT" -> appString(R.string.home_document)
        else -> ""
    }
    return when {
        chat.chatPresence.isNotBlank() -> com.wa.beastclient.ui.components.typingStatusLabel(
            chat.chatPresence,
            if (chat.isGroup) WaRealtimeService.typingSenderNames.value[chat.jid].orEmpty() else ""
        )
        isViewOncePreview && !chat.lastMessageIsDeleted -> when {
            chat.lastMessagePreview.startsWith("Opened") -> localizeStoredPreview(chat.lastMessagePreview)
            chat.lastMessageType.endsWith("VIDEO") -> appString(R.string.chat_video_2, "")
            chat.lastMessageType.endsWith("AUDIO") || chat.lastMessageType.endsWith("PTT") -> appString(R.string.full_screen_media_viewer_voice_message)
            else -> appString(R.string.chat_photo)
        }
        chat.lastMessagePreview.isNotBlank() ->
            if (chat.lastMessageType == "TEXT" && !chat.lastMessageIsDeleted) {
                chat.lastMessagePreview
            } else {
                localizeStoredPreview(chat.lastMessagePreview)
            }
        else -> fallbackPreview
    }
}

/** The group member's name to put before the preview, or "" when none is shown. */
private fun chatPreviewSender(chat: ChatEntity, baseSubtitle: String): String {
    val rawSender = chat.lastMessageSenderName.trim()
    val cleanSender = when {
        rawSender.isBlank() -> ""
        com.wa.beastclient.domain.contacts.DeviceContactFallbackResolver.isGroupJidLikeIdentifier(rawSender, chat.jid) -> ""
        rawSender.endsWith("@lid", ignoreCase = true) -> ""
        rawSender.endsWith("@s.whatsapp.net", ignoreCase = true) ->
            com.wa.beastclient.domain.contacts.DeviceContactFallbackResolver
                .formatIntlPhoneCompact(rawSender.substringBefore("@"))
                .ifBlank { "" }
        else -> rawSender
    }
    return if (
        chat.isGroup &&
        !chat.lastMessageFromMe &&
        chat.chatPresence.isBlank() &&
        cleanSender.isNotBlank() &&
        baseSubtitle.isNotBlank() &&
        !baseSubtitle.startsWith("$cleanSender:") &&
        !baseSubtitle.contains(" reacted ")
    ) {
        cleanSender
    } else {
        ""
    }
}

/** The small icon WhatsApp puts before a chat's last message in the list. */
internal enum class ChatPreviewIcon {
    VOICE, AUDIO, PHOTO, VIDEO, GIF, DOCUMENT, STICKER, LOCATION, POLL, EVENT,
    CALL_IN, CALL_OUT, CALL_MISSED, VIDEO_CALL_IN, VIDEO_CALL_OUT, VIDEO_CALL_MISSED;

    val isCall: Boolean get() = ordinal >= CALL_IN.ordinal
    val isMissedCall: Boolean get() = this == CALL_MISSED || this == VIDEO_CALL_MISSED
}

/**
 * One chat row's last-message line, in parts: "~ Ali: [mic] 0:06".
 * [unsavedSender] puts "~ " before a group member you haven't saved.
 */
internal data class ChatRowPreview(
    val sender: String,
    val unsavedSender: Boolean,
    val icon: ChatPreviewIcon?,
    val text: String
)

/** Your private nickname for whoever wrote last in a group (see MainViewModel). */
internal val LocalLastSenderNicknames = androidx.compose.runtime.compositionLocalOf<Map<String, String>> { emptyMap() }

/** Groups whose last message came from someone you haven't saved (see MainViewModel). */
internal val LocalUnsavedGroupSenders = androidx.compose.runtime.compositionLocalOf<Set<String>> { emptySet() }

/** Emoji the saved previews start with ("📷 Photo"). The list draws a real icon in their place. */
private val STORED_PREVIEW_EMOJI = listOf("📷", "🎥", "📄", "💟", "📊", "📅", "📍", "📞", "🎤", "🎵")
private val VOICE_DURATION_REGEX = Regex("""\((\d+:\d{2})\)\s*$""")

internal fun stripPreviewEmoji(text: String): String {
    val t = text.trimStart()
    val hit = STORED_PREVIEW_EMOJI.firstOrNull { t.startsWith(it) } ?: return text
    return t.removePrefix(hit).trimStart()
}

internal fun resolveChatRowPreview(chat: ChatEntity, unsavedSender: Boolean = false): ChatRowPreview {
    val base = chatPreviewBase(chat)
    val sender = chatPreviewSender(chat, base)
    // "~ " only before a WhatsApp name, never before a bare phone number.
    val tilde = unsavedSender && sender.isNotBlank() &&
        sender.firstOrNull()?.let { it == '+' || it.isDigit() } != true
    val plain = chat.chatPresence.isBlank() &&
        !chat.lastMessageIsDeleted &&
        !chat.lastMessageType.startsWith("VIEW_ONCE") &&
        !chat.lastMessagePreview.startsWith("View once") &&
        !chat.lastMessagePreview.startsWith("Opened") &&
        !base.contains(" reacted ")
    if (!plain) return ChatRowPreview(sender, tilde, null, base)

    val isCall = chat.lastMessageType == "CALL" || chat.lastMessagePreview.startsWith("📞 ")
    if (isCall) {
        val info = com.wa.beastclient.ui.components.parseCallLog(
            MessageEntity(
                id = chat.lastMessageId?.ifBlank { null } ?: chat.jid,
                chatJid = chat.jid,
                senderJid = "",
                isFromMe = chat.lastMessageFromMe,
                timestamp = chat.lastMessageTimestamp,
                body = chat.lastMessagePreview.removePrefix("📞").trim().replace(" · ", "|"),
                msgType = "CALL"
            )
        )
        val icon = when {
            info.isMissed && info.isVideo -> ChatPreviewIcon.VIDEO_CALL_MISSED
            info.isMissed -> ChatPreviewIcon.CALL_MISSED
            info.isVideo && info.isOutgoing -> ChatPreviewIcon.VIDEO_CALL_OUT
            info.isVideo -> ChatPreviewIcon.VIDEO_CALL_IN
            info.isOutgoing -> ChatPreviewIcon.CALL_OUT
            else -> ChatPreviewIcon.CALL_IN
        }
        // WhatsApp shows only the call's title here: "Voice call", "Missed video call".
        val title = when {
            info.isMissed && !info.title.contains("Missed", ignoreCase = true) &&
                info.title == appString(R.string.chat_video_call) -> appString(R.string.call_state_missed_video_call)
            info.isMissed && !info.title.contains("Missed", ignoreCase = true) &&
                info.title == appString(R.string.chat_voice_call) -> appString(R.string.call_state_missed_voice_call)
            else -> info.title
        }
        return ChatRowPreview(sender, tilde, icon, title)
    }

    val icon = when (chat.lastMessageType) {
        "PTT" -> ChatPreviewIcon.VOICE
        "AUDIO" -> ChatPreviewIcon.AUDIO
        "IMAGE" -> ChatPreviewIcon.PHOTO
        "VIDEO" -> ChatPreviewIcon.VIDEO
        "GIF" -> ChatPreviewIcon.GIF
        "DOCUMENT" -> ChatPreviewIcon.DOCUMENT
        "STICKER" -> ChatPreviewIcon.STICKER
        "LOCATION" -> ChatPreviewIcon.LOCATION
        "POLL" -> ChatPreviewIcon.POLL
        "EVENT" -> ChatPreviewIcon.EVENT
        else -> null
    } ?: return ChatRowPreview(sender, tilde, null, base)

    val text = when (icon) {
        // WhatsApp shows "[mic] Voice message (0:06)".
        ChatPreviewIcon.VOICE -> {
            val label = stripPreviewEmoji(appString(R.string.home_voice_message))
            VOICE_DURATION_REGEX.find(chat.lastMessagePreview)?.groupValues?.get(1)
                ?.takeIf { it != "0:00" }
                ?.let { "$label ($it)" }
                ?: label
        }
        ChatPreviewIcon.GIF -> stripPreviewEmoji(base).ifBlank { "GIF" }
        else -> stripPreviewEmoji(base)
    }
    return ChatRowPreview(sender, tilde, icon, text)
}

@OptIn(ExperimentalFoundationApi::class)
/**
 * Separate Archived chats screen body. Shows only archived chats, like the official app,
 * instead of mixing them into the main Home list.
 */
@Composable
private fun ArchivedChatsContent(
    allChats: List<ChatEntity>,
    /** Only chats or only groups are listed, because they have separate home tabs. */
    oneKind: Boolean,
    emptyText: String,
    selectedChatJids: Set<String>,
    singleSelectedChatJid: String?,
    compactRows: Boolean,
    homeAppearance: HomeAppearanceConfig,
    reducedMotion: Boolean,
    showSeconds: Boolean,
    hideStealthBadges: Boolean,
    background: Color,
    bottomPadding: Dp,
    onRowBoundsChanged: (String, Rect) -> Unit,
    onAvatarClick: (ChatEntity) -> Unit,
    onChatClick: (ChatEntity) -> Unit,
    onChatLongClick: (ChatEntity) -> Unit
) {
    val colors = LocalWaColors.current
    val mods by com.wa.beastclient.domain.appearance.ModsOptions.config.collectAsStateWithLifecycle()
    var pickedTab by rememberSaveable { mutableStateOf(com.wa.beastclient.ui.ArchivedTab.ALL) }
    val tab = if (mods.archivedTabs) pickedTab else com.wa.beastclient.ui.ArchivedTab.ALL
    val chats = remember(allChats, tab) { allChats.filter(tab::shows) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            // Swallow touches so nothing behind this screen reacts to taps or swipes.
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
      // Chats and groups split into their own archives already: only the tabs that say something.
      if (mods.archivedTabs && allChats.isNotEmpty()) {
          Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
              com.wa.beastclient.ui.ArchivedTab.entries
                  .filter { !oneKind || (it != com.wa.beastclient.ui.ArchivedTab.CHATS && it != com.wa.beastclient.ui.ArchivedTab.GROUPS) }
                  .forEach { entry ->
                      val on = entry == tab
                      Box(
                          modifier = Modifier
                              .clip(RoundedCornerShape(20.dp))
                              .background(if (on) colors.pillActiveBg else Color.Transparent)
                              .border(1.dp, colors.textSecondary.copy(alpha = if (on) 0.25f else 0.2f), RoundedCornerShape(20.dp))
                              .clickable { pickedTab = entry }
                              .height(31.dp)
                              .padding(horizontal = 11.5.dp),
                          contentAlignment = Alignment.Center
                      ) {
                          Text(
                              stringResource(entry.labelRes),
                              fontSize = WuppTextSize.BodySmall,
                              fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                              color = if (on) colors.pillActiveText else colors.textSecondary
                          )
                      }
                  }
          }
      }
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (chats.isEmpty()) {
            Text(
                text = emptyText,
                color = colors.textSecondary,
                fontSize = WuppTextSize.Body,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                items(chats, key = { "archived_${it.jid}" }) { chat ->
                    Column(modifier = Modifier.then(if (reducedMotion) Modifier else Modifier.animateItem(placementSpec = homeRowPlacementSpec()))) {
                        ChatListRow(
                            chat = chat,
                            selected = chat.jid == singleSelectedChatJid || chat.jid in selectedChatJids,
                            compactRows = compactRows,
                            homeAppearance = homeAppearance,
                            reducedMotion = reducedMotion,
                            showSeconds = showSeconds,
                            hideStealthBadges = hideStealthBadges,
                            onAvatarClick = { onAvatarClick(chat) },
                            onRowClick = { onChatClick(chat) },
                            onRowLongClick = { onChatLongClick(chat) },
                            onBoundsChanged = { rect -> onRowBoundsChanged(chat.jid, rect) }
                        )
                        if (homeAppearance.showRowDividers) {
                            HorizontalDivider(
                                color = colors.divider.copy(alpha = 0.65f),
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = (homeAppearance.avatarSizeDp + 26).dp, end = 16.dp)
                            )
                        }
                    }
                }
            }
        }
      }
    }
}

private const val LAST_SEEN_PILL_MAX_AGE_MS = 24L * 60 * 60 * 1000

/** Rows move to their new spot with a soft, no-bounce glide. */
private fun homeRowPlacementSpec() = androidx.compose.animation.core.spring(
    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
    visibilityThreshold = androidx.compose.ui.unit.IntOffset.VisibilityThreshold
)

@Composable
internal fun ChatListRow(
    chat: ChatEntity,
    selected: Boolean = false,
    compactRows: Boolean = false,
    homeAppearance: HomeAppearanceConfig = HomeAppearanceConfig(),
    reducedMotion: Boolean = false,
    showSeconds: Boolean = false,
    hideStealthBadges: Boolean = false,
    onAvatarClick: () -> Unit,
    onRowClick: () -> Unit,
    onRowLongClick: () -> Unit = {},
    onBoundsChanged: (Rect) -> Unit = {}
) {
    val chatDrafts by ChatDraftManager.drafts.collectAsStateWithLifecycle()
    val draftText = chatDrafts[chat.jid].orEmpty()
    val unreadMentionsByChat by UnreadMentionManager.unreadMentionsByChat.collectAsStateWithLifecycle()
    val hasUnreadMention = chat.isGroup && !unreadMentionsByChat[chat.jid].isNullOrEmpty()
    val colors = LocalWaColors.current
    val mono = LocalWaMonoFamily.current
    val homeAccent = homeAppearance.accentStyle.resolve(colors.isDark)
    val selfChat = LocalSelfChatIdentity.current
    val isSelfChat = !chat.isGroup && selfChat.isSelfChat(chat.jid)
    val rowInteraction = remember { MutableInteractionSource() }
    // Finger down on the row: start loading this chat so it opens with messages ready.
    val prewarmChat = com.wa.beastclient.ui.navigation.LocalChatPrewarm.current
    LaunchedEffect(rowInteraction, chat.jid) {
        rowInteraction.interactions.collect { interaction ->
            if (interaction is androidx.compose.foundation.interaction.PressInteraction.Press) {
                prewarmChat(chat.jid)
            }
        }
    }
    val cardBaseBg = if (homeAppearance.surfaceTone == HomeSurfaceTone.ELEVATED_CARDS) {
        if (colors.isDark) Color(0xFF191E26) else Color.White
    } else {
        Color.Transparent
    }
    val rowBg by animateColorAsState(
        targetValue = if (selected) homeAccent.copy(alpha = 0.16f) else cardBaseBg,
        animationSpec = if (reducedMotion) tween(0) else MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "chat_row_selection_bg"
    )
    // The Standard look tints a held chat from edge to edge, without a frame.
    val flatSelection = homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD &&
        homeAppearance.surfaceTone != HomeSurfaceTone.ELEVATED_CARDS
    val framed = selected && !flatSelection
    val rowRadius by animateDpAsState(
        targetValue = if (framed) 20.dp else if (flatSelection) 0.dp else if (homeAppearance.surfaceTone == HomeSurfaceTone.ELEVATED_CARDS) 16.dp else 14.dp,
        animationSpec = if (reducedMotion) tween(0) else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "chat_row_radius"
    )
    val avatarSize = if (compactRows) minOf(46, homeAppearance.avatarSizeDp).dp else homeAppearance.avatarSizeDp.dp
    val standardRows = homeAppearance.layoutPreset == HomeLayoutPreset.STANDARD ||
        homeAppearance.layoutPreset == HomeLayoutPreset.TOP_TABS
    val densityPad = homeAppearance.rowDensity.verticalPadDp + if (standardRows) 2f else 0f
    val rowVerticalPad = if (compactRows) minOf(6f, densityPad).dp else densityPad.dp
    val rowHeight = (avatarSize.value + rowVerticalPad.value * 2f + if (homeAppearance.previewMaxLines > 1) 14f else 4f).dp
    val editorialRows = homeAppearance.layoutPreset == HomeLayoutPreset.EDITORIAL
    val airyRows = homeAppearance.layoutPreset == HomeLayoutPreset.AIRY

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> onBoundsChanged(coords.boundsInRoot()) }
            .then(if (reducedMotion) Modifier else Modifier.expressivePressScale(rowInteraction, pressedScale = 0.985f))
            .padding(
                horizontal = if (framed || homeAppearance.surfaceTone == HomeSurfaceTone.ELEVATED_CARDS) 8.dp else 0.dp,
                vertical = if (homeAppearance.surfaceTone == HomeSurfaceTone.ELEVATED_CARDS) 3.dp else 1.dp
            )
            .clip(RoundedCornerShape(rowRadius.coerceAtLeast(0.dp)))
            .height(rowHeight)
            .background(rowBg)
            .then(
                if (framed) {
                    Modifier.border(
                        1.dp,
                        homeAccent.copy(alpha = 0.35f),
                        RoundedCornerShape(rowRadius.coerceAtLeast(0.dp))
                    )
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                interactionSource = rowInteraction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onRowClick,
                onLongClick = onRowLongClick
            )
            .padding(
                start = if (framed) 10.dp else if (standardRows) 12.5.dp else 14.dp,
                end = if (framed) 10.dp else if (standardRows) 16.dp else 14.dp,
                top = rowVerticalPad,
                bottom = rowVerticalPad
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (editorialRows) {
            // Editorial rows have no avatar; a short bar marks unread chats instead.
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(avatarSize * 0.62f)
                    .clip(RoundedCornerShape(WuppRadius.XSmall))
                    .background(if (chat.unreadCount > 0 || selected) homeAccent else Color.Transparent)
            )
        }
        val avatarMorphShape = if (LocalTealLook.current) {
            androidx.compose.ui.graphics.RectangleShape
        } else if (LocalStandardLook.current) {
            CircleShape
        } else {
            com.wa.beastclient.ui.components.rememberAvatarSelectionMorphShape(selected = selected)
        }
        if (!editorialRows) Box(
            modifier = Modifier
                .size(avatarSize)
                .combinedClickable(
                    onClick = onAvatarClick,
                    onLongClick = onRowLongClick
                )
        ) {
            Box(modifier = Modifier.clip(avatarMorphShape)) {
                ContactAvatar(
                    jid = chat.jid,
                    avatarPath = chat.avatarPath,
                    isGroup = chat.isGroup,
                    size = avatarSize
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(21.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(colors.brightGreen)
                        .border(2.dp, colors.appSurface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = appString(R.string.home_appearance_selected),
                        tint = colors.brightGreen.contrastingContentColor(),
                        modifier = Modifier.size(13.dp)
                    )
                }
            } else if (chat.isOnline && !hideStealthBadges) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(colors.brightGreen)
                        .border(2.dp, colors.appSurface, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.width(if (editorialRows) 10.dp else if (standardRows) 12.5.dp else 12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (compactRows) 1.5.dp else 3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Meta AI gets a small verified mark after its name, like WhatsApp (Wupp's own
                // Material icon, not WhatsApp's artwork).
                val isMetaAiChat = !chat.isGroup &&
                    com.wa.beastclient.core.service.MetaAiJids.isMetaAi(chat.jid, chat.name)
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isSelfChat) selfChatTitle(chat, selfChat) else chatListTitle(chat),
                        color = colors.textPrimary,
                        fontWeight = when {
                            standardRows -> FontWeight.Medium
                            airyRows -> if (chat.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal
                            chat.unreadCount > 0 && homeAppearance.boldUnreadTitles -> FontWeight.Bold
                            else -> FontWeight.SemiBold
                        },
                        fontFamily = if (editorialRows) androidx.compose.ui.text.font.FontFamily.Serif else null,
                        fontSize = ((if (compactRows) 15f else if (standardRows) 17f else 16f) * homeAppearance.titleScale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isMetaAiChat) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = appString(R.string.home_verified_badge),
                            tint = colors.blueTick,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(16.dp)
                        )
                    }
                }
                // Room between a long name's "…" and the time, so they never touch.
                Spacer(modifier = Modifier.width(12.dp))
                // "28 minutes ago" from the last seen WhatsApp already sent for this contact (#381).
                // Shown for a day; nothing extra is asked from the server for it.
                val lastSeenNow = System.currentTimeMillis()
                if (!chat.isGroup && !chat.isOnline && !hideStealthBadges &&
                    chat.lastSeen > 0L && lastSeenNow - chat.lastSeen in 0..LAST_SEEN_PILL_MAX_AGE_MS
                ) {
                    Text(
                        text = remember(chat.lastSeen, lastSeenNow / 60_000L) {
                            android.text.format.DateUtils.getRelativeTimeSpanString(
                                chat.lastSeen,
                                lastSeenNow,
                                android.text.format.DateUtils.MINUTE_IN_MILLIS,
                                android.text.format.DateUtils.FORMAT_ABBREV_RELATIVE
                            ).toString()
                        },
                        fontSize = WuppTextSize.Caption,
                        color = colors.textSecondary,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.textSecondary.copy(alpha = 0.12f))
                            .padding(horizontal = 7.dp, vertical = 1.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = com.wa.beastclient.ui.components.formatChatListTime(chat.lastMessageTimestamp, includeSeconds = showSeconds, use24Hour = LocalWuppUse24Hour.current),
                    fontFamily = mono,
                    fontSize = WuppTextSize.Label,
                    color = if (chat.unreadCount > 0) homeAccent else colors.textSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isViewOncePreview = chat.lastMessageType.startsWith("VIEW_ONCE") ||
                    chat.lastMessagePreview.startsWith("View once")

                val showDraft = draftText.isNotBlank() && chat.chatPresence.isBlank()
                val unsavedGroupSenders = LocalUnsavedGroupSenders.current
                val nickname = LocalLastSenderNicknames.current[chat.jid]
                val rowPreview = resolveChatRowPreview(chat, unsavedSender = chat.jid in unsavedGroupSenders).let {
                    if (nickname != null && it.sender.isNotBlank()) it.copy(sender = nickname, unsavedSender = false) else it
                }
                if (chat.chatPresence.isBlank() && !showDraft) {
                    if (rowPreview.icon?.isCall == true) {
                        // Calls show no ticks, like WhatsApp.
                    } else if (chat.lastMessageIsDeleted) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete_sweep),
                            contentDescription = null,
                            tint = colors.antiDeleteRed,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(14.dp)
                        )
                    } else if (chat.lastMessageFromMe) {
                        DeliveryTickIcon(
                            status = if (isSelfChat) selfChatTickStatus(chat.lastMessageStatus) else com.wa.beastclient.ui.components.rememberShownReceipt(chat.lastMessageStatus),
                            mutedColor = colors.textSecondary,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    if (!chat.lastMessageIsDeleted && isViewOncePreview) {
                        Icon(
                            painter = painterResource(R.drawable.ic_view_once),
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .padding(end = 5.dp)
                                .size(15.dp)
                        )
                    }
                }

                if (showDraft) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = homeAccent, fontWeight = FontWeight.Medium)) {
                                append(appString(R.string.home_draft))
                            }
                            append(draftText.replace('\n', ' ').trim())
                        },
                        color = colors.textSecondary,
                        fontSize = ((if (standardRows) 15f else 13.5f) * homeAppearance.subtitleScale).sp,
                        maxLines = homeAppearance.previewMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    // #497: the picked emoji style shows in the list too.
                    val emojiFamily = com.wa.beastclient.ui.theme.LocalWuppEmojiFontFamily.current
                    val styledSubtitle = remember(rowPreview, emojiFamily) {
                        buildAnnotatedString {
                            if (rowPreview.sender.isNotBlank()) {
                                append(if (rowPreview.unsavedSender) "~ ${rowPreview.sender}: " else "${rowPreview.sender}: ")
                            }
                            if (rowPreview.icon != null) appendInlineContent(CHAT_PREVIEW_ICON_ID, "\u200B")
                            append(rowPreview.text)
                        }.withEmojiFont(emojiFamily)
                    }
                    val previewIcon = rowPreview.icon
                    val previewFontSize = ((if (standardRows) 15f else 13.5f) * homeAppearance.subtitleScale).sp
                    val inlineIcons = if (previewIcon == null) emptyMap() else mapOf(
                        CHAT_PREVIEW_ICON_ID to androidx.compose.foundation.text.InlineTextContent(
                            androidx.compose.ui.text.Placeholder(
                                width = previewFontSize * 1.42f,
                                height = previewFontSize * 1.2f,
                                placeholderVerticalAlign = androidx.compose.ui.text.PlaceholderVerticalAlign.TextCenter
                            )
                        ) {
                            ChatPreviewIconGlyph(
                                icon = previewIcon,
                                tint = chatPreviewIconTint(previewIcon, chat, homeAccent, colors)
                            )
                        }
                    )
                    Text(
                        text = styledSubtitle,
                        inlineContent = inlineIcons,
                        color = when {
                            chat.chatPresence.isNotBlank() -> homeAccent
                            chat.lastMessageIsDeleted -> colors.antiDeleteRed
                            else -> colors.textSecondary
                        },
                        fontSize = ((if (standardRows) 15f else 13.5f) * homeAppearance.subtitleScale).sp,
                        maxLines = homeAppearance.previewMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (chat.isLocked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = appString(R.string.home_filter_locked),
                            tint = colors.accentGreen,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (chat.isArchived) {
                        Icon(
                            imageVector = Icons.Rounded.Archive,
                            contentDescription = appString(R.string.home_archived_chats),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (chat.isMuted) {
                        Icon(
                            painter = painterResource(R.drawable.ic_notifications_off),
                            contentDescription = appString(R.string.per_chat_quick_controls_muted),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (chat.isPinned) {
                        // Wupp-only pins (#352) use the accent so they stand apart from WhatsApp pins.
                        val localPin = chat.pinOrder < 0L
                        Icon(
                            painter = painterResource(R.drawable.ic_pin),
                            contentDescription = if (localPin) appString(R.string.local_pin_label) else appString(R.string.message_info_pinned),
                            tint = if (localPin) homeAccent else colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (hasUnreadMention) {
                        Icon(
                            imageVector = Icons.Rounded.AlternateEmail,
                            contentDescription = appString(R.string.home_unread_mention),
                            tint = homeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (chat.unreadCount > 0) {
                        when (homeAppearance.unreadBadgeStyle) {
                            HomeBadgeStyle.SOLID_PILL -> {
                                // WhatsApp's badge: a round accent dot that grows into a pill
                                // for longer counts, with plain (not mono) numbers.
                                Box(
                                    modifier = Modifier
                                        .animateContentSize()
                                        .defaultMinSize(minWidth = 21.dp, minHeight = 21.dp)
                                        .clip(CircleShape)
                                        .background(homeAccent)
                                        .padding(horizontal = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (chat.unreadCount > 999) "999+" else chat.unreadCount.toString(),
                                        color = homeAccent.contrastingContentColor(),
                                        fontSize = 12.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            HomeBadgeStyle.SOFT_TINT -> {
                                Box(
                                    modifier = Modifier
                                        .animateContentSize()
                                        .clip(RoundedCornerShape(WuppRadius.Medium))
                                        .background(homeAccent.copy(alpha = 0.18f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (chat.unreadCount > 999) "999+" else chat.unreadCount.toString(),
                                        color = homeAccent,
                                        fontSize = WuppTextSize.Caption,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = mono
                                    )
                                }
                            }
                            HomeBadgeStyle.MINIMAL_DOT -> {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(homeAccent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val CHAT_PREVIEW_ICON_ID = "chat_preview_icon"

/**
 * Colour of the small icon before a chat's last message. A voice note is green until it's
 * played and blue after, like WhatsApp; one you sent stays grey until it's played.
 */
internal fun chatPreviewIconTint(
    icon: ChatPreviewIcon,
    chat: ChatEntity,
    accent: Color,
    colors: com.wa.beastclient.ui.theme.WaColors,
    hideReads: Boolean = com.wa.beastclient.domain.appearance.ModsOptions.config.value.hideIncomingReads
): Color = when {
    icon.isMissedCall -> colors.antiDeleteRed
    icon == ChatPreviewIcon.VOICE && chat.lastMessageStatus == "PLAYED" && !(hideReads && chat.lastMessageFromMe) -> colors.blueTick
    icon == ChatPreviewIcon.VOICE && !chat.lastMessageFromMe -> accent
    else -> colors.textSecondary
}

@Composable
private fun ChatPreviewIconGlyph(icon: ChatPreviewIcon, tint: Color) {
    val vector = when (icon) {
        ChatPreviewIcon.VOICE -> Icons.Rounded.Mic
        ChatPreviewIcon.AUDIO -> Icons.Rounded.Headphones
        ChatPreviewIcon.PHOTO -> Icons.Rounded.PhotoCamera
        ChatPreviewIcon.VIDEO -> Icons.Rounded.Videocam
        ChatPreviewIcon.GIF -> Icons.Rounded.Gif
        ChatPreviewIcon.DOCUMENT -> Icons.Rounded.Description
        ChatPreviewIcon.STICKER -> Icons.Rounded.EmojiEmotions
        ChatPreviewIcon.LOCATION -> Icons.Rounded.LocationOn
        ChatPreviewIcon.POLL -> Icons.Rounded.Poll
        ChatPreviewIcon.EVENT -> Icons.Rounded.CalendarMonth
        ChatPreviewIcon.CALL_IN -> Icons.AutoMirrored.Rounded.PhoneCallback
        ChatPreviewIcon.CALL_OUT -> Icons.AutoMirrored.Rounded.PhoneForwarded
        ChatPreviewIcon.CALL_MISSED -> Icons.AutoMirrored.Rounded.PhoneMissed
        ChatPreviewIcon.VIDEO_CALL_IN, ChatPreviewIcon.VIDEO_CALL_OUT -> Icons.Rounded.Videocam
        ChatPreviewIcon.VIDEO_CALL_MISSED -> Icons.Rounded.MissedVideoCall
    }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.CenterStart
    ) {
        // Filled like WhatsApp's; thin outlined glyphs from the icon pack get lost at text size.
        androidx.compose.material3.Icon(
            imageVector = vector,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.fillMaxHeight().aspectRatio(1f)
        )
    }
}

@Composable
internal fun ChannelsTabContent(
    channels: List<ChatEntity>,
    searchQuery: String,
    listState: LazyListState,
    bottomPadding: Dp = 96.dp,
    selectedChatJids: Set<String> = emptySet(),
    singleSelectedChatJid: String? = null,
    onRowBoundsChanged: (String, Rect) -> Unit = { _, _ -> },
    onChannelLongClick: (ChatEntity) -> Unit = {},
    onDismissSelection: () -> Unit = {},
    onOpenChannel: (ChatEntity) -> Unit,
    onFindChannels: () -> Unit
) {
    val colors = LocalWaColors.current
    val filteredChannels = remember(channels, searchQuery) {
        filterChannelsByQuery(channels, searchQuery)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (singleSelectedChatJid != null && selectedChatJids.isEmpty()) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissSelection
                    )
                } else Modifier
            ),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding + 16.dp)
    ) {
        item(key = "channels_tab_header") {
            ChannelsHeader(
                onFindChannels = onFindChannels,
                fontWeight = FontWeight.Bold,
                fontSize = WuppTextSize.Headline,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
        if (filteredChannels.isEmpty()) {
            item(key = "channels_tab_empty") {
                Text(
                    text = if (searchQuery.isBlank()) {
                        appString(R.string.ui_home_subscribed_channels_will_appear_here)
                    } else {
                        appString(R.string.home_no_channels_matching, searchQuery.trim())
                    },
                    color = colors.textSecondary,
                    fontSize = WuppTextSize.Body,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        } else {
            items(filteredChannels, key = { "channel_tab_${it.jid}" }) { ch ->
                val isSelected = ch.jid == singleSelectedChatJid || ch.jid in selectedChatJids
                ChannelListRow(
                    channel = ch,
                    selected = isSelected,
                    onClick = { onOpenChannel(ch) },
                    onLongClick = { onChannelLongClick(ch) },
                    onBoundsChanged = { rect -> onRowBoundsChanged(ch.jid, rect) }
                )
            }
        }
    }
}

@Composable
private fun UpdatesStatusTab(
    statuses: List<StatusEntity>,
    channels: List<ChatEntity>,
    allChats: List<ChatEntity>,
    allContacts: List<ContactEntity> = emptyList(),
    hiddenLockedJids: Set<String> = emptySet(),
    preferPhonebookNames: Boolean = false,
    ownJid: String = "",
    searchQuery: String,
    listState: LazyListState,
    bottomPadding: Dp = 96.dp,
    verticalStatusLayout: Boolean = false,
    hideChannels: Boolean = false,
    showSearch: Boolean = true,
    onStatusPrivacy: () -> Unit = {},
    showSeconds: Boolean = false,
    selectedChatJids: Set<String> = emptySet(),
    singleSelectedChatJid: String? = null,
    onRowBoundsChanged: (String, Rect) -> Unit = { _, _ -> },
    onChannelLongClick: (ChatEntity) -> Unit = {},
    onDismissSelection: () -> Unit = {},
    onSearchChange: (String) -> Unit = {},
    onOpenStatus: (StatusEntity) -> Unit,
    onAddStatus: (StatusComposerMode) -> Unit,
    onOpenChannel: (ChatEntity) -> Unit,
    onFindChannels: () -> Unit,
    /** True while this tab is the one on screen with nothing covering it. */
    cardVideosAllowed: Boolean = false
) {
    val colors = LocalWaColors.current
    val (chatsByJid, chatsByUser) = remember(allChats) { buildStatusChatLookup(allChats) }
    val (contactsByJid, contactsByUser) = remember(allContacts) { buildStatusContactLookup(allContacts) }
    val statusContext = LocalContext.current
    remember(statusContext) { com.wa.beastclient.core.service.LocallySeenStatuses.ensureLoaded(statusContext) }
    val locallySeenStatuses by com.wa.beastclient.core.service.LocallySeenStatuses.ids.collectAsStateWithLifecycle()
    remember(statusContext) { MutedStatuses.ensureLoaded(statusContext) }
    val mutedPeople by MutedStatuses.people.collectAsStateWithLifecycle()
    var showMuted by rememberSaveable { mutableStateOf(false) }
    var muteTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    muteTarget?.let { (jid, name) ->
        StatusMuteDialog(jid = jid, name = name, muted = MutedStatuses.isMuted(mutedPeople, jid), onDismiss = { muteTarget = null })
    }
    val (ownStatuses, contactStatuses) = remember(statuses, ownJid) {
        partitionOwnAndContactStatuses(
            statuses,
            ownJid,
            filterExpired = true,
            keepWindowMs = com.wa.beastclient.domain.stealth.StealthMatrixManager.statusKeepWindowMs()
        )
    }
    val latestOwnStatus = remember(ownStatuses) { ownStatuses.maxByOrNull { it.timestamp } }
    val ownAvatarPath = remember(ownJid, chatsByJid, chatsByUser) {
        if (ownJid.isBlank()) null else resolveStatusSenderChat(ownJid, chatsByJid, chatsByUser)?.avatarPath
    }
    val groupedStatuses = remember(contactStatuses, allChats, allContacts, hiddenLockedJids, preferPhonebookNames, searchQuery, locallySeenStatuses) {
        val visibleStatuses = if (hiddenLockedJids.isEmpty()) contactStatuses else contactStatuses.filter { st ->
            val norm = normalizeStatusSenderJid(st.senderJid)
            val bare = norm.substringBefore("@").trim()
            st.senderJid !in hiddenLockedJids && norm !in hiddenLockedJids && bare !in hiddenLockedJids
        }
        val q = searchQuery.trim().lowercase()
        val summaries = buildContactStatusSummaries(visibleStatuses, locallySeenStatuses)
        if (q.isEmpty()) summaries
        else summaries.filter { summary ->
            val st = summary.representativeStatus
            val senderChat = resolveStatusSenderChat(st.senderJid, chatsByJid, chatsByUser)
            val norm = normalizeStatusSenderJid(st.senderJid)
            val senderContact = contactsByJid[st.senderJid] ?: contactsByJid[norm] ?: contactsByUser[norm.substringBefore("@").trim()]
            val name = resolveStatusDisplayName(st.senderJid, st.senderName, senderChat, senderContact, preferPhonebookNames)
            name.lowercase().contains(q) || summary.items.any { it.caption.lowercase().contains(q) }
        }
    }
    val filteredChannels = remember(channels, searchQuery) {
        filterChannelsByQuery(channels, searchQuery)
    }
    val iosCircleBg = if (colors.isDark) Color(0xFF1F2024) else Color(0xFFEBEBF0)
    val use24Hour = LocalWuppUse24Hour.current

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (singleSelectedChatJid != null && selectedChatJids.isEmpty()) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissSelection
                    )
                } else Modifier
            ),
        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp)
    ) {
        if (showSearch) item(key = "updates_ios_search") {
            IosInlineSearchBar(
                query = searchQuery,
                onQueryChange = onSearchChange,
                placeholder = appString(R.string.ui_home_appearance_search)
            )
        }

        if (verticalStatusLayout) item(key = "updates_status_list_header") { StatusListHeader(onStatusPrivacy) }
        else item(key = "updates_status_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.ui_home_status),
                    fontWeight = FontWeight.Bold,
                    fontSize = WuppTextSize.Headline,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(iosCircleBg)
                            .clickable { onAddStatus(StatusComposerMode.MEDIA) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_camera_reply),
                            contentDescription = appString(R.string.home_camera_status),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(iosCircleBg)
                            .clickable { onAddStatus(StatusComposerMode.TEXT) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = appString(R.string.home_text_status),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (verticalStatusLayout) {
            fun detailOf(st: StatusEntity, latest: Long): String = buildString {
                append(statusListTime(latest, showSeconds, use24Hour))
                if (st.isRevoked) {
                    append(" · ")
                    append(
                        formatDeletedLabel(
                            deletedAtMs = st.revokedAt,
                            fallbackTimestampMs = st.timestamp,
                            includeSeconds = showSeconds,
                            use24Hour = use24Hour
                        )
                    )
                }
            }
            item(key = "updates_my_status_vertical") {
                StatusListRow(
                    name = stringResource(R.string.status_my_status),
                    detail = latestOwnStatus?.let { detailOf(it, it.timestamp) } ?: stringResource(R.string.status_add_update),
                    detailIsWarning = latestOwnStatus?.isRevoked == true,
                    ring = statusRingParts(ownStatuses) { false },
                    picture = latestOwnStatus,
                    onClick = { if (latestOwnStatus != null) onOpenStatus(latestOwnStatus) else onAddStatus(StatusComposerMode.MEDIA) },
                    onAdd = if (latestOwnStatus == null) ({ onAddStatus(StatusComposerMode.MEDIA) }) else null
                ) {
                    ContactAvatar(jid = ownJid, avatarPath = ownAvatarPath, isGroup = false, size = 48.dp)
                }
            }
            val (mutedStatuses, otherStatuses) = groupedStatuses.partition { MutedStatuses.isMuted(mutedPeople, it.senderKey) }
            val sections = otherStatuses.partition { it.hasUnviewed }
            listOf(
                R.string.status_recent_updates to sections.first,
                R.string.status_viewed_updates to sections.second,
                R.string.status_muted_updates to mutedStatuses
            ).forEach { (label, people) ->
                if (people.isEmpty()) return@forEach
                val foldable = label == R.string.status_muted_updates
                val open = !foldable || showMuted || searchQuery.isNotBlank()
                item(key = "status_label_$label") {
                    if (foldable) StatusListLabel(label, open = open) { showMuted = !showMuted } else StatusListLabel(label)
                }
                if (!open) return@forEach
                items(people, key = { "status_vert_${it.senderKey}" }) { summary ->
                    val st = summary.representativeStatus
                    val senderChat = resolveStatusSenderChat(st.senderJid, chatsByJid, chatsByUser)
                    val norm = normalizeStatusSenderJid(st.senderJid)
                    val senderContact = contactsByJid[st.senderJid] ?: contactsByJid[norm] ?: contactsByUser[norm.substringBefore("@").trim()]
                    val name = resolveStatusDisplayName(st.senderJid, st.senderName, senderChat, senderContact, preferPhonebookNames)
                    StatusListRow(
                        name = name,
                        detail = detailOf(st, summary.latestTimestamp),
                        detailIsWarning = st.isRevoked,
                        ring = statusRingParts(summary.items) { it.isViewed || it.id in locallySeenStatuses },
                        picture = summary.items.last(),
                        onClick = { onOpenStatus(st) },
                        onLongClick = { muteTarget = st.senderJid to name }
                    ) {
                        ContactAvatar(jid = senderChat?.jid ?: st.senderJid, avatarPath = senderChat?.avatarPath, isGroup = false, size = 48.dp)
                    }
                }
            }
            if (groupedStatuses.isEmpty()) {
                item(key = "updates_status_empty_vertical") {
                    Text(
                        text = stringResource(R.string.home_empty_updates),
                        color = colors.textSecondary,
                        fontSize = WuppTextSize.Body,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        } else {
            item(key = "updates_status_cards_row") {
                val rowState = rememberLazyListState()
                // Every downloaded video card that's on screen plays, muted and looping (up to
                // four at once). Off in Smooth mode, Battery Saver, reduced motion and in the
                // background; paused on its current frame while either list scrolls.
                val cardContext = LocalContext.current
                val smoothMode = com.wa.beastclient.ui.theme.LocalWuppSmoothMode.current
                val rowLifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
                val lifecycleState by rowLifecycle.currentStateFlow.collectAsStateWithLifecycle()
                val resumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
                val powerSave = remember(resumed) {
                    cardContext.getSystemService(android.os.PowerManager::class.java)?.isPowerSaveMode == true
                }
                val videosOn = cardVideosAllowed && resumed && !smoothMode && !powerSave
                val videoCardKeys = remember(groupedStatuses, latestOwnStatus) {
                    buildSet<Any> {
                        if (latestOwnStatus != null && StatusPreview.isVideo(latestOwnStatus.msgType, latestOwnStatus.mimeType)) {
                            add("add_status_card")
                        }
                        groupedStatuses.forEach { summary ->
                            val st = summary.representativeStatus
                            if (StatusPreview.isVideo(st.msgType, st.mimeType)) add("status_card_${summary.senderKey}")
                        }
                    }
                }
                val currentVideoCardKeys by rememberUpdatedState(videoCardKeys)
                val playingCardKeys by remember(rowState) {
                    derivedStateOf {
                        val info = rowState.layoutInfo
                        StatusPreview.playingCardKeys(
                            StatusPreview.cardsInView(
                                info.visibleItemsInfo.map { StatusPreview.CardSlot(it.key, it.offset, it.size) },
                                info.viewportStartOffset,
                                info.viewportEndOffset
                            ),
                            currentVideoCardKeys
                        )
                    }
                }
                val cardVideosRunning = !rowState.isScrollInProgress && !listState.isScrollInProgress
                LazyRow(
                    state = rowState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "add_status_card") {
                        AddStatusStoryCard(
                            latestOwnStatus = latestOwnStatus,
                            ownJid = ownJid,
                            ownAvatarPath = ownAvatarPath,
                            onOpenOwnStatus = { latestOwnStatus?.let(onOpenStatus) },
                            onAddStatus = { onAddStatus(StatusComposerMode.MEDIA) },
                            playVideo = videosOn && "add_status_card" in playingCardKeys,
                            videoRunning = cardVideosRunning
                        )
                    }
                    items(groupedStatuses.sortedBy { MutedStatuses.isMuted(mutedPeople, it.senderKey) }, key = { "status_card_${it.senderKey}" }) { summary ->
                        val st = summary.representativeStatus
                        val senderChat = resolveStatusSenderChat(st.senderJid, chatsByJid, chatsByUser)
                        val norm = normalizeStatusSenderJid(st.senderJid)
                        val senderContact = contactsByJid[st.senderJid] ?: contactsByJid[norm] ?: contactsByUser[norm.substringBefore("@").trim()]
                        StatusStoryCard(
                            status = st,
                            senderChat = senderChat,
                            senderContact = senderContact,
                            preferPhonebookNames = preferPhonebookNames,
                            hasUnviewed = summary.hasUnviewed,
                            hasRevoked = summary.hasRevoked,
                            onClick = { onOpenStatus(st) },
                            playVideo = videosOn && "status_card_${summary.senderKey}" in playingCardKeys,
                            videoRunning = cardVideosRunning
                        )
                    }
                }
            }
        }

        if (!hideChannels) {
            item(key = "updates_channels_header") {
                ChannelsHeader(
                    onFindChannels = onFindChannels,
                    fontWeight = FontWeight.Bold,
                    fontSize = WuppTextSize.Headline,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(start = 16.dp, top = 22.dp, end = 16.dp, bottom = 6.dp)
                )
            }

            if (filteredChannels.isEmpty()) {
                item(key = "updates_channels_empty") {
                    Text(
                        text = stringResource(R.string.ui_home_subscribed_channels_will_appear_here),
                        color = colors.textSecondary,
                        fontSize = WuppTextSize.Body,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            } else {
                items(filteredChannels, key = { "channel_${it.jid}" }) { ch ->
                    val isSelected = ch.jid == singleSelectedChatJid || ch.jid in selectedChatJids
                    ChannelListRow(
                        channel = ch,
                        selected = isSelected,
                        onClick = { onOpenChannel(ch) },
                        onLongClick = { onChannelLongClick(ch) },
                        onBoundsChanged = { rect -> onRowBoundsChanged(ch.jid, rect) }
                    )
                }
            }
        }
    }
}

/** "15 minutes ago", then the clock time for today, "Yesterday", and the date for anything older. */
internal fun statusListTime(epochMs: Long, showSeconds: Boolean, use24Hour: Boolean, now: Long = System.currentTimeMillis()): String {
    val minutes = (now - epochMs) / 60_000L
    if (minutes < 60L) return formatStatusRelativeTime(epochMs, use24Hour)
    val zone = java.time.ZoneId.systemDefault()
    fun day(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    return when (java.time.temporal.ChronoUnit.DAYS.between(day(epochMs), day(now))) {
        0L -> formatMessageClock(epochMs, includeSeconds = showSeconds, use24Hour = use24Hour)
        1L -> appString(R.string.chat_yesterday)
        else -> java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault()).format(java.util.Date(epochMs))
    }
}

@Composable
private fun AddStatusStoryCard(
    latestOwnStatus: StatusEntity?,
    ownJid: String,
    ownAvatarPath: String?,
    onOpenOwnStatus: () -> Unit,
    onAddStatus: () -> Unit,
    playVideo: Boolean = false,
    videoRunning: Boolean = true
) {
    val colors = LocalWaColors.current
    val ownCardImage = rememberStatusCardImage(latestOwnStatus)
    val ownVideoFile = rememberStatusVideoFile(latestOwnStatus)
    val showOwnVideo = playVideo && ownVideoFile != null
    Box(
        modifier = Modifier
            .width(100.dp)
            .height(162.dp)
            .clip(RoundedCornerShape(WuppRadius.XLarge))
            .background(if (latestOwnStatus != null) Color(0xFF1A3438) else colors.elevatedBar)
            .border(
                width = if (latestOwnStatus != null) 1.dp else 0.5.dp,
                color = if (latestOwnStatus != null) colors.brightGreen.copy(alpha = 0.65f) else colors.textSecondary.copy(alpha = 0.16f),
                shape = RoundedCornerShape(WuppRadius.XLarge)
            )
            .clickable {
                if (latestOwnStatus != null) onOpenOwnStatus() else onAddStatus()
            }
    ) {
        if (ownCardImage != null || showOwnVideo) {
            if (ownCardImage != null) {
                coil3.compose.AsyncImage(
                    model = ownCardImage,
                    contentDescription = stringResource(R.string.status_my_status),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (showOwnVideo && ownVideoFile != null) {
                StatusCardVideo(file = ownVideoFile, running = videoRunning, modifier = Modifier.fillMaxSize())
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
        } else if (latestOwnStatus != null && latestOwnStatus.caption.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 34.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = latestOwnStatus.caption,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = WuppTextSize.Label,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = if (latestOwnStatus != null) {
                Modifier
                    .padding(8.dp)
                    .size(40.dp)
                    .align(Alignment.TopStart)
            } else {
                Modifier
                    .size(56.dp)
                    .align(Alignment.Center)
            }
        ) {
            val ringSize = if (latestOwnStatus != null) 38.dp else 54.dp
            Box(
                modifier = Modifier
                    .size(ringSize)
                    .clip(CircleShape)
                    .then(
                        if (latestOwnStatus != null) {
                            Modifier
                                .border(2.dp, if (latestOwnStatus.isRevoked) colors.antiDeleteRed else colors.brightGreen, CircleShape)
                                .padding(2.dp)
                        } else {
                            Modifier
                        }
                    )
                    .background(Color(0xFF4A2531)),
                contentAlignment = Alignment.Center
            ) {
                if (ownJid.isNotBlank() && !ownAvatarPath.isNullOrBlank()) {
                    ContactAvatar(
                        jid = ownJid,
                        avatarPath = ownAvatarPath,
                        isGroup = false,
                        size = ringSize - 4.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = Color(0xFFF48FB1),
                        modifier = Modifier.size(if (latestOwnStatus != null) 22.dp else 32.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(if (latestOwnStatus != null) 18.dp else 22.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(colors.brightGreen)
                    .border(2.dp, colors.elevatedBar, CircleShape)
                    .clickable(onClick = onAddStatus),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = appString(R.string.home_add_status),
                    tint = colors.brightGreen.contrastingContentColor(),
                    modifier = Modifier.size(if (latestOwnStatus != null) 11.dp else 14.dp)
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp, start = 8.dp, end = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (latestOwnStatus?.isRevoked == true) {
                Text(
                    text = formatDeletedLabel(
                        deletedAtMs = latestOwnStatus.revokedAt,
                        fallbackTimestampMs = latestOwnStatus.timestamp,
                        includeSeconds = LocalWuppShowSeconds.current,
                        use24Hour = LocalWuppUse24Hour.current
                    ),
                    color = Color(0xFFFF6B6B),
                    fontSize = WuppTextSize.Micro,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .background(Color(0xB344181A), RoundedCornerShape(WuppRadius.XSmall))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
            Text(
                text = if (latestOwnStatus != null) stringResource(R.string.status_my_status) else appString(R.string.home_add_status),
                color = if (latestOwnStatus != null) Color.White else colors.textPrimary,
                fontSize = WuppTextSize.BodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

internal fun normalizeStatusSenderJid(rawJid: String): String {
    val trimmed = rawJid.trim()
    val atIdx = trimmed.indexOf('@')
    if (atIdx <= 0) return trimmed
    val user = trimmed.substring(0, atIdx).substringBefore(':')
    val server = trimmed.substring(atIdx + 1)
    return if (user.isNotBlank() && server.isNotBlank()) "$user@$server" else trimmed
}

private fun isPhoneLikeDisplayName(value: String): Boolean {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return false
    var hasDigit = false
    for (ch in trimmed) {
        when {
            ch.isDigit() -> hasDigit = true
            ch == '+' || ch == '-' || ch == ' ' || ch == '(' || ch == ')' -> Unit
            else -> return false
        }
    }
    return hasDigit
}

private fun buildStatusChatLookup(
    allChats: List<ChatEntity>
): Pair<Map<String, ChatEntity>, Map<String, ChatEntity>> {
    val byJid = LinkedHashMap<String, ChatEntity>(allChats.size * 2)
    val byUser = LinkedHashMap<String, ChatEntity>(allChats.size)
    for (chat in allChats) {
        byJid.putIfAbsent(chat.jid, chat)
        val norm = normalizeStatusSenderJid(chat.jid)
        if (norm.isNotBlank()) byJid.putIfAbsent(norm, chat)
        val user = norm.substringBefore("@").trim()
        if (user.isNotBlank() && !chat.isGroup && !chat.jid.endsWith("@newsletter")) {
            val prev = byUser[user]
            if (prev == null || (isPhoneLikeDisplayName(prev.name) && !isPhoneLikeDisplayName(chat.name))) {
                byUser[user] = chat
            }
        }
    }
    return byJid to byUser
}

internal fun resolveStatusSenderChat(
    senderJid: String,
    chatsByJid: Map<String, ChatEntity>,
    chatsByUser: Map<String, ChatEntity>
): ChatEntity? {
    val norm = normalizeStatusSenderJid(senderJid)
    val mappedPn = com.wa.beastclient.core.service.WaRealtimeService.persistedLidToPn[norm]
    return chatsByJid[senderJid]
        ?: chatsByJid[norm]
        ?: mappedPn?.let { chatsByJid[it] }
        ?: chatsByUser[norm.substringBefore("@").trim()]
        ?: mappedPn?.let { chatsByUser[it.substringBefore("@").trim()] }
}

/**
 * The Meta AI chat the Home button opens (#560): a working @bot chat named Meta AI, never the
 * old fixed address, which no longer answers. Null hides the button.
 */
internal fun findHomeMetaAiChatJid(chats: List<ChatEntity>): String? =
    chats.firstOrNull { chat ->
        com.wa.beastclient.core.service.MetaAiJids.isFreshBotJid(chat.jid) &&
            com.wa.beastclient.core.service.MetaAiJids.isMetaAi(chat.jid, chat.name)
    }?.jid

/** "24 hours (WhatsApp)", "3 days", "1 week", "30 days" for the "Keep statuses for" choice (#574). */
@Composable
internal fun statusKeepLabel(hours: Int): String = when {
    hours <= StealthMatrixManager.STATUS_LIFETIME_HOURS -> stringResource(R.string.settings_status_keep_default)
    else -> pluralStringResource(R.plurals.settings_status_keep_days, hours / 24, hours / 24)
}

/**
 * "Call ringtone" (#535): opens Android's ringtone picker and shows the chosen sound's name.
 * "" keeps the phone's ringtone, [StealthMatrixManager.CALL_RINGTONE_SILENT] only vibrates.
 */
@Composable
private fun CallRingtoneRow(selectedUri: String, onPicked: (String) -> Unit) {
    val context = LocalContext.current
    val defaultLabel = stringResource(R.string.settings_call_ringtone_default)
    val silentLabel = stringResource(R.string.settings_call_ringtone_silent)
    val label by androidx.compose.runtime.produceState(initialValue = defaultLabel, selectedUri, defaultLabel, silentLabel) {
        value = when (selectedUri) {
            "" -> defaultLabel
            StealthMatrixManager.CALL_RINGTONE_SILENT -> silentLabel
            else -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    android.media.RingtoneManager.getRingtone(context, android.net.Uri.parse(selectedUri))?.getTitle(context)
                }.getOrNull()
            } ?: defaultLabel
        }
    }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != android.app.Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri: android.net.Uri? = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            result.data?.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI, android.net.Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            result.data?.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        }
        val defaultUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
        onPicked(
            when {
                uri == null -> StealthMatrixManager.CALL_RINGTONE_SILENT
                uri == defaultUri || uri == android.provider.Settings.System.DEFAULT_RINGTONE_URI -> ""
                else -> uri.toString()
            }
        )
    }
    ExpressiveSegmentedActionRow(
        icon = WuppGlyphs.CallSetup,
        title = stringResource(R.string.settings_call_ringtone_title),
        subtitle = label,
        position = ExpressiveSegmentPosition.MIDDLE,
        onClick = {
            val existing = when (selectedUri) {
                "" -> android.provider.Settings.System.DEFAULT_RINGTONE_URI
                StealthMatrixManager.CALL_RINGTONE_SILENT -> null
                else -> android.net.Uri.parse(selectedUri)
            }
            val intent = android.content.Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_RINGTONE)
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, android.provider.Settings.System.DEFAULT_RINGTONE_URI)
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, context.getString(R.string.settings_call_ringtone_title))
            }
            runCatching { picker.launch(intent) }
        }
    )
}

/** Saved contacts by full jid, normalized jid and bare number, for status names. */
internal fun buildStatusContactLookup(
    allContacts: List<ContactEntity>
): Pair<Map<String, ContactEntity>, Map<String, ContactEntity>> {
    val byJid = HashMap<String, ContactEntity>(allContacts.size * 2)
    val byUser = HashMap<String, ContactEntity>(allContacts.size * 2)
    for (c in allContacts) {
        val norm = normalizeStatusSenderJid(c.jid)
        byJid[c.jid] = c
        byJid[norm] = c
        val user = norm.substringBefore("@").trim()
        if (user.isNotBlank()) byUser[user] = c
    }
    return byJid to byUser
}

internal fun resolveStatusDisplayName(
    senderJid: String,
    storedName: String,
    senderChat: ChatEntity?,
    senderContact: ContactEntity? = null,
    preferPhonebookNames: Boolean = false
): String {
    val chatName = senderChat?.name?.trim().orEmpty()
    val contactName = senderContact?.name?.trim().orEmpty()
    val norm = normalizeStatusSenderJid(senderJid)
    val user = norm.substringBefore("@")
    val chatUseful = chatName.isNotBlank() && chatName != senderJid && chatName != norm && chatName != user
    val contactUseful = contactName.isNotBlank() && contactName != senderJid && contactName != norm && contactName != user
    val storedClean = storedName.trim()
    val storedUseful = storedClean.isNotBlank() &&
        storedClean != "Status" &&
        storedClean != senderJid &&
        storedClean != norm &&
        storedClean != user
    return when {
        preferPhonebookNames && contactUseful && !isPhoneLikeDisplayName(contactName) -> contactName
        chatUseful && !isPhoneLikeDisplayName(chatName) -> chatName
        contactUseful && !isPhoneLikeDisplayName(contactName) -> contactName
        storedUseful && !isPhoneLikeDisplayName(storedClean) -> storedClean
        chatUseful -> chatName
        contactUseful -> contactName
        storedUseful -> storedClean
        norm.endsWith("@lid", ignoreCase = true) ->
            com.wa.beastclient.domain.contacts.ParticipantDisplayResolver.formatUnresolvedLidLabel(norm)
        else -> user.ifBlank { "Status" }
    }
}

/** The status's downloaded video, or null for a photo, text or a video not downloaded yet. */
@Composable
private fun rememberStatusVideoFile(status: StatusEntity?): File? {
    val isVideo = status != null && StatusPreview.isVideo(status.msgType, status.mimeType)
    val path = status?.localMediaPath
    return androidx.compose.runtime.produceState<File?>(initialValue = null, path, isVideo) {
        value = if (!isVideo) null else withContext(Dispatchers.IO) { StatusPreview.downloadedVideoFile(path) }
    }.value
}

/** Small play mark on a video card that isn't playing (not downloaded yet, or playback is off). */
@Composable
private fun StatusVideoBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(15.dp)
        )
    }
}

/**
 * The picture for a status card: the downloaded photo, else the small preview WhatsApp sent with
 * the status. Looked up off the main thread; Coil then loads it at card size.
 */
@Composable
internal fun rememberStatusCardImage(status: StatusEntity?): File? {
    val context = LocalContext.current
    val id = status?.id.orEmpty()
    val path = status?.localMediaPath
    val isVideo = status != null && StatusPreview.isVideo(status.msgType, status.mimeType)
    return androidx.compose.runtime.produceState<File?>(initialValue = null, id, path, isVideo) {
        value = if (id.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                StatusPreview.cardImageFile(path, isVideo, com.wa.beastclient.data.media.MediaThumbs.file(context, id))
            }
        }
    }.value
}

@Composable
private fun StatusStoryCard(
    status: StatusEntity,
    senderChat: ChatEntity?,
    senderContact: ContactEntity? = null,
    preferPhonebookNames: Boolean = false,
    hasUnviewed: Boolean,
    hasRevoked: Boolean,
    onClick: () -> Unit,
    playVideo: Boolean = false,
    videoRunning: Boolean = true
) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    // The downloaded photo, else the small preview that came with the status (always for videos).
    val cardImage = rememberStatusCardImage(status)
    val isVideo = StatusPreview.isVideo(status.msgType, status.mimeType)
    val videoFile = rememberStatusVideoFile(status)
    val showVideo = playVideo && videoFile != null
    LaunchedEffect(status.id, status.localMediaPath) {
        if (!status.msgType.equals("IMAGE", ignoreCase = true)) return@LaunchedEffect
        val downloaded = withContext(Dispatchers.IO) {
            status.localMediaPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.let { it.isFile && it.length() > 0L } == true
        }
        if (!downloaded) {
            WaRealtimeService.requestStatusMediaDownload(context, status, userInitiated = false)
        }
    }
    val displayName = resolveStatusDisplayName(
        senderJid = status.senderJid,
        storedName = status.senderName,
        senderChat = senderChat,
        senderContact = senderContact,
        preferPhonebookNames = preferPhonebookNames
    )

    Box(
        modifier = Modifier
            .width(100.dp)
            .height(162.dp)
            .clip(RoundedCornerShape(WuppRadius.XLarge))
            .background(Color(0xFF1A3438))
            .clickable(onClick = onClick)
    ) {
        if (cardImage != null) {
            coil3.compose.AsyncImage(
                model = cardImage,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (status.caption.isNotBlank() && !showVideo) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 34.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = status.caption,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = WuppTextSize.Label,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (showVideo && videoFile != null) {
            StatusCardVideo(file = videoFile, running = videoRunning, modifier = Modifier.fillMaxSize())
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.28f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.72f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .padding(8.dp)
                .size(40.dp)
                .align(Alignment.TopStart)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = when {
                        hasRevoked || status.isRevoked -> colors.antiDeleteRed
                        hasUnviewed -> colors.brightGreen
                        else -> colors.textSecondary.copy(alpha = 0.55f)
                    },
                    shape = CircleShape
                )
                .padding(3.dp)
        ) {
            ContactAvatar(
                jid = senderChat?.jid ?: status.senderJid,
                avatarPath = senderChat?.avatarPath,
                isGroup = false,
                size = 34.dp
            )
        }

        if (isVideo && !showVideo) {
            StatusVideoBadge(modifier = Modifier.align(Alignment.TopEnd).padding(10.dp))
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (status.isRevoked) {
                Text(
                    text = formatDeletedLabel(
                        deletedAtMs = status.revokedAt,
                        fallbackTimestampMs = status.timestamp,
                        includeSeconds = LocalWuppShowSeconds.current,
                        use24Hour = LocalWuppUse24Hour.current
                    ),
                    color = Color(0xFFFF6B6B),
                    fontSize = WuppTextSize.Micro,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .background(Color(0xB344181A), RoundedCornerShape(WuppRadius.XSmall))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
            Text(
                text = displayName,
                color = Color.White,
                fontSize = WuppTextSize.BodySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 15.sp
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChannelListRow(
    channel: ChatEntity,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onBoundsChanged: (Rect) -> Unit = {}
) {
    val colors = LocalWaColors.current
    val mono = LocalWaMonoFamily.current
    val homeAppearance by HomeAppearanceManager.config.collectAsStateWithLifecycle()
    val homeAccent = homeAppearance.accentStyle.resolve(colors.isDark)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> onBoundsChanged(coords.boundsInRoot()) }
            .padding(horizontal = if (selected) 8.dp else 0.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(if (selected) 20.dp else 14.dp))
            .background(if (selected) homeAccent.copy(alpha = 0.16f) else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(
                        1.dp,
                        homeAccent.copy(alpha = 0.35f),
                        RoundedCornerShape(WuppRadius.XLarge)
                    )
                } else Modifier
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = if (selected) 10.dp else 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(52.dp)) {
            ContactAvatar(
                jid = channel.jid,
                avatarPath = channel.avatarPath,
                isGroup = false,
                size = 52.dp
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(21.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(colors.brightGreen)
                        .border(2.dp, colors.appSurface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = appString(R.string.home_appearance_selected),
                        tint = colors.brightGreen.contrastingContentColor(),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = channel.name.ifBlank { channel.jid.substringBefore("@") },
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = WuppTextSize.Title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (channel.lastMessageTimestamp > 0L) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = com.wa.beastclient.ui.components.formatChatListTime(channel.lastMessageTimestamp, includeSeconds = LocalWuppShowSeconds.current, use24Hour = LocalWuppUse24Hour.current),
                        fontFamily = mono,
                        fontSize = WuppTextSize.Label,
                        color = if (channel.unreadCount > 0) colors.brightGreen else colors.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = channel.lastMessagePreview.ifBlank {
                        channel.aboutText.ifBlank { appString(R.string.home_channel_updates) }
                    },
                    color = colors.textSecondary,
                    fontSize = WuppTextSize.Body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (channel.isPinned) {
                        Icon(
                            painter = painterResource(R.drawable.ic_pin),
                            contentDescription = appString(R.string.message_info_pinned),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (channel.unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.brightGreen)
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (channel.unreadCount > 999) "999+" else channel.unreadCount.toString(),
                                color = colors.brightGreen.contrastingContentColor(),
                                fontSize = WuppTextSize.Caption,
                                fontWeight = FontWeight.Bold,
                                fontFamily = mono
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CommunitiesTab(
    allChats: List<ChatEntity>,
    listState: LazyListState,
    bottomPadding: Dp = 96.dp,
    selectedChatJids: Set<String> = emptySet(),
    singleSelectedChatJid: String? = null,
    onRowBoundsChanged: (String, Rect) -> Unit = { _, _ -> },
    onGroupLongClick: (ChatEntity) -> Unit = {},
    onDismissSelection: () -> Unit = {},
    onNewCommunity: () -> Unit,
    onOpenCommunity: (String) -> Unit,
    onOpenGroup: (ChatEntity) -> Unit
) {
    val colors = LocalWaColors.current
    var expandedCommunities by remember { mutableStateOf(setOf<String>()) }

    val groups = remember(allChats) { allChats.filter { it.isGroup } }
    val parentByJid = remember(groups) {
        groups.filter { it.isCommunityParent }.associateBy { it.jid }
    }
    val childrenByParent = remember(groups) {
        groups.filter { !it.isCommunityParent && it.parentGroupJid.isNotBlank() }
            .groupBy { it.parentGroupJid }
            .mapValues { (_, list) ->
                list.sortedWith(
                    compareByDescending<ChatEntity> { it.isDefaultSubgroup }
                        .thenByDescending { it.lastMessageTimestamp }
                        .thenBy { it.name.lowercase() }
                )
            }
    }
    val communityJids = remember(parentByJid, childrenByParent) {
        (parentByJid.keys + childrenByParent.keys).distinct().sortedByDescending { jid ->
            val parentTs = parentByJid[jid]?.lastMessageTimestamp ?: 0L
            val childTs = childrenByParent[jid]?.maxOfOrNull { it.lastMessageTimestamp } ?: 0L
            maxOf(parentTs, childTs)
        }
    }
    val standaloneGroups = remember(groups) {
        groups.filter { !it.isCommunityParent && it.parentGroupJid.isBlank() }
            .sortedWith(
                compareByDescending<ChatEntity> { it.lastMessageTimestamp }
                    .thenBy { it.name.lowercase() }
            )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (singleSelectedChatJid != null && selectedChatJids.isEmpty()) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissSelection
                    )
                } else Modifier
            ),
        contentPadding = PaddingValues(bottom = bottomPadding + 8.dp)
    ) {
        item(key = "new_community_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNewCommunity)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(48.dp)) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(WuppRadius.Medium))
                            .background(colors.textSecondary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_avatar_community),
                            contentDescription = appString(R.string.ui_home_new_community),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colors.accentGreen)
                            .border(1.5.dp, colors.appSurface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = stringResource(R.string.ui_home_new_community),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = WuppTextSize.Title
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(colors.elevatedBar.copy(alpha = 0.45f))
            )
        }

        if (communityJids.isEmpty()) {
            item(key = "communities_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(WuppRadius.Large))
                            .background(colors.accentGreen.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_avatar_community),
                            contentDescription = null,
                            tint = colors.accentGreen,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.ui_home_stay_connected_with_a_community),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = WuppTextSize.Title
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.ui_home_communities_bring_members_together_in),
                        color = colors.textSecondary,
                        fontSize = WuppTextSize.Body
                    )
                }
            }
        }

        communityJids.forEach { parentJid ->
            val parentChat = parentByJid[parentJid]
            val children = childrenByParent[parentJid].orEmpty()
            val isExpanded = parentJid in expandedCommunities
            val visibleChildren = if (isExpanded || children.size <= 3) children else children.take(3)
            val communityTitle = parentChat?.name?.takeIf {
                it.isNotBlank() && it != parentJid && it != parentJid.substringBefore("@")
            } ?: appString(R.string.glass_chrome_community)

            item(key = "comm_header_$parentJid") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCommunity(parentJid) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CommunityAvatarBox(
                        avatarPath = parentChat?.avatarPath,
                        isRoundedSquare = true,
                        isAnnouncement = false,
                        sizeDp = 46
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = communityTitle,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = WuppTextSize.Title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val topic = parentChat?.aboutText.orEmpty()
                        if (topic.isNotBlank()) {
                            Text(
                                text = topic,
                                color = colors.textSecondary,
                                fontSize = WuppTextSize.BodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(start = 76.dp, end = 16.dp),
                    thickness = 0.5.dp,
                    color = colors.textSecondary.copy(alpha = 0.14f)
                )
            }

            items(visibleChildren, key = { "comm_${parentJid}_sub_${it.jid}" }) { sub ->
                val isSelected = sub.jid == singleSelectedChatJid || sub.jid in selectedChatJids
                CommunityGroupRow(
                    chat = sub,
                    selected = isSelected,
                    onClick = { onOpenGroup(sub) },
                    onLongClick = { onGroupLongClick(sub) },
                    onBoundsChanged = { rect -> onRowBoundsChanged(sub.jid, rect) }
                )
            }

            if (children.size > 3) {
                item(key = "comm_more_$parentJid") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expandedCommunities = if (isExpanded) {
                                    expandedCommunities - parentJid
                                } else {
                                    expandedCommunities + parentJid
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = if (isExpanded) appString(R.string.home_show_less) else appString(R.string.home_view_all, children.size),
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Medium,
                            fontSize = WuppTextSize.BodyLarge
                        )
                    }
                }
            }

            item(key = "comm_sep_$parentJid") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(colors.elevatedBar.copy(alpha = 0.45f))
                )
            }
        }

        if (standaloneGroups.isNotEmpty()) {
            item(key = "standalone_groups_header") {
                Text(
                    text = stringResource(R.string.nav_groups),
                    color = colors.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = WuppTextSize.Body,
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 6.dp)
                )
            }
            items(standaloneGroups, key = { "standalone_${it.jid}" }) { g ->
                val isSelected = g.jid == singleSelectedChatJid || g.jid in selectedChatJids
                CommunityGroupRow(
                    chat = g,
                    selected = isSelected,
                    onClick = { onOpenGroup(g) },
                    onLongClick = { onGroupLongClick(g) },
                    onBoundsChanged = { rect -> onRowBoundsChanged(g.jid, rect) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommunityGroupRow(
    chat: ChatEntity,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onBoundsChanged: (Rect) -> Unit = {}
) {
    val colors = LocalWaColors.current
    val homeAppearance by HomeAppearanceManager.config.collectAsStateWithLifecycle()
    val homeAccent = homeAppearance.accentStyle.resolve(colors.isDark)
    val unreadMentionsByChat by UnreadMentionManager.unreadMentionsByChat.collectAsStateWithLifecycle()
    val hasUnreadMention = chat.isGroup && !unreadMentionsByChat[chat.jid].isNullOrEmpty()
    val title = if (chat.isDefaultSubgroup && (chat.name.isBlank() || chat.name == chat.jid.substringBefore("@"))) {
        appString(R.string.home_announcements)
    } else {
        chat.name.ifBlank { chat.jid.substringBefore("@") }
    }
    val subtitle = resolveChatSubtitlePreview(chat).ifBlank {
        chat.aboutText.ifBlank { if (chat.isDefaultSubgroup) appString(R.string.home_announcements) else "" }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> onBoundsChanged(coords.boundsInRoot()) }
            .padding(horizontal = if (selected) 8.dp else 0.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(if (selected) 20.dp else 14.dp))
            .background(if (selected) homeAccent.copy(alpha = 0.16f) else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(
                        1.dp,
                        homeAccent.copy(alpha = 0.35f),
                        RoundedCornerShape(WuppRadius.XLarge)
                    )
                } else Modifier
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = if (selected) 10.dp else 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(44.dp)) {
            CommunityAvatarBox(
                avatarPath = chat.avatarPath,
                isRoundedSquare = chat.isDefaultSubgroup,
                isAnnouncement = chat.isDefaultSubgroup,
                sizeDp = 44
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(colors.brightGreen)
                        .border(2.dp, colors.appSurface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = appString(R.string.home_appearance_selected),
                        tint = colors.brightGreen.contrastingContentColor(),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = WuppTextSize.Title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (chat.lastMessageTimestamp > 0L) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = com.wa.beastclient.ui.components.formatChatListTime(chat.lastMessageTimestamp, includeSeconds = LocalWuppShowSeconds.current, use24Hour = LocalWuppUse24Hour.current),
                        color = if (chat.unreadCount > 0) colors.accentGreen else colors.textSecondary,
                        fontSize = WuppTextSize.Label
                    )
                }
            }
            if (subtitle.isNotBlank() || chat.unreadCount > 0 || hasUnreadMention) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = subtitle,
                        color = colors.textSecondary,
                        fontSize = WuppTextSize.BodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (hasUnreadMention) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.AlternateEmail,
                            contentDescription = appString(R.string.home_unread_mention),
                            tint = homeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (chat.unreadCount > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(colors.accentGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chat.unreadCount.toString(),
                                color = Color.White,
                                fontSize = WuppTextSize.Caption,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityAvatarBox(
    avatarPath: String?,
    isRoundedSquare: Boolean,
    isAnnouncement: Boolean,
    sizeDp: Int
) {
    val colors = LocalWaColors.current
    val shape = if (isRoundedSquare) RoundedCornerShape(WuppRadius.Medium) else CircleShape
    val avatarBmp = remember(avatarPath) {
        avatarPath?.takeIf { it.isNotBlank() }?.let { path ->
            File(path).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath)?.asImageBitmap() }
        }
    }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(shape)
            .background(colors.accentGreen.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        if (avatarBmp != null && !isAnnouncement) {
            Image(
                bitmap = avatarBmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isAnnouncement) {
            Icon(
                imageVector = Icons.Rounded.Campaign,
                contentDescription = null,
                tint = colors.accentGreen,
                modifier = Modifier.size((sizeDp * 0.52f).dp)
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_avatar_community),
                contentDescription = null,
                tint = colors.accentGreen,
                modifier = Modifier.size((sizeDp * 0.54f).dp)
            )
        }
    }
}

private enum class SettingsCategory(
    @androidx.annotation.StringRes val labelRes: Int,
    @androidx.annotation.StringRes val subtitleRes: Int,
    val icon: ImageVector,
    val tintColor: Color? = null
) {
    ALL(R.string.settings_category_all_label, R.string.settings_category_all_subtitle, WuppGlyphs.CatAll),
    ACCOUNT(R.string.settings_category_account_label, R.string.settings_category_account_sub, WuppGlyphs.CatAccount),
    PRIVACY(R.string.chat_privacy, R.string.settings_category_privacy_sub, WuppGlyphs.CatPrivacy, Color(0xFF38BDF8)),
    APPEARANCE(R.string.nav_chats, R.string.settings_category_chats_sub, WuppGlyphs.CatAppearance, Color(0xFFA855F7)),
    ALERTS(R.string.first_install_setup_notifications, R.string.settings_category_alerts_sub, WuppGlyphs.CatAlerts, Color(0xFFEC4899)),
    MEDIA(R.string.settings_category_storage, R.string.settings_category_storage_sub, WuppGlyphs.CatMedia, Color(0xFFF59E0B));

    val label: String get() = appString(labelRes)

    val subtitle: String get() = appString(subtitleRes)
}

private class LandingRow(val icon: ImageVector, val title: String, val detail: String, val onClick: () -> Unit)

/** The three choices of the stock theme setting; any other theme shows its own name. */
@Composable
private fun stockThemeLabel(mode: com.wa.beastclient.ui.theme.WuppThemeMode): String = when (mode) {
    com.wa.beastclient.ui.theme.WuppThemeMode.STANDARD -> stringResource(R.string.settings_theme_system)
    com.wa.beastclient.ui.theme.WuppThemeMode.STANDARD_LIGHT -> stringResource(R.string.settings_theme_light)
    com.wa.beastclient.ui.theme.WuppThemeMode.STANDARD_DARK -> stringResource(R.string.settings_theme_dark)
    else -> mode.label
}

@Composable
private fun languageLabel(code: String): String = stringResource(
    when (code) {
        LocaleHelper.LANG_TR -> R.string.language_turkish
        LocaleHelper.LANG_EN -> R.string.language_english
        LocaleHelper.LANG_ES -> R.string.language_spanish
        LocaleHelper.LANG_FR -> R.string.language_french
        LocaleHelper.LANG_IT -> R.string.language_italian
        LocaleHelper.LANG_AR -> R.string.language_arabic
        LocaleHelper.LANG_ZH_HANT -> R.string.language_chinese_traditional
        else -> R.string.language_system
    }
)

/** The regular settings, the ones the stock app has too. Everything extra lives in Tealo settings. */
@Composable
private fun ToolsVaultTab(
    viewModel: MainViewModel,
    listState: LazyListState,
    bottomPadding: Dp = 96.dp,
    editProfileRequestNonce: Int = 0,
    isTabActive: Boolean = false,
    onOpenStarredChats: () -> Unit = {},
    onOpenContactQr: () -> Unit = {},
    onOpenTealoSettings: () -> Unit
) {
    val context = LocalContext.current
    val tabScope = rememberCoroutineScope()
    val colors = LocalWaColors.current
    val stealth by viewModel.stealthConfig.collectAsStateWithLifecycle()
    val appLockConfig by viewModel.appLockConfig.collectAsStateWithLifecycle()
    val bridgeStatus by viewModel.bridgeStatus.collectAsStateWithLifecycle()
    val allChats by viewModel.allChats.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val isSwitchingAccount by viewModel.isSwitchingAccount.collectAsStateWithLifecycle()
    var ownProfile by remember { mutableStateOf(OwnProfileUi()) }
    val ownChatAvatar = remember(bridgeStatus.ownJid, allChats) {
        val ownUser = bridgeStatus.ownJid.substringBefore("@").substringBefore(":")
        allChats.firstOrNull { ch ->
            !ch.avatarPath.isNullOrBlank() &&
                ownUser.isNotBlank() &&
                ch.jid.substringBefore("@").substringBefore(":") == ownUser
        }?.avatarPath
    }
    val ownAvatarPath = ownChatAvatar ?: rememberOwnPhotoFile(bridgeStatus.ownJid, bridgeStatus.isLoggedIn)
    var selectedCategory by rememberSaveable { mutableStateOf(SettingsCategory.ALL) }
    var settingsSearchQuery by rememberSaveable { mutableStateOf("") }

    // Switching category swaps almost every item in the list. A plain scrollToItem() can run
    // against the old items, and the list then keeps its old position against the much shorter
    // new list, which left categories opening scrolled to the bottom (#425).
    // requestScrollToItem() applies on the next layout, after the new items are in, and ignores
    // the old item keys.
    fun openCategory(category: SettingsCategory) {
        listState.requestScrollToItem(0)
        selectedCategory = category
    }

    // Leaving the You tab and coming back keeps the open settings page and its scroll spot, so you
    // can check a change on another tab and come straight back to it (#506). Only back or the
    // top-left arrow returns to the main list.
    var showStockThemeDialog by remember { mutableStateOf(false) }
    var infoDialogContent by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showAccountSwitcherSheet by remember { mutableStateOf(false) }
    var showProfileEditorDialog by remember { mutableStateOf(false) }
    LaunchedEffect(editProfileRequestNonce) {
        if (editProfileRequestNonce > 0) {
            showProfileEditorDialog = true
        }
    }
    var showAccountPrivacyDialog by remember { mutableStateOf(false) }
    var showBlockedContactsDialog by remember { mutableStateOf(false) }
    var showStorageUsageDialog by remember { mutableStateOf(false) }
    var showMediaByChat by remember { mutableStateOf(false) }
    var showFontSizeDialog by remember { mutableStateOf(false) }
    var editingAutoDlNetwork by remember { mutableStateOf<AutoDownloadNetwork?>(null) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showAppLockDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    LaunchedEffect(bridgeStatus.isLoggedIn, bridgeStatus.connectionState) {
        viewModel.fetchOwnProfile().onSuccess { ownProfile = it }
    }

    val normalizedQuery = settingsSearchQuery.trim().lowercase()
    val isSearching = normalizedQuery.isNotEmpty()
    fun matchesSearch(vararg fields: String): Boolean {
        if (!isSearching) return true
        return fields.any { it.lowercase().contains(normalizedQuery) }
    }
    fun showCategory(cat: SettingsCategory): Boolean =
        isSearching || selectedCategory == cat

    BackHandler(enabled = isTabActive && selectedCategory != SettingsCategory.ALL && !isSearching) {
        openCategory(SettingsCategory.ALL)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isSearching && selectedCategory != SettingsCategory.ALL) {
                val sectionTint = selectedCategory.tintColor ?: colors.accentGreen
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.elevatedBar.copy(alpha = if (colors.isDark) 0.9f else 0.98f))
                            .clickable { openCategory(SettingsCategory.ALL) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = appString(R.string.home_back_to_all_settings),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(WuppRadius.Medium))
                            .background(sectionTint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = selectedCategory.icon,
                            contentDescription = null,
                            tint = sectionTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Text(
                        text = selectedCategory.label,
                        color = colors.textPrimary,
                        fontSize = WuppTextSize.Display,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = tightLetterSpacing(selectedCategory.label, (-0.4).sp)
                    )
                }
            }
            // No big "Settings" title here: the home top bar shows it on the You tab, in the same
            // spot as every other tab's title, and the stand-alone screen has its own title bar.
            val searchShape = CircleShape
            Surface(
                shape = searchShape,
                color = colors.elevatedBar.copy(alpha = if (colors.isDark) 0.94f else 0.98f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 0.65.dp,
                        color = if (isSearching) colors.accentGreen.copy(alpha = 0.6f)
                        else if (colors.isDark) Color.White.copy(alpha = 0.08f) else colors.divider,
                        shape = searchShape
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = appString(R.string.ui_home_search_settings),
                        tint = if (isSearching) colors.accentGreen else colors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (settingsSearchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.ui_home_search_settings),
                                color = colors.textSecondary.copy(alpha = 0.75f),
                                fontSize = WuppTextSize.BodyLarge
                            )
                        }
                        BasicTextField(
                            value = settingsSearchQuery,
                            onValueChange = { settingsSearchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = colors.textPrimary,
                                fontSize = WuppTextSize.BodyLarge,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(colors.accentGreen),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (isSearching) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(colors.textSecondary.copy(alpha = 0.16f))
                                .clickable { settingsSearchQuery = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = appString(R.string.ui_home_clear_search),
                                tint = colors.textPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

        }

        val showAccountSection = showCategory(SettingsCategory.ACCOUNT) &&
            matchesSearch(stringResource(R.string.home_switch_or_add_whatsapp_account), "switch", "add", "account")
        val showPrivacySection = showCategory(SettingsCategory.PRIVACY) && matchesSearch(
            stringResource(R.string.settings_wa_privacy_title), stringResource(R.string.settings_blocked_contacts_title),
            stringResource(R.string.settings_applock_row_title), "privacy", "last seen", "profile photo", "blocked", "app lock", "pin"
        )
        val showAppearanceSection = showCategory(SettingsCategory.APPEARANCE) && matchesSearch(
            stringResource(R.string.settings_theme_stock), stringResource(R.string.settings_wallpaper_title),
            stringResource(R.string.settings_font_size_title), stringResource(R.string.settings_enter_sends_title),
            stringResource(R.string.ui_contact_info_media_visibility), "theme", "dark", "light", "wallpaper", "font", "enter", "gallery"
        )
        val showAlertsSection = showCategory(SettingsCategory.ALERTS) && matchesSearch(
            stringResource(R.string.settings_notify_dm_title), stringResource(R.string.settings_notify_group_title),
            stringResource(R.string.settings_message_tone_title), stringResource(R.string.home_conversation_sounds),
            "notifications", "alerts", "sound", "tone", "ringtone", "vibrate", "preview"
        )
        val showMediaSection = showCategory(SettingsCategory.MEDIA) && matchesSearch(
            stringResource(R.string.settings_manage_storage_title), stringResource(R.string.ui_contact_info_media_auto_download),
            "storage", "auto download", "wi-fi", "roaming", "cache"
        )
        val hasAnyVisibleSection = showAccountSection || showPrivacySection || showAppearanceSection ||
            showAlertsSection || showMediaSection

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 8.dp,
                end = 16.dp,
                bottom = bottomPadding + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!isSearching && (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.ACCOUNT)) {
                item(key = "patch_section_profile_card") {
                    SettingsProfileHeaderCard(
                        ownJid = bridgeStatus.ownJid,
                        profile = ownProfile,
                        avatarPath = ownAvatarPath,
                        onClick = { showProfileEditorDialog = true }
                    )
                }

                item(key = "patch_ios_quick_group_card") {
                    // The Standard look lists settings straight on the page, without cards or arrows.
                    val flatList = LocalStandardLook.current
                    val cardBg = if (flatList) Color.Transparent else if (colors.isDark) Color(0xFF1A1B1E) else colors.elevatedBar
                    val dividerColor = if (colors.isDark) Color.White.copy(alpha = 0.08f) else colors.divider
                    Surface(
                        shape = RoundedCornerShape(WuppRadius.XLarge),
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val quickRows = listOf(
                                Triple(WuppGlyphs.QuickStarred, appString(R.string.ui_home_starred_messages), onOpenStarredChats),
                                Triple(WuppGlyphs.QuickQr, appString(R.string.home_my_qr_code_amp_scan), onOpenContactQr)
                            )
                            quickRows.forEachIndexed { idx, (icon, label, action) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = action)
                                        .padding(horizontal = if (flatList) 8.dp else 16.dp, vertical = if (flatList) 16.dp else 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = colors.textPrimary.copy(alpha = 0.82f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(if (flatList) 24.dp else 16.dp))
                                    Text(
                                        text = label,
                                        color = colors.textPrimary,
                                        fontSize = if (flatList) WuppTextSize.Title else WuppTextSize.BodyLarge,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!flatList) Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colors.textSecondary.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                if (idx < quickRows.lastIndex && !flatList) {
                                    HorizontalDivider(
                                        color = dividerColor,
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(start = 54.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isSearching && selectedCategory == SettingsCategory.ALL) {
                item(key = "settings_landing_categories") {
                    // The Standard look lists settings straight on the page, without cards or arrows.
                    val flatList = LocalStandardLook.current
                    val cardBg = if (flatList) Color.Transparent else if (colors.isDark) Color(0xFF1A1B1E) else colors.elevatedBar
                    val dividerColor = if (colors.isDark) Color.White.copy(alpha = 0.08f) else colors.divider
                    val landingCategories = SettingsCategory.entries.filter { it != SettingsCategory.ALL }
                    Surface(
                        shape = RoundedCornerShape(WuppRadius.XLarge),
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            landingCategories.forEachIndexed { idx, category ->
                                // Plain line icons, no colored tiles: lighter and closer to the system settings.
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { openCategory(category) }
                                        .padding(horizontal = if (flatList) 8.dp else 16.dp, vertical = if (flatList) 14.dp else 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = category.icon,
                                        contentDescription = null,
                                        tint = colors.textPrimary.copy(alpha = 0.82f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(if (flatList) 24.dp else 16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = category.label,
                                            color = colors.textPrimary,
                                            fontSize = if (flatList) WuppTextSize.Title else WuppTextSize.BodyLarge,
                                            fontWeight = FontWeight.Normal
                                        )
                                        if (category.subtitle.isNotBlank()) {
                                            Text(
                                                text = category.subtitle,
                                                color = colors.textSecondary,
                                                fontSize = WuppTextSize.BodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (!flatList) Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colors.textSecondary.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                if (idx < landingCategories.lastIndex && !flatList) {
                                    HorizontalDivider(
                                        color = dividerColor,
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(start = 54.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isSearching && selectedCategory == SettingsCategory.ALL) {
                item(key = "settings_landing_more") {
                    val flatList = LocalStandardLook.current
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(WuppRadius.XLarge))
                            .background(if (flatList) Color.Transparent else if (colors.isDark) Color(0xFF1A1B1E) else colors.elevatedBar)
                    ) {
                        listOf(
                            LandingRow(WuppGlyphs.Language, stringResource(R.string.settings_language_title), languageLabel(stealth.appLanguage)) {
                                showLanguageDialog = true
                            },
                            LandingRow(Icons.Rounded.Tune, stringResource(R.string.mods_title), stringResource(R.string.mods_entry_sub), onOpenTealoSettings)
                        ).forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = row.onClick)
                                    .padding(horizontal = if (flatList) 8.dp else 16.dp, vertical = if (flatList) 14.dp else 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(row.icon, contentDescription = null, tint = colors.textPrimary.copy(alpha = 0.82f), modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(if (flatList) 24.dp else 16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.title, color = colors.textPrimary, fontSize = if (flatList) WuppTextSize.Title else WuppTextSize.BodyLarge)
                                    Text(row.detail, color = colors.textSecondary, fontSize = WuppTextSize.BodySmall)
                                }
                            }
                        }
                    }
                }
            }

            if (isSearching && !hasAnyVisibleSection) {
                item(key = "patch_search_empty") {
                    ExpressiveSegmentedContainer(position = ExpressiveSegmentPosition.SINGLE) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = appString(R.string.home_no_settings_match, settingsSearchQuery),
                                color = colors.textPrimary,
                                fontSize = WuppTextSize.BodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.ui_home_clear_search),
                                color = colors.accentGreen,
                                fontSize = WuppTextSize.Body,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(WuppRadius.Medium))
                                    .clickable { settingsSearchQuery = "" }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (showAccountSection) {
                item(key = "patch_section_account") {
                    val activeAccount = accounts.firstOrNull { it.id == activeAccountId } ?: accounts.firstOrNull()
                    val acctSubtitle = buildString {
                        if (activeAccount != null) {
                            append(activeAccount.displayTitle)
                            val phone = activeAccount.displayPhone
                            if (phone.isNotBlank()) {
                                append(" (")
                                append(phone)
                                append(")")
                            }
                            append(" · ")
                        }
                        append(if (accounts.size == 1) appString(R.string.home_1_account_tap_to_add) else appString(R.string.home_accounts, accounts.size))
                    }
                    ExpressiveSegmentedGroup(title = stringResource(R.string.settings_category_account_label)) {
                        ExpressiveSegmentedActionRow(
                            icon = WuppGlyphs.AccountSwitch,
                            title = appString(R.string.home_switch_or_add_whatsapp_account),
                            subtitle = acctSubtitle,
                            position = ExpressiveSegmentPosition.SINGLE,
                            onClick = { showAccountSwitcherSheet = true }
                        )
                    }
                }
            }

            if (showPrivacySection) {
                item(key = "patch_section_privacy") {
                    val lockSubtitle = when {
                        appLockConfig.mode == AppLockMode.DEVICE -> stringResource(R.string.settings_applock_row_subtitle_device)
                        appLockConfig.mode == AppLockMode.CUSTOM_PIN -> stringResource(R.string.settings_applock_row_subtitle_pin)
                        appLockConfig.hasSecretCode -> stringResource(R.string.settings_applock_row_subtitle_secret)
                        else -> stringResource(R.string.settings_applock_row_subtitle_off)
                    }
                    Column {
                    ExpressiveSegmentedGroup(title = stringResource(R.string.chat_privacy)) {
                        ExpressiveSegmentedActionRow(
                            icon = WuppGlyphs.PrivacyKey,
                            title = stringResource(R.string.settings_wa_privacy_title),
                            subtitle = stringResource(R.string.settings_wa_privacy_subtitle),
                            position = ExpressiveSegmentPosition.TOP,
                            onClick = { showAccountPrivacyDialog = true }
                        )
                        ExpressiveSegmentedActionRow(
                            icon = WuppGlyphs.BlockedPerson,
                            title = stringResource(R.string.settings_blocked_contacts_title),
                            subtitle = stringResource(R.string.settings_blocked_contacts_subtitle),
                            position = ExpressiveSegmentPosition.BOTTOM,
                            onClick = { showBlockedContactsDialog = true }
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveSegmentedGroup(title = stringResource(R.string.mods_security)) {
                        ExpressiveSegmentedActionRow(
                            icon = WuppGlyphs.Padlock,
                            title = stringResource(R.string.settings_applock_row_title),
                            subtitle = lockSubtitle,
                            badgeText = if (appLockConfig.mode != AppLockMode.OFF || appLockConfig.hasSecretCode) {
                                stringResource(R.string.common_enabled)
                            } else null,
                            position = ExpressiveSegmentPosition.SINGLE,
                            onClick = { showAppLockDialog = true }
                        )
                        if (appLockConfig.mode != AppLockMode.OFF) {
                            ExpressiveSegmentedActionRow(
                                icon = WuppGlyphs.LockNow,
                                title = stringResource(R.string.settings_lock_now_title),
                                subtitle = stringResource(R.string.settings_lock_now_subtitle),
                                position = ExpressiveSegmentPosition.SINGLE,
                                onClick = { AppLockManager.lockNow() }
                            )
                        }
                    }
                    }
                }
            }

            if (showAppearanceSection) {
                item(key = "patch_section_appearance") {
                    ExpressiveSegmentedGroup(title = stringResource(R.string.nav_chats)) {
                        ExpressiveSegmentedActionRow(
                            icon = WuppGlyphs.CatAppearance,
                            title = stringResource(R.string.settings_theme_stock),
                            subtitle = stockThemeLabel(stealth.themeMode),
                            position = ExpressiveSegmentPosition.TOP,
                            onClick = { showStockThemeDialog = true }
                        )
                        ExpressiveSegmentedActionRow(
                            icon = WuppGlyphs.Wallpaper,
                            title = stringResource(R.string.settings_wallpaper_title),
                            subtitle = describeChatWallpaper(stealth.chatWallpaperUri),
                            position = ExpressiveSegmentPosition.MIDDLE,
                            onClick = { showWallpaperDialog = true }
                        )
                        ExpressiveSegmentedSliderRow(
                            icon = WuppGlyphs.FontSize,
                            title = stringResource(R.string.settings_font_size_title),
                            valueLabel = formatFontScaleLabel(stealth.chatFontScale),
                            // Same range the setting is saved with; values past it did nothing.
                            value = stealth.chatFontScale.coerceIn(0.85f, 1.25f),
                            valueRange = 0.85f..1.25f,
                            steps = 7,
                            position = ExpressiveSegmentPosition.MIDDLE,
                            onValueChange = { scale ->
                                viewModel.updateGlobalStealth { c -> c.copy(chatFontScale = scale) }
                            },
                            onClick = { showFontSizeDialog = true }
                        )
                        ExpressiveSegmentedSwitchRow(
                            icon = WuppGlyphs.EnterKey,
                            title = stringResource(R.string.settings_enter_sends_title),
                            checked = stealth.enterIsSend,
                            position = ExpressiveSegmentPosition.MIDDLE,
                            onInfoClick = {
                                infoDialogContent = context.getString(R.string.settings_enter_sends_title) to
                                    context.getString(R.string.settings_enter_sends_subtitle)
                            },
                            onCheckedChange = {
                                viewModel.updateGlobalStealth { c -> c.copy(enterIsSend = it) }
                            }
                        )
                        ExpressiveSegmentedSwitchRow(
                            icon = WuppGlyphs.PhotoStack,
                            title = appString(R.string.ui_contact_info_media_visibility),
                            checked = stealth.mediaVisibilityInGallery,
                            position = ExpressiveSegmentPosition.BOTTOM,
                            onInfoClick = {
                                infoDialogContent = appString(R.string.ui_contact_info_media_visibility) to
                                    appString(R.string.home_shows_newly_downloaded_media_in_your)
                            },
                            onCheckedChange = { viewModel.setMediaVisibilityInGallery(it) }
                        )
                    }
                }
            }

            if (showAlertsSection) {
                item(key = "patch_section_notifications_sync") {
                    ExpressiveSegmentedGroup(title = stringResource(R.string.first_install_setup_notifications)) {
                        ExpressiveSegmentedSwitchRow(
                            icon = WuppGlyphs.BellDot,
                            title = stringResource(R.string.settings_notify_dm_title),
                            checked = stealth.notifyDmEnabled,
                            position = ExpressiveSegmentPosition.TOP,
                            onInfoClick = {
                                infoDialogContent = context.getString(R.string.settings_notify_dm_title) to
                                    context.getString(R.string.settings_notify_dm_subtitle)
                            },
                            onCheckedChange = {
                                viewModel.updateGlobalStealth { c -> c.copy(notifyDmEnabled = it) }
                            }
                        )
                        ExpressiveSegmentedSwitchRow(
                            icon = WuppGlyphs.BellRinging,
                            title = stringResource(R.string.settings_notify_group_title),
                            checked = stealth.notifyGroupEnabled,
                            position = ExpressiveSegmentPosition.MIDDLE,
                            onInfoClick = {
                                infoDialogContent = context.getString(R.string.settings_notify_group_title) to
                                    context.getString(R.string.settings_notify_group_subtitle)
                            },
                            onCheckedChange = {
                                viewModel.updateGlobalStealth { c -> c.copy(notifyGroupEnabled = it) }
                            }
                        )
                        ExpressiveSegmentedSwitchRow(
                            icon = Icons.Rounded.AddReaction,
                            title = stringResource(R.string.settings_notify_reactions_title),
                            checked = stealth.notifyReactionsEnabled,
                            position = ExpressiveSegmentPosition.MIDDLE,
                            onInfoClick = {
                                infoDialogContent = context.getString(R.string.settings_notify_reactions_title) to
                                    context.getString(R.string.settings_notify_reactions_subtitle)
                            },
                            onCheckedChange = {
                                viewModel.updateGlobalStealth { c -> c.copy(notifyReactionsEnabled = it) }
                            }
                        )
                        ExpressiveSegmentedSwitchRow(
                            icon = WuppGlyphs.PreviewBanner,
                            title = stringResource(R.string.settings_notify_preview_title),
                            checked = stealth.notifyShowPreview,
                            position = ExpressiveSegmentPosition.MIDDLE,
                            onInfoClick = {
                                infoDialogContent = context.getString(R.string.settings_notify_preview_title) to
                                    context.getString(R.string.settings_notify_preview_subtitle)
                            },
                            onCheckedChange = {
                                viewModel.updateGlobalStealth { c -> c.copy(notifyShowPreview = it) }
                            }
                        )
                        ExpressiveSegmentedSwitchRow(
                            icon = WuppGlyphs.Vibrate,
                            title = stringResource(R.string.settings_notify_vibrate_title),
                            checked = stealth.notifyVibrateEnabled,
                            position = ExpressiveSegmentPosition.MIDDLE,
                            onInfoClick = {
                                infoDialogContent = context.getString(R.string.settings_notify_vibrate_title) to
                                    context.getString(R.string.settings_notify_vibrate_subtitle)
                            },
                            onCheckedChange = {
                                viewModel.updateGlobalStealth { c -> c.copy(notifyVibrateEnabled = it) }
                            }
                        )
                        ExpressiveSegmentedActionRow(
                            icon = WuppGlyphs.Speaker,
                            title = stringResource(R.string.settings_message_tone_title),
                            subtitle = stringResource(R.string.settings_message_tone_subtitle),
                            position = ExpressiveSegmentPosition.MIDDLE,
                            onClick = { WaRealtimeService.openMessageToneSettings(context) }
                        )
                        CallRingtoneRow(
                            selectedUri = stealth.callRingtoneUri,
                            onPicked = { picked -> viewModel.updateGlobalStealth { c -> c.copy(callRingtoneUri = picked) } }
                        )
                        ExpressiveSegmentedSwitchRow(
                            icon = WuppGlyphs.Speaker,
                            title = appString(R.string.home_conversation_sounds),
                            subtitle = appString(R.string.home_play_audio_effects_for_incoming_and_2),
                            checked = stealth.chatSoundsEnabled,
                            position = ExpressiveSegmentPosition.BOTTOM,
                            onInfoClick = {
                                infoDialogContent = appString(R.string.home_conversation_sounds) to
                                    appString(R.string.home_play_audio_effects_for_incoming_and)
                            },
                            onCheckedChange = {
                                viewModel.updateGlobalStealth { c -> c.copy(chatSoundsEnabled = it) }
                            }
                        )
                    }
                }
            }

            if (showMediaSection) {
                item(key = "patch_section_storage_media") {
                    ExpressiveSegmentedGroup(title = stringResource(R.string.settings_category_storage)) {
                        ExpressiveSegmentedActionRow(
                            icon = WuppGlyphs.Database,
                            title = stringResource(R.string.settings_manage_storage_title),
                            subtitle = stringResource(R.string.settings_manage_storage_subtitle),
                            position = ExpressiveSegmentPosition.TOP,
                            onClick = { showStorageUsageDialog = true }
                        )
                        ExpressiveSegmentedSwitchRow(
                            icon = WuppGlyphs.DownloadTray,
                            title = appString(R.string.ui_contact_info_media_auto_download),
                            checked = stealth.autoDownloadEnabled,
                            position = ExpressiveSegmentPosition.MIDDLE,
                            onInfoClick = {
                                infoDialogContent = appString(R.string.ui_contact_info_media_auto_download) to
                                    appString(R.string.home_automatically_downloads_incoming_photos_audio_videos)
                            },
                            onCheckedChange = { viewModel.setAutoDownloadEnabled(it) }
                        )
                        ExpressiveSegmentedActionRow(
                            icon = WuppGlyphs.Signal,
                            title = appString(R.string.home_when_using_mobile_data),
                            subtitle = if (stealth.autoDownloadEnabled) {
                                StealthMatrixManager.formatAutoDownloadSummary(stealth.autoDownloadMobileMask)
                            } else {
                                appString(R.string.home_turn_on_media_auto_download_to)
                            },
                            enabled = stealth.autoDownloadEnabled,
                            position = ExpressiveSegmentPosition.MIDDLE,
                            onClick = { editingAutoDlNetwork = AutoDownloadNetwork.MOBILE }
                        )
                        ExpressiveSegmentedActionRow(
                            icon = WuppGlyphs.Wifi,
                            title = appString(R.string.home_when_connected_on_wi_fi),
                            subtitle = if (stealth.autoDownloadEnabled) {
                                StealthMatrixManager.formatAutoDownloadSummary(stealth.autoDownloadWifiMask)
                            } else {
                                appString(R.string.home_turn_on_media_auto_download_to)
                            },
                            enabled = stealth.autoDownloadEnabled,
                            position = ExpressiveSegmentPosition.MIDDLE,
                            onClick = { editingAutoDlNetwork = AutoDownloadNetwork.WIFI }
                        )
                        ExpressiveSegmentedActionRow(
                            icon = WuppGlyphs.Globe,
                            title = appString(R.string.home_when_roaming),
                            subtitle = if (stealth.autoDownloadEnabled) {
                                StealthMatrixManager.formatAutoDownloadSummary(stealth.autoDownloadRoamingMask)
                            } else {
                                appString(R.string.home_turn_on_media_auto_download_to)
                            },
                            enabled = stealth.autoDownloadEnabled,
                            position = ExpressiveSegmentPosition.BOTTOM,
                            onClick = { editingAutoDlNetwork = AutoDownloadNetwork.ROAMING }
                        )
                    }
                }
            }

            item(key = "patch_bottom_spacer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Tealo · v${BuildConfig.VERSION_NAME}",
                        color = colors.textSecondary.copy(alpha = 0.6f),
                        fontSize = WuppTextSize.BodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    infoDialogContent?.let { (infoTitle, infoBody) ->
        AlertDialog(
            onDismissRequest = { infoDialogContent = null },
            containerColor = colors.elevatedBar,
            title = {
                Text(
                    text = infoTitle,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = WuppTextSize.Title
                )
            },
            text = {
                Text(
                    text = infoBody,
                    color = colors.textSecondary,
                    fontSize = WuppTextSize.Body,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { infoDialogContent = null }) {
                    Text(stringResource(R.string.ui_whats_app_settings_got_it), color = colors.accentGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    editingAutoDlNetwork?.let { net ->
        val mask = when (net) {
            AutoDownloadNetwork.MOBILE -> stealth.autoDownloadMobileMask
            AutoDownloadNetwork.WIFI -> stealth.autoDownloadWifiMask
            AutoDownloadNetwork.ROAMING -> stealth.autoDownloadRoamingMask
        }
        AutoDownloadNetworkDialog(
            network = net,
            initialMask = mask,
            onDismiss = { editingAutoDlNetwork = null },
            onConfirmMask = { updatedMask ->
                viewModel.setAutoDownloadMask(net, updatedMask)
            }
        )
    }

    if (showProfileEditorDialog) {
        ProfileEditorDialog(
            initialProfile = ownProfile,
            avatarPath = ownAvatarPath,
            onSetPhoto = { viewModel.setPhoto(null, it) },
            onSaveName = { viewModel.saveOwnPushName(it) },
            onSaveAbout = { viewModel.saveOwnAbout(it) },
            onDismiss = {
                showProfileEditorDialog = false
                tabScope.launch { viewModel.fetchOwnProfile().onSuccess { ownProfile = it } }
            }
        )
    }

    if (showAccountPrivacyDialog) {
        WhatsAppAccountPrivacyDialog(
            initialTimerSec = stealth.defaultDisappearingSec,
            onLoadPrivacy = { viewModel.fetchAccountPrivacy() },
            onUpdateCategory = { cat, valStr -> viewModel.setAccountPrivacy(cat, valStr) },
            onUpdateDefaultTimer = { sec -> viewModel.setDefaultDisappearingTimer(sec) },
            onOpenBlockedContacts = { showBlockedContactsDialog = true },
            onDismiss = { showAccountPrivacyDialog = false }
        )
    }

    if (showBlockedContactsDialog) {
        BlockedContactsDialog(
            dmCandidates = allChats,
            onLoadBlocked = { viewModel.fetchBlockedContacts() },
            onSetBlocked = { jid, blk -> viewModel.setContactBlocked(jid, blk) },
            onDismiss = { showBlockedContactsDialog = false }
        )
    }

    if (showStorageUsageDialog) {
        StorageUsageDialog(
            onLoadStats = { viewModel.loadStorageStats() },
            onClearTempCache = { viewModel.clearTempCache() },
            onDismiss = { showStorageUsageDialog = false },
            onLoadDownloadedMedia = { viewModel.downloadedMedia() },
            onDeleteDownloadedMedia = { viewModel.deleteDownloadedMedia() },
            onByChatAndType = {
                showStorageUsageDialog = false
                showMediaByChat = true
            }
        )
    }

    if (showMediaByChat) {
        val lockCfg by AppLockManager.config.collectAsStateWithLifecycle()
        val lockedShown by AppLockManager.lockedChatsRevealed.collectAsStateWithLifecycle()
        com.wa.beastclient.ui.components.ManageStorageDialog(
            chats = allChats.filterNot { AppLockManager.shouldSuppressAlertsForChat(it.isLocked, lockCfg, lockedShown) },
            hidesAvatar = { stealth.hidesDpsIn(it) },
            onLoad = { viewModel.mediaUsage() },
            onClear = { jid, kind -> viewModel.deleteDownloadedMedia(jid, kind) },
            onDismiss = { showMediaByChat = false }
        )
    }

    if (showFontSizeDialog) {
        ChatFontSizeDialog(
            currentScale = stealth.chatFontScale,
            onSelectScale = { scale -> viewModel.updateGlobalStealth { c -> c.copy(chatFontScale = scale) } },
            onDismiss = { showFontSizeDialog = false }
        )
    }

    if (showAccountSwitcherSheet) {
        AccountSwitcherSheet(
            accounts = accounts,
            activeAccountId = activeAccountId,
            isSwitching = isSwitchingAccount,
            onSelectAccount = { viewModel.switchAccount(it) },
            onAddAccount = { viewModel.addAndSwitchAccount(it) },
            onRenameAccount = { id, label -> viewModel.renameAccount(id, label) },
            onRemoveAccount = { viewModel.removeInactiveAccount(it) },
            onDismiss = { showAccountSwitcherSheet = false }
        )
    }

    if (showWallpaperDialog) {
        WallpaperPickerDialog(
            currentUri = stealth.chatWallpaperUri,
            currentDim = stealth.chatWallpaperDim,
            showDoodleOnPresets = stealth.chatWallpaperShowDoodle,
            currentScale = stealth.chatWallpaperScale,
            currentOffsetX = stealth.chatWallpaperOffsetX,
            currentOffsetY = stealth.chatWallpaperOffsetY,
            onSelectUri = { viewModel.setChatWallpaper(it) },
            onPickCustomImage = { viewModel.importChatWallpaperFromUri(it) },
            onDimChange = { viewModel.setChatWallpaperDim(it) },
            onToggleDoodle = { viewModel.setChatWallpaperShowDoodle(it) },
            onPositionChange = { scale, ox, oy -> viewModel.setChatWallpaperPosition(scale, ox, oy) },
            onDismiss = { showWallpaperDialog = false }
        )
    }

    if (showAppLockDialog) {
        AppLockConfigDialog(
            config = appLockConfig,
            onDismiss = { showAppLockDialog = false }
        )
    }

    if (showStockThemeDialog) {
        SettingsChoiceDialog(
            title = stringResource(R.string.settings_theme_stock),
            options = listOf(
                com.wa.beastclient.ui.theme.WuppThemeMode.STANDARD,
                com.wa.beastclient.ui.theme.WuppThemeMode.STANDARD_LIGHT,
                com.wa.beastclient.ui.theme.WuppThemeMode.STANDARD_DARK
            ).map { it to stockThemeLabel(it) },
            selected = stealth.themeMode,
            onSelect = { viewModel.setThemeMode(it) },
            onDismiss = { showStockThemeDialog = false }
        )
    }

    if (showLanguageDialog) {
        AppLanguageDialog(
            currentLanguage = stealth.appLanguage,
            onSelectLanguage = { chosen ->
                val changed = chosen != stealth.appLanguage
                viewModel.setAppLanguage(chosen)
                if (changed) {
                    context.findFragmentActivity()?.recreate()
                }
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

}

@Composable
private fun LinkCompanionDialog(
    bridgeStatus: com.wa.beastclient.core.service.BridgeStatus,
    onDismiss: () -> Unit,
    onPairPhone: (String, (String) -> Unit) -> Unit,
    onReconnect: () -> Unit
) {
    val colors = LocalWaColors.current
    val mono = LocalWaMonoFamily.current
    var phoneInput by remember { mutableStateOf("") }
    var generatedCode by remember(bridgeStatus.latestPairCode) { mutableStateOf(bridgeStatus.latestPairCode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.wupp_logo),
                    contentDescription = "Tealo",
                    modifier = Modifier.size(28.dp)
                )
                Text(stringResource(R.string.ui_home_link_companion_device), color = colors.textPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = appString(R.string.home_engine, bridgeStatus.connectionState) +
                        if (bridgeStatus.ownJid.isNotBlank()) " (${bridgeStatus.ownJid})" else "",
                    color = colors.accentGreen,
                    fontFamily = mono,
                    fontSize = WuppTextSize.Label
                )
                Text(
                    text = stringResource(R.string.ui_home_enter_your_full_phone_number),
                    color = colors.textSecondary,
                    fontSize = WuppTextSize.BodySmall
                )
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = { Text(stringResource(R.string.link_mode_phone)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!generatedCode.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.pillActiveBg, RoundedCornerShape(WuppRadius.Medium))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = appString(R.string.home_pair_code, generatedCode),
                            fontFamily = mono,
                            fontSize = WuppTextSize.TitleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.pillActiveText
                        )
                    }
                }
                if (!bridgeStatus.latestQrCode.isNullOrBlank()) {
                    Text(
                        text = appString(R.string.home_qr_token_ready, bridgeStatus.latestQrCode.take(28)),
                        fontFamily = mono,
                        fontSize = WuppTextSize.Caption,
                        color = colors.textSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPairPhone(phoneInput) { generatedCode = it } },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentGreen)
            ) {
                Text(stringResource(R.string.ui_home_get_pair_code), color = colors.accentGreen.contrastingContentColor())
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReconnect) { Text(stringResource(R.string.ui_home_reconnect)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close)) }
            }
        }
    )
}

@Composable
private fun VaultMediaPreviewDialog(
    title: String,
    subtitle: String,
    localPath: String?,
    onDismiss: () -> Unit,
    onExport: () -> Unit
) {
    val colors = LocalWaColors.current
    val bmp = remember(localPath) {
        localPath?.let { path ->
            File(path).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath)?.asImageBitmap() }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(title, color = colors.textPrimary, fontSize = WuppTextSize.Title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(WuppRadius.Medium))
                    )
                }
                if (subtitle.isNotBlank()) {
                    Text(subtitle, color = colors.textSecondary, fontSize = WuppTextSize.BodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onExport,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentGreen)
            ) {
                Text(stringResource(R.string.ui_media_vault_save_to_gallery), color = colors.accentGreen.contrastingContentColor())
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close)) }
        }
    )
}

fun formatFullDateTime(
    epochMs: Long,
    use24Hour: Boolean = StealthMatrixManager.defaultUse24Hour()
): String {
    if (epochMs <= 0L) return ""
    val pattern = if (use24Hour) "MMM d · HH:mm" else "MMM d · h:mm a"
    return com.wa.beastclient.core.i18n.DateFormatCache.format(pattern, epochMs)
}

internal enum class TopBarStatusTone {
    LIVE,
    SYNCING,
    OFFLINE,
    IDLE
}

internal data class TopBarConnectionBadge(
    val label: String,
    val tone: TopBarStatusTone
)

internal fun resolveTopBarConnectionBadge(
    connectionState: String,
    offlineMode: Boolean
): TopBarConnectionBadge {
    if (offlineMode || connectionState == "OFFLINE_PAUSED") {
        return TopBarConnectionBadge(label = appString(R.string.home_offline), tone = TopBarStatusTone.OFFLINE)
    }
    return when (connectionState) {
        "CONNECTED" -> TopBarConnectionBadge(label = appString(R.string.home_live), tone = TopBarStatusTone.LIVE)
        "SYNCING" -> TopBarConnectionBadge(label = appString(R.string.home_syncing), tone = TopBarStatusTone.SYNCING)
        "CONNECTING", "PAIRING" -> TopBarConnectionBadge(label = appString(R.string.home_linking), tone = TopBarStatusTone.SYNCING)
        else -> TopBarConnectionBadge(label = appString(R.string.home_idle), tone = TopBarStatusTone.IDLE)
    }
}

/** A small dialog with one radio choice per option, same look as the anti-call mode picker. */
@Composable
internal fun <T> SettingsChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWaColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = {
            Text(text = title, color = colors.textPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { (value, label) ->
                    val isSelected = value == selected
                    val choose = {
                        onSelect(value)
                        onDismiss()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(WuppRadius.Medium))
                            .clickable { choose() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { choose() },
                            colors = RadioButtonDefaults.colors(selectedColor = colors.brightGreen)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            color = colors.textPrimary,
                            fontSize = WuppTextSize.Body,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_close), color = colors.brightGreen)
            }
        }
    )
}

/**
 * Title for a chat row. Unsaved people whose name is just their number show it formatted for
 * their country ("+91 98765 43210") instead of a raw run of digits (#395).
 */
/** Who "you" are, so the Home list can show your own chat as "Name (You)" like WhatsApp. */
internal data class SelfChatIdentity(val ownJid: String = "", val ownLid: String = "", val pushName: String = "") {
    fun isSelfChat(jid: String): Boolean =
        StealthMatrixManager.isSelfChatJid(jid, ownJid) ||
            (ownLid.isNotBlank() && StealthMatrixManager.isSelfChatJid(jid, ownLid))
}

internal val LocalSelfChatIdentity = androidx.compose.runtime.compositionLocalOf { SelfChatIdentity() }

/** "Hanzala (You)". Uses your WhatsApp name when Wupp knows it, else the chat's own title. */
internal fun selfChatTitle(chat: ChatEntity, self: SelfChatIdentity): String {
    val suffix = appString(R.string.home_self_chat_title, "").trim()
    val base = self.pushName.trim().ifBlank { chatListTitle(chat) }
        .removeSuffix("(You)").let { if (suffix.isNotBlank()) it.removeSuffix(suffix) else it }.trim()
    return appString(R.string.home_self_chat_title, base)
}

/**
 * Messages to yourself never get a read receipt, so WhatsApp shows them as read once sent.
 * Still-sending messages keep their clock.
 */
internal fun selfChatTickStatus(status: String): String =
    if (com.wa.beastclient.data.db.WaDao.deliveryRank(status) >= 1) "READ" else status

internal fun chatListTitle(chat: ChatEntity): String {
    val raw = chat.name.ifBlank { chat.jid.substringBefore("@") }
    if (chat.isGroup || chat.jid.endsWith("@lid")) return raw
    val looksLikeNumber = raw.isNotEmpty() && raw.all { it.isDigit() || it == '+' || it == ' ' || it == '-' }
    if (!looksLikeNumber) return raw
    return com.wa.beastclient.domain.contacts.DeviceContactFallbackResolver
        .formatIntlPhoneCompact(raw)
        .ifBlank { raw }
}

/** Saved contacts first, then people with a chat, then named before bare numbers, then by name. */
internal val contactPickerOrder: Comparator<DirectoryPerson> =
    compareByDescending<DirectoryPerson> { it.isSaved }
        .thenByDescending { it.hasChat }
        .thenBy { ContactDirectory.looksLikeNumber(it.name) }
        .thenBy { it.displayName.lowercase() }

/** [query] is already trimmed and lowercased; [queryDigits] holds its digits. */
internal fun DirectoryPerson.matchesPickerQuery(query: String, queryDigits: String): Boolean =
    displayName.lowercase().contains(query) ||
        jid.lowercase().contains(query) ||
        (queryDigits.length >= 3 && (
            phone.filter { it.isDigit() }.contains(queryDigits) ||
                jid.substringBefore("@").contains(queryDigits)
            ))

/** Row model for the pickers, which draw chat rows. */
private fun DirectoryPerson.toPickerChat(): ChatEntity = ChatEntity(
    jid = jid,
    name = displayName,
    avatarPath = avatarPath,
    aboutText = aboutText,
    isFavorite = isSaved,
    lastMessageTimestamp = lastMessageTimestamp
)

