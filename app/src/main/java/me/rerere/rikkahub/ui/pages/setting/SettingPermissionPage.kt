package me.rerere.rikkahub.ui.pages.setting

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Environment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Accessibility
import me.rerere.hugeicons.stroke.Bolt
import me.rerere.hugeicons.stroke.Calendar01
import me.rerere.hugeicons.stroke.Camera01
import me.rerere.hugeicons.stroke.Global
import me.rerere.hugeicons.stroke.Key01
import me.rerere.hugeicons.stroke.McpServer
import me.rerere.hugeicons.stroke.Mic01
import me.rerere.hugeicons.stroke.Notification01
import me.rerere.hugeicons.stroke.ScanImage
import me.rerere.hugeicons.stroke.Terminal
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.ai.tools.resolveWorkspaceToolApproval
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.db.entity.WorkspaceEntity
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.rikkahub.phoneuse.PhoneUseManager
import me.rerere.rikkahub.phoneuse.isPhoneUseCheckedInSystem
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.components.ui.CardGroupIcon
import me.rerere.rikkahub.ui.components.ui.permission.PermissionCamera
import me.rerere.rikkahub.ui.components.ui.permission.PermissionInfo
import me.rerere.rikkahub.ui.components.ui.permission.PermissionLocalNetwork
import me.rerere.rikkahub.ui.components.ui.permission.PermissionManager
import me.rerere.rikkahub.ui.components.ui.permission.PermissionNotification
import me.rerere.rikkahub.ui.components.ui.permission.PermissionRecordAudio
import me.rerere.rikkahub.ui.components.ui.permission.PermissionStatus
import me.rerere.rikkahub.ui.components.ui.permission.rememberPermissionState
import me.rerere.rikkahub.ui.components.ui.switchItem
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.rikkahub.utils.hasUsageStatsPermission
import me.rerere.rikkahub.utils.openAccessibilitySettings
import me.rerere.rikkahub.utils.openUsageAccessSettings
import me.rerere.rikkahub.utils.plus
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * 권한 페이지: 시스템 권한(런타임 + 특수)과 도구 승인을 한 화면에서 보고,
 * 맨 아래 GODMODE 토글로 승인 요청이 필요한 도구 호출을 자동 승인한다.
 */
@Composable
fun SettingPermissionPage(vm: SettingVM = koinViewModel()) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    // ---- 런타임 권한 ----
    val runtimePermissions = buildList {
        add(PermissionCamera)
        add(PermissionRecordAudio)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(PermissionNotification)
        if (Build.VERSION.SDK_INT >= 37) add(PermissionLocalNetwork)
    }
    val runtimePermissionState = rememberPermissionState(runtimePermissions.toSet())
    PermissionManager(permissionState = runtimePermissionState)

    // ---- 캘린더 권한 ----
    val calendarPermissionState = rememberPermissionState(
        setOf(
            PermissionInfo(
                permission = Manifest.permission.READ_CALENDAR,
                displayName = { Text(stringResource(R.string.permission_calendar_read)) },
                usage = { Text(stringResource(R.string.permission_calendar_read_desc)) },
                required = true,
            ),
            PermissionInfo(
                permission = Manifest.permission.WRITE_CALENDAR,
                displayName = { Text(stringResource(R.string.permission_calendar_write)) },
                usage = { Text(stringResource(R.string.permission_calendar_write_desc)) },
                required = true,
            ),
        )
    )
    PermissionManager(permissionState = calendarPermissionState)

    // ---- 특수 권한: 시스템 설정에서 바꿀 수 있어 다시 들어올 때마다 새로 읽는다 ----
    var hasUsageAccess by remember { mutableStateOf(context.hasUsageStatsPermission()) }
    var canDrawOverlays by remember { mutableStateOf(android.provider.Settings.canDrawOverlays(context)) }
    var phoneUseChecked by remember { mutableStateOf(isPhoneUseCheckedInSystem(context)) }
    var hasAllFilesAccess by remember { mutableStateOf(isAllFilesAccessGranted()) }
    LifecycleResumeEffect(Unit) {
        hasUsageAccess = context.hasUsageStatsPermission()
        canDrawOverlays = android.provider.Settings.canDrawOverlays(context)
        phoneUseChecked = isPhoneUseCheckedInSystem(context)
        hasAllFilesAccess = isAllFilesAccessGranted()
        onPauseOrDispose {}
    }

    // ---- 워크스페이스: 도구 승인 항목에 이름과 오버라이드를 쓰기 위해 ----
    val workspaceRepository: WorkspaceRepository = koinInject()
    val workspaces by workspaceRepository.listFlow().collectAsStateWithLifecycle(initialValue = emptyList())

    Scaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.setting_page_permissions)) },
                navigationIcon = { BackButton() },
                scrollBehavior = scrollBehavior,
                colors = CustomColors.topBarColors,
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = CustomColors.topBarColors.containerColor,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding + PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. 시스템 권한: 허용된 것과 거부된 것을 모두 보여준다
            item {
                CardGroup(title = { Text(stringResource(R.string.setting_permission_page_system_permissions)) }) {
                    runtimePermissions.forEach { info ->
                        val status = runtimePermissionState.permissionStates[info.permission]
                        item(
                            onClick = { runtimePermissionState.requestPermission(info.permission) },
                            leadingContent = { CardGroupIcon(info.icon(), containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) },
                            headlineContent = { info.displayName() },
                            supportingContent = { info.usage() },
                            trailingContent = { RuntimeStatusBadge(status) },
                        )
                    }
                }
            }

            // 2. 특수 권한: 런타임 요청이 아니라 시스템 설정 페이지로 보내야 한다
            item {
                CardGroup(title = { Text(stringResource(R.string.setting_permission_page_special_permissions)) }) {
                    item(
                        onClick = { context.openUsageAccessSettings() },
                        leadingContent = { CardGroupIcon(HugeIcons.Key01, containerColor = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer) },
                        headlineContent = { Text(stringResource(R.string.setting_permission_page_usage_access)) },
                        supportingContent = { Text(stringResource(R.string.setting_permission_page_usage_access_desc)) },
                        trailingContent = { BoolStatusBadge(hasUsageAccess) },
                    )
                    item(
                        onClick = {
                            context.startActivity(
                                Intent(
                                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    "package:${context.packageName}".toUri(),
                                )
                            )
                        },
                        leadingContent = { CardGroupIcon(HugeIcons.ScanImage, containerColor = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer) },
                        headlineContent = { Text(stringResource(R.string.setting_permission_page_overlay)) },
                        supportingContent = { Text(stringResource(R.string.setting_permission_page_overlay_desc)) },
                        trailingContent = { BoolStatusBadge(canDrawOverlays) },
                    )
                    if (PhoneUseManager.isSupported) {
                        item(
                            onClick = { context.openAccessibilitySettings() },
                            leadingContent = { CardGroupIcon(HugeIcons.Accessibility, containerColor = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer) },
                            headlineContent = { Text(stringResource(R.string.setting_permission_page_accessibility)) },
                            supportingContent = { Text(stringResource(R.string.setting_permission_page_accessibility_desc)) },
                            trailingContent = { BoolStatusBadge(phoneUseChecked) },
                        )
                    }
                    item(
                        onClick = { calendarPermissionState.requestPermissions() },
                        leadingContent = { CardGroupIcon(HugeIcons.Calendar01, containerColor = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer) },
                        headlineContent = { Text(stringResource(R.string.setting_permission_page_calendar)) },
                        supportingContent = { Text(stringResource(R.string.setting_permission_page_calendar_desc)) },
                        trailingContent = { BoolStatusBadge(calendarPermissionState.allPermissionsGranted) },
                    )
                    if (workspaces.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        item(
                            onClick = { context.openAllFilesAccessSettings() },
                            leadingContent = { CardGroupIcon(HugeIcons.ScanImage, containerColor = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer) },
                            headlineContent = { Text(stringResource(R.string.setting_permission_page_all_files_access)) },
                            supportingContent = { Text(stringResource(R.string.setting_permission_page_all_files_access_desc)) },
                            trailingContent = { BoolStatusBadge(hasAllFilesAccess) },
                        )
                    }
                }
            }

            // 3. 도구 승인: 지금 사용자 승인이 필요한 항목들 (GODMODE가 자동 승인할 대상)
            val toolItems = buildToolApprovalItems(settings, workspaces, settings.godMode)
            item {
                CardGroup(title = { Text(stringResource(R.string.setting_permission_page_tool_approvals)) }) {
                    if (toolItems.isEmpty()) {
                        item(
                            headlineContent = { Text(stringResource(R.string.setting_permission_page_no_tool_approvals)) },
                        )
                    } else {
                        toolItems.forEach { tool ->
                            item(
                                leadingContent = { CardGroupIcon(tool.icon, containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) },
                                headlineContent = { Text(stringResource(tool.titleRes)) },
                                supportingContent = { if (tool.subtitle.isNotBlank()) Text(tool.subtitle) },
                                trailingContent = { ApprovalStatusBadge(tool.effectiveNeedsApproval) },
                            )
                        }
                    }
                }
            }

            // 4. GODMODE: 페이지 맨 아래
            item {
                CardGroup {
                    switchItem(
                        checked = settings.godMode,
                        onCheckedChange = { checked -> vm.updateSettings { it.copy(godMode = checked) } },
                        leadingContent = { CardGroupIcon(HugeIcons.Bolt, containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) },
                        headlineContent = { Text(stringResource(R.string.setting_permission_page_godmode)) },
                        supportingContent = { Text(stringResource(R.string.setting_permission_page_godmode_desc)) },
                    )
                }
            }
        }
    }
}

// ---- 런타임 권한 아이콘 매핑 ----

private fun PermissionInfo.icon(): ImageVector = when (permission) {
    Manifest.permission.CAMERA -> HugeIcons.Camera01
    Manifest.permission.RECORD_AUDIO -> HugeIcons.Mic01
    Manifest.permission.POST_NOTIFICATIONS -> HugeIcons.Notification01
    Manifest.permission.ACCESS_LOCAL_NETWORK -> HugeIcons.Global
    else -> HugeIcons.Key01
}

// ---- 도구 승인 항목 ----

private data class ToolApprovalItem(
    val titleRes: Int,
    val subtitle: String,
    // GODMODE 적용 후의 실제 승인 여부: 켜져 있으면 ask_user를 제외한 도구는 자동 승인된다
    val effectiveNeedsApproval: Boolean,
    val icon: ImageVector,
)

private val WORKSPACE_TOOL_TITLES = listOf(
    "workspace_shell" to R.string.setting_permission_page_workspace_shell,
    "workspace_read_file" to R.string.setting_permission_page_workspace_read_file,
    "workspace_write_file" to R.string.setting_permission_page_workspace_write_file,
    "workspace_edit_file" to R.string.setting_permission_page_workspace_edit_file,
)

private fun workspaceToolIcon(name: String): ImageVector = when (name) {
    "workspace_shell" -> HugeIcons.Terminal
    else -> HugeIcons.ScanImage
}

private fun buildToolApprovalItems(
    settings: Settings,
    workspaces: List<WorkspaceEntity>,
    godMode: Boolean,
): List<ToolApprovalItem> {
    // GODMODE가 켜져 있으면 모든 도구 호출이 자동 승인된다
    val effective = !godMode
    return buildList {
        // 워크스페이스 도구: 오버라이드를 반영한 실제 승인 여부로 필터링
        workspaces.forEach { workspace ->
            val overrides = workspace.toolApprovalOverrides()
            WORKSPACE_TOOL_TITLES.forEach { (name, titleRes) ->
                if (resolveWorkspaceToolApproval(name, overrides)) {
                    add(
                        ToolApprovalItem(
                            titleRes = titleRes,
                            subtitle = "",
                            effectiveNeedsApproval = effective,
                            icon = workspaceToolIcon(name),
                        )
                    )
                }
            }
        }
        // MCP 도구: 승인 필요로 설정된 것만
        settings.mcpServers.forEach { server ->
            val serverName = server.commonOptions.name.ifBlank { server.id.toString() }
            server.commonOptions.tools
                .filter { it.enable && it.needsApproval }
                .forEach { tool ->
                    add(
                        ToolApprovalItem(
                            titleRes = R.string.setting_permission_page_mcp_tool,
                            subtitle = "$serverName · ${tool.name}",
                            effectiveNeedsApproval = effective,
                            icon = HugeIcons.McpServer,
                        )
                    )
                }
        }
        // 내장 도구: 캘린더 생성은 항상 승인을 요구한다
        add(
            ToolApprovalItem(
                titleRes = R.string.setting_permission_page_calendar_create,
                subtitle = "",
                effectiveNeedsApproval = effective,
                icon = HugeIcons.Calendar01,
            )
        )
    }
}

// ---- 상태 배지 ----

@Composable
private fun RuntimeStatusBadge(status: PermissionStatus?) {
    val (text, container, content) = when (status) {
        PermissionStatus.Granted -> Triple(
            stringResource(R.string.setting_permission_page_status_granted),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )

        PermissionStatus.Denied, PermissionStatus.DeniedPermanently -> Triple(
            stringResource(R.string.setting_permission_page_status_denied),
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )

        else -> Triple(
            stringResource(R.string.setting_permission_page_status_not_requested),
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    StatusPill(text, container, content)
}

@Composable
private fun BoolStatusBadge(granted: Boolean) {
    if (granted) {
        StatusPill(
            stringResource(R.string.setting_permission_page_status_granted),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
    } else {
        StatusPill(
            stringResource(R.string.setting_permission_page_status_denied),
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
private fun ApprovalStatusBadge(needsApproval: Boolean) {
    if (needsApproval) {
        StatusPill(
            stringResource(R.string.setting_permission_page_status_needs_approval),
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
    } else {
        StatusPill(
            stringResource(R.string.setting_permission_page_status_auto_approved),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun StatusPill(text: String, containerColor: Color, contentColor: Color) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}

private fun isAllFilesAccessGranted(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()

private fun android.content.Context.openAllFilesAccessSettings() {
    val appIntent = Intent(
        android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        android.net.Uri.fromParts("package", packageName, null),
    )
    try {
        startActivity(appIntent)
    } catch (_: android.content.ActivityNotFoundException) {
        runCatching {
            startActivity(Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }.onFailure { }
    }
}