package com.carlese.dispensa.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.carlese.dispensa.app.ui.components.DispensaFilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.model.House
import com.carlese.dispensa.app.ui.theme.LocalDispensaAccent
import com.carlese.dispensa.app.ui.theme.LocalOnDispensaAccent
import com.carlese.dispensa.app.data.model.HouseMember
import com.carlese.dispensa.app.data.model.StorageSpace
import com.carlese.dispensa.app.ui.components.AddSpaceDialog
import com.carlese.dispensa.app.ui.components.ClearTextTrailingIcon
import com.carlese.dispensa.app.ui.components.LabeledField
import com.carlese.dispensa.app.ui.components.SentenceCaseKeyboardOptions
import com.carlese.dispensa.app.ui.components.SwipeActionRow
import com.carlese.dispensa.app.ui.components.spaceDefaultDescription
import com.carlese.dispensa.app.ui.components.spaceDefaultName
import com.carlese.dispensa.app.ui.components.spaceIconFor
import com.carlese.dispensa.app.ui.viewmodel.HouseDashboardData
import kotlinx.coroutines.delay
import com.carlese.dispensa.app.ui.components.TabHeaderCard
import com.carlese.dispensa.app.ui.components.TabHeaderIcon
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HouseTab(
    data: HouseDashboardData,
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    onSelectHouse: (String) -> Unit,
    onCreateHouse: (String) -> Unit,
    onRenameHouse: (House, String) -> Unit,
    onDeleteHouse: (House) -> Unit,
    onJoinHouse: (String) -> Unit,
    onRenameMember: (HouseMember, String) -> Unit,
    onRemoveMember: (HouseMember) -> Unit,
    onUpdateSpace: (StorageSpace, String, String, String) -> Unit,
    onDeleteSpace: (StorageSpace, String?) -> Unit,
    onSpacesReordered: (List<StorageSpace>) -> Unit,
    spacesFocusToken: Int = 0,
    onSpacesFocusConsumed: () -> Unit = {},
    onShowFeedback: (String) -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var inviteInput by remember { mutableStateOf("") }
    var inviteFocused by remember { mutableStateOf(false) }
    val inviteBringIntoView = remember { BringIntoViewRequester() }
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(inviteFocused, imeVisible) {
        if (inviteFocused && imeVisible) {
            delay(120)
            inviteBringIntoView.bringIntoView()
        }
    }
    var showCreateHouseDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var editingSpace by remember { mutableStateOf<StorageSpace?>(null) }
    var deletingSpace by remember { mutableStateOf<StorageSpace?>(null) }
    var spaceActionsTarget by remember { mutableStateOf<StorageSpace?>(null) }
    var memberActionsTarget by remember { mutableStateOf<HouseMember?>(null) }
    var renamingMember by remember { mutableStateOf<HouseMember?>(null) }
    var removingMember by remember { mutableStateOf<HouseMember?>(null) }
    var houseActionsOpen by remember { mutableStateOf(false) }
    var deleteHouseTarget by remember { mutableStateOf<House?>(null) }

    val activeHouse = data.activeHouse
    val isOwner = activeHouse?.ownerId == currentUserId
    val spacesListState = rememberLazyListState()
    var highlightSpaces by remember { mutableStateOf(false) }
    var draggingSpaceId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    var dragPreviewOrder by remember { mutableStateOf<List<StorageSpace>?>(null) }
    var pendingOrderIds by remember { mutableStateOf<List<String>?>(null) }
    val rowPitchPx = with(LocalDensity.current) { 66.dp.toPx() }
    val displayedSpaces = dragPreviewOrder ?: data.spaces
    // The pointer-input block can outlive a recomposition: read the latest
    // spaces through a State instead of capturing this parameter by value.
    val latestData by rememberUpdatedState(data)

    // Keep showing the dragged order until Firestore emits the saved one, so
    // releasing the card does not make the list jump back for a moment.
    LaunchedEffect(data.spaces, pendingOrderIds) {
        val pending = pendingOrderIds ?: return@LaunchedEffect
        if (data.spaces.map { it.id } == pending) {
            dragPreviewOrder = null
            pendingOrderIds = null
        }
    }
    LaunchedEffect(pendingOrderIds) {
        if (pendingOrderIds == null) return@LaunchedEffect
        delay(2500)
        if (pendingOrderIds != null) {
            dragPreviewOrder = null
            pendingOrderIds = null
        }
    }

    // When "Edit spaces" is chosen from the pantry screen, scroll to and
    // briefly highlight the household spaces card.
    LaunchedEffect(spacesFocusToken) {
        if (spacesFocusToken <= 0) return@LaunchedEffect
        highlightSpaces = true
        val spacesIndex = if (data.houses.size > 1) 3 else 2
        delay(120)
        spacesListState.animateScrollToItem(spacesIndex)
        delay(1600)
        highlightSpaces = false
        onSpacesFocusConsumed()
    }

    LazyColumn(
        state = spacesListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TabHeaderCard(
                title = stringResource(R.string.nav_house),
                subtitle = stringResource(R.string.house_subtitle),
                icon = { TabHeaderIcon(Icons.Rounded.Home) },
                content = if (userEmail.isNullOrBlank()) {
                    {
                        Button(
                            onClick = onSignInWithGoogle,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("house_guest_sign_in_button")
                        ) {
                            Text(stringResource(R.string.settings_sign_in_google))
                        }
                    }
                } else null
            )
        }

        // House Switcher if user has multiple houses
        if (data.houses.size > 1) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.house_your_houses),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        data.houses.forEach { house ->
                            DispensaFilterChip(
                                selected = house.id == activeHouse?.id,
                                onClick = { onSelectHouse(house.id) },
                                label = { Text(house.name) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Home,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
                }
            }
        }

        // Casa: La mia casa e Unisciti in un unico blocco
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (activeHouse != null) {
                        Text(
                            text = stringResource(R.string.house_my_home),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Home,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = activeHouse.name,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = "${stringResource(R.string.house_members)}: ${activeHouse.memberUids.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isOwner) {
                                IconButton(
                                    onClick = { houseActionsOpen = true },
                                    modifier = Modifier.testTag("house_actions_button")
                                ) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.house_actions))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        if (!userEmail.isNullOrBlank()) {
                        val inviteCopiedMessage = stringResource(R.string.house_invite_copied, activeHouse.inviteCode)
                        val shareHouseText = stringResource(R.string.house_share_text, activeHouse.name, activeHouse.inviteCode)
                        val shareHouseTitle = stringResource(R.string.house_share_code)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.house_invite_code),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = activeHouse.inviteCode,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(activeHouse.inviteCode))
                                            onShowFeedback(inviteCopiedMessage)
                                        },
                                        modifier = Modifier.testTag("copy_invite_code_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.house_copy_code))
                                    }
                                    IconButton(
                                        onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    shareHouseText
                                                )
                                            }
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, shareHouseTitle)
                                            )
                                        },
                                        modifier = Modifier.testTag("share_invite_code_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.house_share))
                                    }
                                }
                            }
                        }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.house_members),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (data.members.isEmpty()) {
                            Text(
                                text = userDisplayName,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            data.members.forEach { member ->
                                val canManage = member.userId == currentUserId || isOwner
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .combinedClickable(
                                            onClick = { if (canManage) memberActionsTarget = member },
                                            onLongClick = { if (canManage) memberActionsTarget = member }
                                        )
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            if (!member.photoUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = member.photoUrl,
                                                    contentDescription = member.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = memberInitials(member.displayName),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (member.userId == currentUserId) {
                                                "${member.displayName} (${stringResource(R.string.member_you)})"
                                            } else {
                                                member.displayName
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = if (member.role == "OWNER") {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = stringResource(
                                if (member.role == "OWNER") R.string.member_role_owner
                                else R.string.member_role_member
                            ),
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        if (canManage) {
                                            IconButton(
                                                onClick = { memberActionsTarget = member },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("member_actions_${member.userId}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.MoreVert,
                                                    contentDescription = stringResource(R.string.house_member_actions),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.house_join_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        TextButton(
                            onClick = {
                                val clip = runCatching {
                                    clipboard.getText()?.text
                                }.getOrNull()
                                val code = clip
                                    ?.uppercase()
                                    ?.filter { it.isLetterOrDigit() }
                                    ?.take(16)
                                if (!code.isNullOrBlank()) inviteInput = code
                            },
                            modifier = Modifier.testTag("paste_invite_code_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.house_paste), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(inviteBringIntoView)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (inviteInput.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.house_invite_placeholder),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        BasicTextField(
                                            value = inviteInput,
                                            onValueChange = {
                                                inviteInput = it.uppercase()
                                                    .filter { c -> c.isLetterOrDigit() }
                                                    .take(16)
                                            },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .onFocusChanged { inviteFocused = it.isFocused }
                                                .testTag("join_house_code_input")
                                        )
                                    }
                                    ClearTextTrailingIcon(inviteInput) { inviteInput = "" }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (inviteInput.isNotBlank()) {
                                        onJoinHouse(inviteInput)
                                        inviteInput = ""
                                    }
                                },
                                enabled = inviteInput.length >= 6,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("join_house_button")
                            ) {
                                Icon(Icons.Rounded.GroupAdd, contentDescription = stringResource(R.string.house_join))
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { showCreateHouseDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LocalDispensaAccent.current,
                            contentColor = LocalOnDispensaAccent.current
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("create_new_house_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.house_create_house))
                    }
                
                }
            }
        }

        // Spaces Management Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = androidx.compose.foundation.BorderStroke(
                    if (highlightSpaces) 2.dp else 1.dp,
                    if (highlightSpaces) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.house_my_spaces),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.house_spaces_reorder_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        displayedSpaces.forEach { space ->
                            val itemCount = data.items.count { it.spaceId == space.id }
                            val isDragging = draggingSpaceId == space.id
                            key(space.id) {
                            SwipeActionRow(
                                onSwipeStartToEnd = { deletingSpace = space },
                                onSwipeEndToStart = { editingSpace = space },
                                startIcon = Icons.Rounded.DeleteOutline,
                                startLabel = stringResource(R.string.action_delete),
                                endIcon = Icons.Rounded.Edit,
                                endLabel = stringResource(R.string.space_edit_action),
                                enableStartToEnd = data.spaces.size > 1,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .zIndex(if (isDragging) 1f else 0f)
                                    .offset {
                                        IntOffset(
                                            0,
                                            if (isDragging) dragOffset.roundToInt() else 0
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isDragging) {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            } else {
                                                // Opaque like the card behind it: the
                                                // swipe colors must only show where
                                                // the row has moved away.
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            }
                                        )
                                        .border(
                                            width = if (isDragging) 1.dp else 0.dp,
                                            color = if (isDragging) {
                                                MaterialTheme.colorScheme.outlineVariant
                                            } else {
                                                Color.Transparent
                                            },
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .combinedClickable(
                                            onClick = { spaceActionsTarget = space },
                                            onLongClick = { spaceActionsTarget = space }
                                        )
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = spaceIconFor(space.iconKey),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = space.name.ifBlank { spaceDefaultName(space.iconKey) },
                                                style = MaterialTheme.typography.bodyLarge,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (itemCount == 1) stringResource(R.string.house_product_one) else stringResource(R.string.house_products_count, itemCount),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { spaceActionsTarget = space },
                                        modifier = Modifier.testTag("space_actions_${space.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.MoreVert,
                                            contentDescription = stringResource(R.string.house_space_actions),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("space_drag_${space.id}")
                                            .pointerInput(space.id) {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        draggingSpaceId = space.id
                                                        dragOffset = 0f
                                                        pendingOrderIds = null
                                                        dragPreviewOrder = dragPreviewOrder ?: latestData.spaces
                                                    },
                                                    onDrag = { change, amount ->
                                                        change.consume()
                                                        dragOffset += amount.y
                                                        val current = dragPreviewOrder ?: latestData.spaces
                                                        val from = current.indexOfFirst { it.id == space.id }
                                                        if (from >= 0) {
                                                            val steps = (dragOffset / rowPitchPx).roundToInt()
                                                            val target = (from + steps)
                                                                .coerceIn(0, current.lastIndex)
                                                            if (target != from) {
                                                                dragPreviewOrder = current.toMutableList().apply {
                                                                    add(target, removeAt(from))
                                                                }
                                                                // The card now lives in another slot:
                                                                // compensate so it stays under the finger.
                                                                dragOffset -= (target - from) * rowPitchPx
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val finalOrder = dragPreviewOrder
                                                        if (finalOrder != null &&
                                                            finalOrder.map { it.id } != latestData.spaces.map { it.id }
                                                        ) {
                                                            pendingOrderIds = finalOrder.map { it.id }
                                                            onSpacesReordered(finalOrder)
                                                        } else {
                                                            dragPreviewOrder = null
                                                            pendingOrderIds = null
                                                        }
                                                        draggingSpaceId = null
                                                        dragOffset = 0f
                                                    },
                                                    onDragCancel = {
                                                        draggingSpaceId = null
                                                        dragOffset = 0f
                                                        dragPreviewOrder = null
                                                        pendingOrderIds = null
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragIndicator,
                                            contentDescription = stringResource(R.string.house_space_drag_handle),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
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

    }

    if (showCreateHouseDialog) {
        var newHouseName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateHouseDialog = false },
            title = { Text(stringResource(R.string.house_create_house_title)) },
            text = {
                LabeledField(
                    label = stringResource(R.string.house_name_hint),
                    modifier = Modifier.fillMaxWidth(),
                    labelBackground = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    OutlinedTextField(
                        value = newHouseName,
                        onValueChange = { newHouseName = it.take(60) },
                        singleLine = true,
                        keyboardOptions = SentenceCaseKeyboardOptions,
                        trailingIcon = {
                            ClearTextTrailingIcon(newHouseName) { newHouseName = "" }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateHouse(newHouseName.trim())
                        showCreateHouseDialog = false
                    },
                    enabled = newHouseName.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalDispensaAccent.current,
                        contentColor = LocalOnDispensaAccent.current
                    )
                ) {
                    Text(stringResource(R.string.action_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateHouseDialog = false }) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        )
    }

    if (showRenameDialog && activeHouse != null) {
        var updatedName by remember { mutableStateOf(activeHouse.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(stringResource(R.string.house_rename_title)) },
            text = {
                LabeledField(
                    label = stringResource(R.string.house_name_label),
                    modifier = Modifier.fillMaxWidth(),
                    labelBackground = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    OutlinedTextField(
                        value = updatedName,
                        onValueChange = { updatedName = it.take(60) },
                        singleLine = true,
                        keyboardOptions = SentenceCaseKeyboardOptions,
                        trailingIcon = {
                            ClearTextTrailingIcon(updatedName) { updatedName = "" }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameHouse(activeHouse, updatedName.trim())
                        showRenameDialog = false
                    },
                    enabled = updatedName.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalDispensaAccent.current,
                        contentColor = LocalOnDispensaAccent.current
                    )
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        )
    }

    editingSpace?.let { space ->
        AddSpaceDialog(
            initialName = space.name.ifBlank { spaceDefaultName(space.iconKey) },
            initialDescription = space.description.ifBlank { spaceDefaultDescription(space.iconKey) },
            initialIconKey = space.iconKey,
            title = stringResource(R.string.space_edit_title),
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = { editingSpace = null },
            onConfirm = { name, description, iconKey ->
                onUpdateSpace(space, name, description, iconKey)
                editingSpace = null
            }
        )
    }

    deletingSpace?.let { space ->
        val itemsInSpace = data.items.count { it.spaceId == space.id }
        val otherSpaces = data.spaces.filter { it.id != space.id }
        var targetSpaceId by remember(space.id) {
            mutableStateOf(otherSpaces.firstOrNull()?.id.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { deletingSpace = null },
            title = { Text(stringResource(R.string.space_delete_confirm)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (itemsInSpace == 0) {
                            stringResource(R.string.space_delete_empty, space.name)
                        } else {
                            stringResource(R.string.space_delete_has_items, space.name, itemsInSpace)
                        }
                    )
                    if (itemsInSpace > 0) {
                        otherSpaces.forEach { target ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { targetSpaceId = target.id }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = targetSpaceId == target.id,
                                    onClick = { targetSpaceId = target.id }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = spaceIconFor(target.iconKey),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(target.name)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSpace(space, if (itemsInSpace > 0) targetSpaceId else null)
                        deletingSpace = null
                    },
                    enabled = itemsInSpace == 0 || targetSpaceId.isNotBlank()
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSpace = null }) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        )
    }

    spaceActionsTarget?.let { space ->
        val itemCount = data.items.count { it.spaceId == space.id }
        ContextActionsSheet(
            title = space.name,
            subtitle = if (itemCount == 1) {
                stringResource(R.string.house_product_one)
            } else {
                stringResource(R.string.house_products_count, itemCount)
            },
            icon = spaceIconFor(space.iconKey),
            actions = buildList {
                add(
                    ContextAction(
                        icon = Icons.Rounded.Edit,
                        label = stringResource(R.string.space_edit_action)
                    ) { editingSpace = space }
                )
                if (data.spaces.size > 1) {
                    add(
                        ContextAction(
                            icon = Icons.Rounded.DeleteOutline,
                            label = stringResource(R.string.space_delete_action),
                            destructive = true
                        ) { deletingSpace = space }
                    )
                }
            },
            onDismiss = { spaceActionsTarget = null }
        )
    }

    if (houseActionsOpen && activeHouse != null) {
        ContextActionsSheet(
            title = activeHouse.name,
            subtitle = stringResource(R.string.house_members_count, activeHouse.memberUids.size),
            icon = Icons.Rounded.Home,
            actions = buildList {
                add(
                    ContextAction(
                        icon = Icons.Rounded.Edit,
                        label = stringResource(R.string.house_rename_action)
                    ) { showRenameDialog = true }
                )
                add(
                    ContextAction(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.house_delete_action),
                        destructive = true
                    ) { deleteHouseTarget = activeHouse }
                )
            },
            onDismiss = { houseActionsOpen = false }
        )
    }

    deleteHouseTarget?.let { house ->
        AlertDialog(
            onDismissRequest = { deleteHouseTarget = null },
            title = { Text(stringResource(R.string.house_delete_confirm)) },
            text = {
                Text(stringResource(R.string.house_delete_message, house.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteHouse(house)
                        deleteHouseTarget = null
                    }
                ) {
                    Text("Elimina", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteHouseTarget = null }) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        )
    }

    memberActionsTarget?.let { member ->
        val isMe = member.userId == currentUserId
        val actions = buildList {
            if (isMe) {
                add(
                    ContextAction(
                        icon = Icons.Rounded.Edit,
                        label = stringResource(R.string.member_edit_name)
                    ) { renamingMember = member }
                )
            }
            if (isMe && member.role != "OWNER") {
                add(
                    ContextAction(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        label = stringResource(R.string.member_leave_house),
                        destructive = true
                    ) { removingMember = member }
                )
            }
            if (!isMe && isOwner) {
                add(
                    ContextAction(
                        icon = Icons.Rounded.PersonRemove,
                        label = stringResource(R.string.member_remove),
                        destructive = true
                    ) { removingMember = member }
                )
            }
        }
        ContextActionsSheet(
            title = member.displayName,
            subtitle = if (member.role == "OWNER") stringResource(R.string.member_role_owner) else stringResource(R.string.member_role_member),
            icon = Icons.Rounded.Person,
            actions = actions,
            onDismiss = { memberActionsTarget = null }
        )
    }

    renamingMember?.let { member ->
        var newName by remember(member.userId) { mutableStateOf(member.displayName) }
        AlertDialog(
            onDismissRequest = { renamingMember = null },
            title = { Text(stringResource(R.string.member_edit_name)) },
            text = {
                LabeledField(
                    label = stringResource(R.string.member_display_name),
                    modifier = Modifier.fillMaxWidth(),
                    labelBackground = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(80) },
                        singleLine = true,
                        keyboardOptions = SentenceCaseKeyboardOptions,
                        trailingIcon = {
                            ClearTextTrailingIcon(newName) { newName = "" }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.trim().isNotEmpty()) {
                            onRenameMember(member, newName.trim())
                            renamingMember = null
                        }
                    },
                    enabled = newName.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalDispensaAccent.current,
                        contentColor = LocalOnDispensaAccent.current
                    )
                ) {
                    Text("Salva")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingMember = null }) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        )
    }

    removingMember?.let { member ->
        val isMe = member.userId == currentUserId
        AlertDialog(
            onDismissRequest = { removingMember = null },
            title = { Text(if (isMe) stringResource(R.string.member_leave_confirm) else stringResource(R.string.member_remove_confirm)) },
            text = {
                Text(
                    if (isMe) {
                        stringResource(R.string.member_leave_warning)
                    } else {
                        stringResource(R.string.member_removed_warning, member.displayName)
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveMember(member)
                        removingMember = null
                    }
                ) {
                    Text(if (isMe) stringResource(R.string.action_leave) else stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { removingMember = null }) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        )
    }
}

private fun memberInitials(name: String): String =
    name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "U" }

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

