package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AccountStatus
import com.example.core.model.AuditLogEntry
import com.example.core.model.ModulePermission
import com.example.core.model.RoleDefinition
import com.example.core.model.UiState
import com.example.core.model.UserAccount
import com.example.core.model.UserRole
import com.example.core.ui.components.NexoraAccountStatusBadge
import com.example.core.ui.components.NexoraEmptyState
import com.example.core.ui.components.NexoraErrorBanner
import com.example.core.ui.components.NexoraLoadingState
import com.example.core.ui.components.NexoraOutlinedButton
import com.example.core.ui.components.NexoraPrimaryButton
import com.example.core.ui.components.NexoraRoleBadge
import com.example.core.ui.components.NexoraSectionHeader
import com.example.core.ui.components.NexoraStatusBadge
import com.example.ui.theme.NexoraMonoBody
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoFg
import com.example.ui.theme.StatusVerifiedFg
import com.example.ui.theme.StitchPrimary
import com.example.ui.theme.StitchSecondary
import java.text.SimpleDateFormat
import java.util.Locale

private enum class UserStatusFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    ACTIVE("Active"),
    DEACTIVATED("Deactivated")
}

@Composable
fun UsersRbacTab(
    currentUser: UserAccount?,
    usersState: UiState<List<UserAccount>>,
    rolesState: UiState<List<RoleDefinition>>,
    auditLogsState: UiState<List<AuditLogEntry>>,
    isBusy: Boolean,
    showCreateDialogExternal: Boolean,
    onDismissCreateDialogExternal: () -> Unit,
    onOpenCreateDialog: () -> Unit,
    onPreProvisionUser: (
        loginId: String,
        displayName: String,
        email: String,
        role: UserRole,
        status: AccountStatus,
        permissions: List<String>,
        department: String,
        phone: String,
        notes: String,
        onComplete: () -> Unit
    ) -> Unit,
    onUpdateUserRbac: (
        userDocId: String,
        loginId: String,
        role: UserRole,
        status: AccountStatus,
        permissions: List<String>,
        department: String,
        phone: String,
        notes: String,
        previousStatus: AccountStatus?,
        onComplete: () -> Unit
    ) -> Unit
) {
    val isSuperAdmin = currentUser?.canManageInstitution() == true
    val roles = (rolesState as? UiState.Success)?.data.orEmpty()
    val allLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(UserStatusFilter.ALL) }
    var editingUser by remember { mutableStateOf<UserAccount?>(null) }
    var historyUser by remember { mutableStateOf<UserAccount?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("users_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NexoraSectionHeader(
                title = if (isSuperAdmin) "User & Access Directory" else "My Account Access",
                subtitle = if (isSuperAdmin) {
                    "Create institutional accounts, assign roles, and control module permissions"
                } else {
                    "Only Super Admin can create accounts or change roles and permissions"
                }
            )
        }

        if (isSuperAdmin) {
            item {
                NexoraPrimaryButton(
                    text = stringResource(id = R.string.action_create_user),
                    onClick = onOpenCreateDialog,
                    leadingIcon = Icons.Rounded.PersonAdd,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_user_button")
                )
            }

            item {
                Surface(
                    color = StatusInfoBg,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, StitchPrimary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = StitchSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "No passwords are ever stored in Firestore. Users authenticate via verified Google Sign-In and receive role permissions enforced server-side.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusInfoFg
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search name, email, or Login ID") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("users_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UserStatusFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        when (usersState) {
            is UiState.Loading -> item { NexoraLoadingState(label = "Loading accounts from Firestore…") }
            is UiState.Error -> item { NexoraErrorBanner(message = usersState.message) }
            is UiState.Success -> {
                val filtered = usersState.data.filter { user ->
                    val statusMatch = when (selectedFilter) {
                        UserStatusFilter.ALL -> true
                        UserStatusFilter.PENDING -> user.resolvedStatus() == AccountStatus.PENDING_APPROVAL
                        UserStatusFilter.ACTIVE -> user.resolvedStatus() == AccountStatus.ACTIVE
                        UserStatusFilter.DEACTIVATED -> user.resolvedStatus() == AccountStatus.DEACTIVATED
                    }
                    val q = searchQuery.trim().lowercase(Locale.ROOT)
                    val queryMatch = q.isEmpty() ||
                        user.displayName.lowercase(Locale.ROOT).contains(q) ||
                        user.email.lowercase(Locale.ROOT).contains(q) ||
                        user.loginId.lowercase(Locale.ROOT).contains(q)
                    statusMatch && queryMatch
                }

                if (filtered.isEmpty()) {
                    item {
                        NexoraEmptyState(
                            title = if (searchQuery.isNotBlank()) "No Matching Users" else "No Accounts in View",
                            description = if (searchQuery.isNotBlank()) {
                                "Try clearing your search or selecting another status filter."
                            } else {
                                "Signed-in users and Super Admin created accounts appear here."
                            },
                            icon = Icons.Rounded.Group
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { user ->
                        val isSelfSuperAdmin = isSuperAdmin && user.userId == currentUser?.userId
                        UserAccountCard(
                            user = user,
                            canManage = isSuperAdmin,
                            isSelfSuperAdmin = isSelfSuperAdmin,
                            isBusy = isBusy,
                            onEdit = { editingUser = user },
                            onHistory = { historyUser = user },
                            onToggleStatus = {
                                val nextStatus = if (user.resolvedStatus() == AccountStatus.ACTIVE) {
                                    AccountStatus.DEACTIVATED
                                } else {
                                    AccountStatus.ACTIVE
                                }
                                onUpdateUserRbac(
                                    user.id,
                                    user.loginId,
                                    user.resolvedRole(),
                                    nextStatus,
                                    user.permissions,
                                    user.department,
                                    user.phone,
                                    user.notes,
                                    user.resolvedStatus()
                                ) {}
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    if (showCreateDialogExternal && isSuperAdmin) {
        CreateAccountDialog(
            roles = roles,
            isBusy = isBusy,
            onDismiss = onDismissCreateDialogExternal,
            onSave = { loginId, name, email, role, status, perms, dept, phone, notes ->
                onPreProvisionUser(
                    loginId, name, email, role, status, perms, dept, phone, notes,
                    onDismissCreateDialogExternal
                )
            }
        )
    }

    editingUser?.let { target ->
        EditUserRbacDialog(
            user = target,
            roles = roles,
            isSelfSuperAdmin = isSuperAdmin && target.userId == currentUser?.userId,
            isBusy = isBusy,
            onDismiss = { editingUser = null },
            onSave = { loginId, role, status, perms, dept, phone, notes ->
                onUpdateUserRbac(
                    target.id,
                    loginId,
                    role,
                    status,
                    perms,
                    dept,
                    phone,
                    notes,
                    target.resolvedStatus()
                ) { editingUser = null }
            }
        )
    }

    historyUser?.let { target ->
        val matchingLogs = allLogs.filter {
            it.actorUid == target.userId ||
                it.targetId == target.id ||
                (target.email.isNotBlank() && it.actorEmail.equals(target.email, ignoreCase = true))
        }
        UserHistoryDialog(
            user = target,
            logs = matchingLogs,
            onDismiss = { historyUser = null }
        )
    }
}

@Composable
private fun UserAccountCard(
    user: UserAccount,
    canManage: Boolean,
    isSelfSuperAdmin: Boolean,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onToggleStatus: () -> Unit
) {
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    val lastLoginLabel = if (user.preProvisioned) {
        "Pre-provisioned · Awaiting sign-in"
    } else {
        user.lastLoginAt?.toDate()?.let { "Last login: ${formatter.format(it)}" } ?: "Last login: Recorded"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_card_${user.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (user.loginId.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "ID: ${user.loginId}",
                            style = NexoraMonoBody,
                            color = StitchPrimary
                        )
                    }
                }
                if (user.preProvisioned) {
                    NexoraStatusBadge(
                        label = "Provisioned",
                        backgroundColor = StatusInfoBg,
                        contentColor = StatusInfoFg
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexoraRoleBadge(role = user.resolvedRole())
                NexoraAccountStatusBadge(status = user.resolvedStatus())
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${user.permissions.size} module permissions · $lastLoginLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (user.department.isNotBlank() || user.phone.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = listOf(user.department, user.phone).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (canManage) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NexoraOutlinedButton(
                        text = "Edit Access",
                        onClick = onEdit,
                        enabled = !isBusy,
                        leadingIcon = Icons.Rounded.Edit,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_user_${user.id}")
                    )
                    IconButton(
                        onClick = onHistory,
                        modifier = Modifier.testTag("history_user_${user.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "View activity history for ${user.displayName}",
                            tint = StitchPrimary
                        )
                    }
                    if (!isSelfSuperAdmin) {
                        IconButton(
                            onClick = onToggleStatus,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("toggle_status_${user.id}")
                        ) {
                            val active = user.resolvedStatus() == AccountStatus.ACTIVE
                            Icon(
                                imageVector = if (active) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                                contentDescription = if (active) "Deactivate ${user.displayName}" else "Activate ${user.displayName}",
                                tint = if (active) StatusErrorFg else StatusVerifiedFg
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateAccountDialog(
    roles: List<RoleDefinition>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        loginId: String,
        displayName: String,
        email: String,
        role: UserRole,
        status: AccountStatus,
        permissions: List<String>,
        department: String,
        phone: String,
        notes: String
    ) -> Unit
) {
    var loginId by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.FACULTY) }
    var selectedStatus by remember { mutableStateOf(AccountStatus.ACTIVE) }
    var roleMenuExpanded by remember { mutableStateOf(false) }

    val selectedPerms = remember {
        mutableStateListOf<String>().apply {
            addAll(resolveRoleDefaultPermissions(selectedRole, roles))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Institutional Account") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Only Super Admin can create accounts. Passwords are not stored in Firestore — sign-in is verified with Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = loginId,
                    onValueChange = { loginId = it },
                    label = { Text("Login ID (unique, e.g. staff code)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_login_id_input")
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_name_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Google Email Address") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_email_input")
                )

                ExposedDropdownMenuBox(
                    expanded = roleMenuExpanded,
                    onExpandedChange = { roleMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedRole.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Role Assignment") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = roleMenuExpanded,
                        onDismissRequest = { roleMenuExpanded = false }
                    ) {
                        UserRole.institutionalRoles.forEach { role ->
                            DropdownMenuItem(
                                text = { Text(role.displayName) },
                                onClick = {
                                    selectedRole = role
                                    selectedPerms.clear()
                                    selectedPerms.addAll(resolveRoleDefaultPermissions(role, roles))
                                    roleMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedStatus == AccountStatus.ACTIVE,
                        onClick = { selectedStatus = AccountStatus.ACTIVE },
                        label = { Text("Active") }
                    )
                    FilterChip(
                        selected = selectedStatus == AccountStatus.PENDING_APPROVAL,
                        onClick = { selectedStatus = AccountStatus.PENDING_APPROVAL },
                        label = { Text("Pending") }
                    )
                    FilterChip(
                        selected = selectedStatus == AccountStatus.DEACTIVATED,
                        onClick = { selectedStatus = AccountStatus.DEACTIVATED },
                        label = { Text("Disabled") }
                    )
                }

                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("Department (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Admin Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Module Permissions (${selectedPerms.size}/12)",
                    style = MaterialTheme.typography.titleSmall
                )
                ModulePermission.entries.forEach { perm ->
                    val checked = selectedPerms.contains(perm.name)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                if (isChecked) {
                                    if (!selectedPerms.contains(perm.name)) selectedPerms.add(perm.name)
                                } else {
                                    selectedPerms.remove(perm.name)
                                }
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(perm.displayName, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Phase ${perm.phaseNumber} · ${perm.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = "Create Account",
                loading = isBusy,
                enabled = loginId.trim().length >= 2 && fullName.trim().length >= 2 && email.contains("@"),
                onClick = {
                    onSave(
                        loginId, fullName, email, selectedRole, selectedStatus,
                        selectedPerms.toList(), department, phone, notes
                    )
                },
                modifier = Modifier.testTag("confirm_create_user_button")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(id = R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditUserRbacDialog(
    user: UserAccount,
    roles: List<RoleDefinition>,
    isSelfSuperAdmin: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        loginId: String,
        role: UserRole,
        status: AccountStatus,
        permissions: List<String>,
        department: String,
        phone: String,
        notes: String
    ) -> Unit
) {
    var loginId by remember(user.id) { mutableStateOf(user.loginId) }
    var department by remember(user.id) { mutableStateOf(user.department) }
    var phone by remember(user.id) { mutableStateOf(user.phone) }
    var notes by remember(user.id) { mutableStateOf(user.notes) }
    var selectedRole by remember(user.id) { mutableStateOf(user.resolvedRole()) }
    var selectedStatus by remember(user.id) { mutableStateOf(user.resolvedStatus()) }
    var roleMenuExpanded by remember { mutableStateOf(false) }

    val selectedPerms = remember(user.id) {
        mutableStateListOf<String>().apply { addAll(user.permissions) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Role & Permissions") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${user.displayName}\n${user.email}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = loginId,
                    onValueChange = { loginId = it },
                    label = { Text("Login ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = roleMenuExpanded && !isSelfSuperAdmin,
                    onExpandedChange = { if (!isSelfSuperAdmin) roleMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedRole.displayName,
                        onValueChange = {},
                        readOnly = true,
                        enabled = !isSelfSuperAdmin,
                        label = { Text("Assigned Role") },
                        trailingIcon = {
                            if (!isSelfSuperAdmin) {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleMenuExpanded)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = roleMenuExpanded,
                        onDismissRequest = { roleMenuExpanded = false }
                    ) {
                        UserRole.entries.forEach { role ->
                            DropdownMenuItem(
                                text = { Text(role.displayName) },
                                onClick = {
                                    selectedRole = role
                                    selectedPerms.clear()
                                    selectedPerms.addAll(resolveRoleDefaultPermissions(role, roles))
                                    roleMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                if (!isSelfSuperAdmin) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedStatus == AccountStatus.ACTIVE,
                            onClick = { selectedStatus = AccountStatus.ACTIVE },
                            label = { Text("Active") }
                        )
                        FilterChip(
                            selected = selectedStatus == AccountStatus.PENDING_APPROVAL,
                            onClick = { selectedStatus = AccountStatus.PENDING_APPROVAL },
                            label = { Text("Pending") }
                        )
                        FilterChip(
                            selected = selectedStatus == AccountStatus.DEACTIVATED,
                            onClick = { selectedStatus = AccountStatus.DEACTIVATED },
                            label = { Text("Disabled") }
                        )
                    }
                }

                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("Department") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Module Permissions (${selectedPerms.size}/12)",
                    style = MaterialTheme.typography.titleSmall
                )
                ModulePermission.entries.forEach { perm ->
                    val checked = selectedPerms.contains(perm.name)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                if (isChecked) {
                                    if (!selectedPerms.contains(perm.name)) selectedPerms.add(perm.name)
                                } else {
                                    selectedPerms.remove(perm.name)
                                }
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(perm.displayName, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Phase ${perm.phaseNumber} · ${perm.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            NexoraPrimaryButton(
                text = stringResource(id = R.string.action_save),
                loading = isBusy,
                onClick = {
                    onSave(
                        loginId,
                        selectedRole,
                        selectedStatus,
                        selectedPerms.toList(),
                        department,
                        phone,
                        notes
                    )
                },
                modifier = Modifier.testTag("confirm_edit_user_button")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(id = R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun UserHistoryDialog(
    user: UserAccount,
    logs: List<AuditLogEntry>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Activity: ${user.displayName}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (logs.isEmpty()) {
                    Text(
                        text = "No sign-in or administrative events recorded for this account yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    logs.take(15).forEach { entry ->
                        AuditLogCompactRow(entry = entry)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(id = R.string.action_close))
            }
        }
    )
}

private fun resolveRoleDefaultPermissions(
    role: UserRole,
    roles: List<RoleDefinition>
): List<String> {
    val dbRole = roles.firstOrNull { it.roleCode == role.name }
    return if (dbRole != null && dbRole.defaultPermissions.isNotEmpty()) {
        dbRole.defaultPermissions
    } else {
        ModulePermission.defaultForRole(role).map { it.name }
    }
}
