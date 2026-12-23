package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.ModulePermission
import com.example.core.model.PermissionDefinition
import com.example.core.model.RoleDefinition
import com.example.core.model.UiState
import com.example.core.model.UserAccount
import com.example.core.ui.components.NexoraEmptyState
import com.example.core.ui.components.NexoraErrorBanner
import com.example.core.ui.components.NexoraLoadingState
import com.example.core.ui.components.NexoraOutlinedButton
import com.example.core.ui.components.NexoraPrimaryButton
import com.example.core.ui.components.NexoraRoleBadge
import com.example.core.ui.components.NexoraSectionHeader
import com.example.core.ui.components.NexoraStatusBadge
import com.example.ui.theme.NexoraMonoBody
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoFg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedFg
import com.example.ui.theme.StitchOnSecondaryContainer
import com.example.ui.theme.StitchPrimary
import com.example.ui.theme.StitchSecondaryContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RolesMatrixTab(
    currentUser: UserAccount?,
    usersState: UiState<List<UserAccount>>,
    rolesState: UiState<List<RoleDefinition>>,
    permissionsState: UiState<List<PermissionDefinition>>,
    isBusy: Boolean,
    onSeedRbacDefaults: () -> Unit,
    onUpdateRoleDefaults: (
        roleDocId: String,
        displayName: String,
        description: String,
        defaultPermissions: List<String>,
        active: Boolean,
        onComplete: () -> Unit
    ) -> Unit
) {
    val isSuperAdmin = currentUser?.canManageInstitution() == true
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val permissions = (permissionsState as? UiState.Success)?.data.orEmpty()
    var editingRole by remember { mutableStateOf<RoleDefinition?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("roles_matrix_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NexoraSectionHeader(
                title = "8 Institutional Roles",
                subtitle = "Configurable default module permissions stored in Cloud Firestore"
            )
        }

        when (rolesState) {
            is UiState.Loading -> item { NexoraLoadingState(label = "Loading role definitions…") }
            is UiState.Error -> item { NexoraErrorBanner(message = rolesState.message) }
            is UiState.Success -> {
                if (rolesState.data.isEmpty()) {
                    item {
                        NexoraEmptyState(
                            title = "Role Definitions Not Yet Seeded",
                            description = if (isSuperAdmin) {
                                "Sync the 8 default nursing college roles and 12 module permissions into Firestore."
                            } else {
                                "Ask your Super Admin to initialize the institutional role matrix."
                            },
                            icon = Icons.Rounded.AdminPanelSettings,
                            action = if (isSuperAdmin) {
                                {
                                    NexoraPrimaryButton(
                                        text = stringResource(id = R.string.action_seed_rbac),
                                        onClick = onSeedRbacDefaults,
                                        loading = isBusy,
                                        leadingIcon = Icons.Rounded.Shield,
                                        modifier = Modifier.testTag("roles_seed_button")
                                    )
                                }
                            } else null
                        )
                    }
                } else {
                    items(rolesState.data, key = { it.id }) { roleDef ->
                        val count = users.count { it.role == roleDef.roleCode }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("role_card_${roleDef.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    NexoraRoleBadge(role = roleDef.resolvedRole())
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        NexoraStatusBadge(
                                            label = if (isSuperAdmin) "$count users" else "${roleDef.defaultPermissions.size} modules",
                                            backgroundColor = StatusInfoBg,
                                            contentColor = StatusInfoFg
                                        )
                                        NexoraStatusBadge(
                                            label = if (roleDef.active) "Active" else "Paused",
                                            backgroundColor = if (roleDef.active) StatusVerifiedBg else StatusPendingBg,
                                            contentColor = if (roleDef.active) StatusVerifiedFg else StatusPendingFg
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = roleDef.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = roleDef.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (roleDef.defaultPermissions.isEmpty()) {
                                        NexoraStatusBadge(
                                            label = "No default modules",
                                            backgroundColor = StatusPendingBg,
                                            contentColor = StatusPendingFg
                                        )
                                    } else {
                                        roleDef.defaultPermissions.forEach { code ->
                                            val label = ModulePermission.entries
                                                .firstOrNull { it.name == code }?.displayName ?: code
                                            NexoraStatusBadge(
                                                label = label,
                                                backgroundColor = StitchSecondaryContainer,
                                                contentColor = StitchOnSecondaryContainer
                                            )
                                        }
                                    }
                                }

                                if (isSuperAdmin) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    NexoraOutlinedButton(
                                        text = "Edit Default Permissions",
                                        onClick = { editingRole = roleDef },
                                        enabled = !isBusy,
                                        leadingIcon = Icons.Rounded.Edit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("edit_role_${roleDef.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            NexoraSectionHeader(
                title = "Module Permission Catalog",
                subtitle = "${permissions.size} permissions synced in Firestore"
            )
        }

        if (permissionsState is UiState.Success && permissions.isNotEmpty()) {
            items(permissions, key = { it.id }) { perm ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = perm.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = perm.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = perm.code,
                                style = NexoraMonoBody,
                                color = StitchPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        NexoraStatusBadge(
                            label = "Phase ${perm.phaseNumber}",
                            backgroundColor = StatusInfoBg,
                            contentColor = StatusInfoFg
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    editingRole?.let { target ->
        EditRolePermissionsDialog(
            role = target,
            isBusy = isBusy,
            onDismiss = { editingRole = null },
            onSave = { name, desc, perms, active ->
                onUpdateRoleDefaults(target.id, name, desc, perms, active) {
                    editingRole = null
                }
            }
        )
    }
}

@Composable
private fun EditRolePermissionsDialog(
    role: RoleDefinition,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        description: String,
        defaultPermissions: List<String>,
        active: Boolean
    ) -> Unit
) {
    var displayName by remember(role.id) { mutableStateOf(role.displayName) }
    var description by remember(role.id) { mutableStateOf(role.description) }
    var active by remember(role.id) { mutableStateOf(role.active) }
    val selectedPerms = remember(role.id) {
        mutableStateListOf<String>().apply { addAll(role.defaultPermissions) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure ${role.displayName}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Role Active", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Default Modules (${selectedPerms.size}/12)",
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
                enabled = displayName.trim().length >= 2,
                onClick = { onSave(displayName, description, selectedPerms.toList(), active) },
                modifier = Modifier.testTag("confirm_edit_role_button")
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
