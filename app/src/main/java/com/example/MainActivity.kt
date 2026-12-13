package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppDatabase
import com.example.data.preferences.ThemePreferences
import com.example.data.repository.LiquidCallRepository
import com.example.ui.LiquidCallViewModel
import com.example.ui.components.DockTab
import com.example.ui.components.LiquidAmbientBackdrop
import com.example.ui.components.LiquidGlassDock
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidIcons
import com.example.ui.screens.ActiveCallOverlay
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.ContactDetailSheet
import com.example.ui.screens.ContactEditorSheet
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.IncomingCallOverlay
import com.example.ui.screens.KeypadScreen
import com.example.ui.screens.RecentsScreen
import com.example.ui.screens.SpamShieldSheet
import com.example.ui.screens.ThemeStudioSheet
import com.example.ui.theme.LiquidCallTheme
import com.example.ui.theme.LocalLiquidColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val themePrefs = ThemePreferences(applicationContext)
        val repository = LiquidCallRepository(database, themePrefs)

        setContent {
            val viewModel: LiquidCallViewModel = viewModel(
                factory = LiquidCallViewModel.Factory(repository)
            )
            LiquidCallApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun LiquidCallApp(viewModel: LiquidCallViewModel) {
    val themeSettings by viewModel.themeSettings.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogs.collectAsStateWithLifecycle()
    val blockedNumbers by viewModel.blockedNumbers.collectAsStateWithLifecycle()
    val missedBadge by viewModel.unreadMissedCount.collectAsStateWithLifecycle()
    val dialedNumber by viewModel.dialedNumber.collectAsStateWithLifecycle()
    val activeThreadPhone by viewModel.activeThreadPhone.collectAsStateWithLifecycle()
    val activeThreadMessages by viewModel.activeThreadMessages.collectAsStateWithLifecycle()
    val selectedContact by viewModel.selectedContactDetail.collectAsStateWithLifecycle()
    val editorSheet by viewModel.editorSheet.collectAsStateWithLifecycle()
    val showThemeStudio by viewModel.showThemeStudio.collectAsStateWithLifecycle()
    val showSpamShield by viewModel.showSpamShield.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val incomingCall by viewModel.incomingCall.collectAsStateWithLifecycle()
    val bannerNotice by viewModel.bannerNotice.collectAsStateWithLifecycle()

    val blockedNormalizedSet = remember(blockedNumbers) {
        blockedNumbers.map { it.normalizedNumber }.toSet()
    }

    val dockReservedHeight = 104.dp

    LiquidCallTheme(settings = themeSettings) {
        val liquid = LocalLiquidColors.current
        Box(modifier = Modifier.fillMaxSize()) {
            // Animated water-light liquid glass backdrop (Default Pure White in Light Mode)
            LiquidAmbientBackdrop()

            if (activeThreadPhone != null) {
                val chatContact = viewModel.findContactByPhone(activeThreadPhone!!)
                ChatThreadScreen(
                    phoneNumber = activeThreadPhone!!,
                    contact = chatContact,
                    messages = activeThreadMessages,
                    onBack = viewModel::closeMessageThread,
                    onCall = { isVideo ->
                        viewModel.startCall(activeThreadPhone!!, chatContact, isVideo)
                    },
                    onSendMessage = viewModel::sendMessage,
                    onToggleReaction = viewModel::toggleMessageReaction,
                    onDeleteMessage = viewModel::deleteMessage,
                    onMarkRead = viewModel::markActiveThreadRead
                )
            } else {
                // Ultra-smooth directional liquid water-glass slide + spring bloom transition
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        val enterSlide = slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.84f,
                                stiffness = 340f
                            ),
                            initialOffsetX = { fullWidth ->
                                if (forward) fullWidth / 9 else -fullWidth / 9
                            }
                        )
                        val exitSlide = slideOutHorizontally(
                            animationSpec = tween(190, easing = FastOutSlowInEasing),
                            targetOffsetX = { fullWidth ->
                                if (forward) -fullWidth / 12 else fullWidth / 12
                            }
                        )
                        (enterSlide +
                            fadeIn(tween(230, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.975f,
                                animationSpec = spring(
                                    dampingRatio = 0.82f,
                                    stiffness = 340f
                                )
                            )) togetherWith
                            (exitSlide + fadeOut(tween(170, easing = FastOutSlowInEasing)))
                    },
                    label = "liquid_tab_transition"
                ) { tab ->
                    when (tab) {
                        DockTab.RECENTS -> RecentsScreen(
                            calls = callLogs,
                            contacts = contacts,
                            blockedNumbers = blockedNumbers,
                            onCall = { phone, contact, isVideo ->
                                viewModel.startCall(phone, contact, isVideo)
                            },
                            onInspectCall = viewModel::inspectRecentCall,
                            onBlockCallNumber = { phone, label ->
                                viewModel.blockNumber(phone, label, "Spam Call")
                            },
                            onDeleteCall = viewModel::deleteCallLog,
                            onClearAll = viewModel::clearAllCalls,
                            onOpenSpamShield = viewModel::openSpamShield,
                            onSimulateIncomingCall = viewModel::simulateIncomingCall,
                            onOpenThemes = viewModel::openThemeStudio,
                            onMarkMissedRead = viewModel::markMissedCallsRead,
                            bottomContentPadding = dockReservedHeight
                        )

                        DockTab.CONTACTS -> ContactsScreen(
                            contacts = contacts,
                            favorites = favorites,
                            onSelectContact = viewModel::openContactDetail,
                            onQuickCall = { c -> viewModel.startCall(c.phoneNumber, c) },
                            onQuickMessage = { c -> viewModel.openMessageThread(c.phoneNumber, c) },
                            onAddContact = { viewModel.openAddContact() },
                            onOpenThemes = viewModel::openThemeStudio,
                            bottomContentPadding = dockReservedHeight
                        )

                        DockTab.KEYPAD -> KeypadScreen(
                            dialedNumber = dialedNumber,
                            contacts = contacts,
                            keypadTonesEnabled = themeSettings.keypadTonesEnabled,
                            onDigitPress = viewModel::appendDigit,
                            onBackspace = viewModel::backspaceDigit,
                            onClearAll = viewModel::clearDialedNumber,
                            onPlaceCall = { phone, contact ->
                                viewModel.startCall(phone, contact, isVideo = false)
                            },
                            onPlaceFaceTime = { phone, contact ->
                                viewModel.startCall(phone, contact, isVideo = true)
                            },
                            onAddNumber = { phone -> viewModel.openAddContact(phone) },
                            onSimulateIncomingCall = viewModel::simulateIncomingCall,
                            onOpenSpamShield = viewModel::openSpamShield,
                            onOpenThemes = viewModel::openThemeStudio,
                            bottomContentPadding = dockReservedHeight
                        )
                    }
                }

                // Floating Water Liquid Glass Dock: ONLY Recents & Contacts in pill + detached Dialpad orb
                LiquidGlassDock(
                    selectedTab = selectedTab,
                    onSelectTab = viewModel::selectTab,
                    missedCallsBadge = missedBadge,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Floating Liquid Glass Status Banner (Spam Blocked / Quick Reply Sent)
            AnimatedVisibility(
                visible = bannerNotice != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(240)),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(200)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                bannerNotice?.let { msg ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        elevated = true
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = LiquidIcons.SpamShield,
                                contentDescription = null,
                                tint = liquid.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelLarge,
                                color = liquid.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Full-Screen Active Call Overlay (Hold, FaceTime, Call Recording, Wallpapers)
            AnimatedVisibility(
                visible = activeCall != null,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(260)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(220))
            ) {
                activeCall?.let { session ->
                    ActiveCallOverlay(
                        session = session,
                        callWallpaper = themeSettings.callWallpaper,
                        onSelectCallWallpaper = viewModel::selectCallWallpaper,
                        onToggleMute = viewModel::toggleCallMute,
                        onToggleSpeaker = viewModel::toggleCallSpeaker,
                        onToggleHold = viewModel::toggleCallHold,
                        onToggleFaceTime = viewModel::toggleCallFaceTime,
                        onRecordingStateChanged = viewModel::setCallRecordingState,
                        onRecordingSaved = viewModel::saveCallRecording,
                        onEndCall = viewModel::endActiveCall
                    )
                }
            }

            // Full-Screen iPhone 18 Pro Max Incoming Call Overlay
            AnimatedVisibility(
                visible = incomingCall != null,
                enter = slideInVertically(initialOffsetY = { -it / 3 }) + fadeIn(tween(280)),
                exit = fadeOut(tween(220))
            ) {
                incomingCall?.let { incoming ->
                    IncomingCallOverlay(
                        session = incoming,
                        callWallpaper = themeSettings.callWallpaper,
                        onAcceptAudio = { viewModel.acceptIncomingCall(asFaceTime = false) },
                        onAcceptFaceTime = { viewModel.acceptIncomingCall(asFaceTime = true) },
                        onDecline = viewModel::declineIncomingCall,
                        onQuickReplyDecline = viewModel::quickReplyDeclineIncoming,
                        onBlockSpam = viewModel::blockIncomingSpam,
                        onSaveIdentifiedContact = viewModel::saveIncomingAsContact
                    )
                }
            }

            // Contact Detail Bottom Sheet
            selectedContact?.let { contact ->
                val isBlocked = blockedNormalizedSet.contains(
                    LiquidCallRepository.normalizePhone(contact.phoneNumber)
                )
                ContactDetailSheet(
                    contact = contact,
                    isBlocked = isBlocked,
                    onDismiss = viewModel::dismissContactDetail,
                    onCall = { isVideo ->
                        viewModel.dismissContactDetail()
                        viewModel.startCall(contact.phoneNumber, contact, isVideo)
                    },
                    onMessage = {
                        viewModel.openMessageThread(contact.phoneNumber, contact)
                    },
                    onToggleFavorite = { viewModel.toggleFavorite(contact) },
                    onToggleBlock = { viewModel.toggleBlockContact(contact) },
                    onEdit = { viewModel.openEditContact(contact) },
                    onDelete = { viewModel.deleteContact(contact) }
                )
            }

            // Contact Add / Edit Sheet
            editorSheet?.let { sheet ->
                ContactEditorSheet(
                    existingContact = sheet.editingContact,
                    prefillPhone = sheet.prefillPhone,
                    onDismiss = viewModel::dismissEditor,
                    onSave = viewModel::saveContact
                )
            }

            // Caller ID & Spam Call Shield Sheet
            if (showSpamShield) {
                SpamShieldSheet(
                    contacts = contacts,
                    blockedNumbers = blockedNumbers,
                    autoBlockSpam = themeSettings.autoBlockSpam,
                    onToggleAutoBlock = viewModel::setAutoBlockSpam,
                    onBlockNumber = viewModel::blockNumber,
                    onUnblockNumber = viewModel::unblockNumber,
                    onPreviewIncomingCallerId = viewModel::previewIncomingCallerId,
                    onTestSpamIncoming = viewModel::triggerSpamTestIncoming,
                    onDismiss = viewModel::dismissSpamShield
                )
            }

            // Liquid Glass Theme Studio Sheet
            if (showThemeStudio) {
                ThemeStudioSheet(
                    settings = themeSettings,
                    onSelectPalette = viewModel::selectPalette,
                    onSelectDarkMode = viewModel::selectDarkMode,
                    onSelectCallWallpaper = viewModel::selectCallWallpaper,
                    onFrostDepthChange = viewModel::setFrostDepth,
                    onKeypadTonesToggle = viewModel::setKeypadTones,
                    onDismiss = viewModel::dismissThemeStudio
                )
            }
        }
    }
}
