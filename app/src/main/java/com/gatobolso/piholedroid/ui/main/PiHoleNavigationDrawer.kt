package com.gatobolso.piholedroid.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.ArrowCircleDown
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.ManageHistory
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gatobolso.piholedroid.R
import com.gatobolso.piholedroid.domain.model.BlockingStatus
import com.gatobolso.piholedroid.domain.model.LogSource
import com.gatobolso.piholedroid.domain.model.PiHoleVersionSummary
import com.gatobolso.piholedroid.ui.lists.ListsSubTab
import com.gatobolso.piholedroid.ui.queries.QueriesSubTab
import com.gatobolso.piholedroid.ui.system.SettingsSection
import com.gatobolso.piholedroid.ui.system.SystemSubTab
import com.gatobolso.piholedroid.ui.theme.PiHoleDroidTheme
import java.text.NumberFormat

private val SidebarBg = Color(0xFF222D32)
private val SidebarHeaderBg = Color(0xFF1A2226)
private val SidebarActiveBg = Color(0xFF1E282C)
private val SidebarSubmenuBg = Color(0xFF2C3B41)
private val SidebarNestedSubmenuBg = Color(0xFF263338)
private val SidebarAccentBlue = Color(0xFF3C8DBC)
private val SidebarSectionText = Color(0xFF7B8E97)
private val SidebarItemText = Color(0xFFB8C7CE)
private val SidebarDividerColor = Color(0xFF2F3E46)
private val BadgeBlue = Color(0xFF0073B7)
private val BadgeGreen = Color(0xFF00A65A)
private val BadgeRed = Color(0xFFDD4B39)
private val BadgeAmber = Color(0xFFF39C12)

data class SidebarDrawerCounts(
    val groupsCount: Int? = null,
    val clientsCount: Int? = null,
    val allowDomainsCount: Int? = null,
    val denyDomainsCount: Int? = null,
    val domainsOnLists: Long? = null,
    val listsCount: Int? = null,
    val diagnosisCount: Int = 0
)

data class SidebarStatusInfo(
    val blockingStatus: BlockingStatus,
    val countdownSeconds: Int?,
    val queryFrequencyPerSec: Double?,
    val loadAverages: List<Double>,
    val memoryUsedPercent: Double?,
    val version: PiHoleVersionSummary? = null
)

@Composable
fun PiHoleDrawerSheet(
    status: SidebarStatusInfo,
    counts: SidebarDrawerCounts,
    currentTab: MainTab,
    currentQueriesSubTab: QueriesSubTab,
    currentLogSource: LogSource,
    currentListsSubTab: ListsSubTab,
    currentSystemSubTab: SystemSubTab,
    currentSettingsSection: SettingsSection,
    onOpenDashboard: () -> Unit,
    onOpenQueryLog: () -> Unit,
    onOpenLiveLogSource: (LogSource) -> Unit,
    onOpenListsTab: (ListsSubTab) -> Unit,
    onOpenSystemTab: (SystemSubTab) -> Unit,
    onOpenSettingsSection: (SettingsSection) -> Unit,
    onPauseBlocking: (Int?) -> Unit,
    onOpenCustomPause: () -> Unit,
    onResumeBlocking: () -> Unit,
    initialDnsControlExpanded: Boolean = false,
    initialSettingsExpanded: Boolean = false,
    initialToolsExpanded: Boolean = false,
    initialTailLogsExpanded: Boolean = false
) {
    val locale = LocalLocale.current.platformLocale
    val nf = remember(locale) { NumberFormat.getIntegerInstance(locale) }

    var dnsControlExpanded by rememberSaveable { mutableStateOf(initialDnsControlExpanded) }
    var settingsExpanded by rememberSaveable { mutableStateOf(initialSettingsExpanded) }
    var toolsExpanded by rememberSaveable { mutableStateOf(initialToolsExpanded) }
    var tailLogsExpanded by rememberSaveable { mutableStateOf(initialTailLogsExpanded) }

    val inSettingsGroup = currentTab == MainTab.SYSTEM && (
        currentSystemSubTab == SystemSubTab.SETTINGS ||
            currentSystemSubTab == SystemSubTab.TELEPORTER ||
            currentSystemSubTab == SystemSubTab.LOCAL_DNS
        )

    val inToolsGroup = (
        currentTab == MainTab.SYSTEM && (
            currentSystemSubTab == SystemSubTab.TOOLS ||
                currentSystemSubTab == SystemSubTab.UPDATE_GRAVITY ||
                currentSystemSubTab == SystemSubTab.SEARCH_LISTS ||
                currentSystemSubTab == SystemSubTab.INTERFACES ||
                currentSystemSubTab == SystemSubTab.NETWORK_DHCP
            )
        ) || (currentTab == MainTab.QUERIES && currentQueriesSubTab == QueriesSubTab.LIVE_LOGS)

    ModalDrawerSheet(
        drawerContainerColor = SidebarBg,
        drawerContentColor = SidebarItemText,
        modifier = Modifier.width(304.dp)
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            // Status block with Pi-hole logo + live metrics
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_pihole_logo),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    val (statusDotColor, statusLabel) = when (status.blockingStatus) {
                        BlockingStatus.ENABLED -> BadgeGreen to "Active"
                        BlockingStatus.DISABLED -> {
                            val timer = status.countdownSeconds?.takeIf { it > 0 }?.let { sec ->
                                " (${formatSidebarTimer(sec)})"
                            }.orEmpty()
                            BadgeAmber to "Paused$timer"
                        }
                        BlockingStatus.UNKNOWN -> SidebarSectionText to "Offline"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    }

                    status.queryFrequencyPerSec?.let { qps ->
                        StatusMetricLine(
                            icon = Icons.Default.Speed,
                            tint = BadgeGreen,
                            text = "${String.format(locale, "%.1f", qps * 60.0)} q/min"
                        )
                    }

                    if (status.loadAverages.isNotEmpty()) {
                        val loadText = status.loadAverages.take(3).joinToString(" / ") {
                            String.format(locale, "%.2f", it)
                        }
                        StatusMetricLine(
                            icon = Icons.Default.Memory,
                            tint = BadgeGreen,
                            text = "Load: $loadText"
                        )
                    }

                    status.memoryUsedPercent?.let { mem ->
                        StatusMetricLine(
                            icon = Icons.Default.Storage,
                            tint = BadgeGreen,
                            text = "Memory usage: ${String.format(locale, "%.1f", mem)} %"
                        )
                    }
                }
            }

            // MAIN
            SidebarSectionHeader("MAIN")
            SidebarNavItem(
                icon = Icons.Default.Home,
                label = "Dashboard",
                selected = currentTab == MainTab.PANEL,
                onClick = onOpenDashboard
            )
            SidebarNavItem(
                icon = Icons.Default.Description,
                label = "Query Log",
                selected = currentTab == MainTab.QUERIES && currentQueriesSubTab == QueriesSubTab.QUERY_LOG,
                onClick = onOpenQueryLog
            )

            // GROUP MANAGEMENT
            SidebarSectionHeader("GROUP MANAGEMENT")
            SidebarNavItem(
                icon = Icons.Default.Group,
                label = "Groups",
                selected = currentTab == MainTab.LISTS && currentListsSubTab == ListsSubTab.GROUPS,
                badges = counts.groupsCount?.let { listOf(SidebarBadge(nf.format(it), BadgeBlue)) }.orEmpty(),
                onClick = { onOpenListsTab(ListsSubTab.GROUPS) }
            )
            SidebarNavItem(
                icon = Icons.Default.Computer,
                label = "Clients",
                selected = currentTab == MainTab.LISTS && currentListsSubTab == ListsSubTab.CLIENTS,
                badges = counts.clientsCount?.let { listOf(SidebarBadge(nf.format(it), BadgeBlue)) }.orEmpty(),
                onClick = { onOpenListsTab(ListsSubTab.CLIENTS) }
            )
            SidebarNavItem(
                icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                label = "Domains",
                selected = currentTab == MainTab.LISTS && currentListsSubTab == ListsSubTab.DOMAINS,
                badges = buildList {
                    counts.allowDomainsCount?.let { add(SidebarBadge(nf.format(it), BadgeGreen)) }
                    counts.denyDomainsCount?.let { add(SidebarBadge(nf.format(it), BadgeRed)) }
                },
                onClick = { onOpenListsTab(ListsSubTab.DOMAINS) }
            )
            SidebarNavItem(
                icon = Icons.Default.Security,
                label = "Lists",
                selected = currentTab == MainTab.LISTS && currentListsSubTab == ListsSubTab.ADLISTS,
                badges = buildList {
                    counts.domainsOnLists?.let { add(SidebarBadge(nf.format(it), BadgeAmber)) }
                    counts.listsCount?.let { add(SidebarBadge(nf.format(it), BadgeBlue)) }
                },
                onClick = { onOpenListsTab(ListsSubTab.ADLISTS) }
            )

            // DNS CONTROL
            SidebarSectionHeader("DNS CONTROL")
            if (status.blockingStatus == BlockingStatus.DISABLED) {
                SidebarNavItem(
                    icon = Icons.Default.PlayArrow,
                    label = "Enable Blocking",
                    selected = false,
                    iconTint = BadgeGreen,
                    onClick = onResumeBlocking
                )
            } else {
                SidebarExpandableItem(
                    icon = Icons.Default.Stop,
                    label = "Disable Blocking",
                    expanded = dnsControlExpanded,
                    onToggle = { dnsControlExpanded = !dnsControlExpanded }
                )
                AnimatedVisibility(visible = dnsControlExpanded) {
                    Column(modifier = Modifier.background(SidebarSubmenuBg)) {
                        SidebarSubItem(
                            icon = Icons.Default.AllInclusive,
                            label = "Indefinitely",
                            onClick = {
                                dnsControlExpanded = false
                                onPauseBlocking(null)
                            }
                        )
                        SidebarSubItem(
                            icon = Icons.Default.Schedule,
                            label = "For 10 seconds",
                            onClick = {
                                dnsControlExpanded = false
                                onPauseBlocking(10)
                            }
                        )
                        SidebarSubItem(
                            icon = Icons.Default.Schedule,
                            label = "For 30 seconds",
                            onClick = {
                                dnsControlExpanded = false
                                onPauseBlocking(30)
                            }
                        )
                        SidebarSubItem(
                            icon = Icons.Default.Schedule,
                            label = "For 5 minutes",
                            onClick = {
                                dnsControlExpanded = false
                                onPauseBlocking(300)
                            }
                        )
                        SidebarSubItem(
                            icon = Icons.Default.ManageHistory,
                            label = "Custom time",
                            onClick = {
                                dnsControlExpanded = false
                                onOpenCustomPause()
                            }
                        )
                    }
                }
            }

            // SYSTEM
            SidebarSectionHeader("SYSTEM")
            SidebarExpandableItem(
                icon = Icons.Default.Settings,
                label = "Settings",
                expanded = settingsExpanded,
                selected = inSettingsGroup,
                onToggle = { settingsExpanded = !settingsExpanded }
            )
            AnimatedVisibility(visible = settingsExpanded) {
                Column(modifier = Modifier.background(SidebarSubmenuBg)) {
                    SidebarSubItem(
                        icon = Icons.Default.Info,
                        label = "System",
                        selected = currentTab == MainTab.SYSTEM &&
                            currentSystemSubTab == SystemSubTab.SETTINGS &&
                            currentSettingsSection == SettingsSection.SYSTEM,
                        onClick = { onOpenSettingsSection(SettingsSection.SYSTEM) }
                    )
                    SidebarSubItem(
                        icon = Icons.Default.Dns,
                        label = "DNS",
                        selected = currentTab == MainTab.SYSTEM &&
                            currentSystemSubTab == SystemSubTab.SETTINGS &&
                            currentSettingsSection == SettingsSection.DNS,
                        onClick = { onOpenSettingsSection(SettingsSection.DNS) }
                    )
                    SidebarSubItem(
                        icon = Icons.Default.Lan,
                        label = "DHCP",
                        selected = currentTab == MainTab.SYSTEM &&
                            currentSystemSubTab == SystemSubTab.SETTINGS &&
                            currentSettingsSection == SettingsSection.DHCP,
                        onClick = { onOpenSettingsSection(SettingsSection.DHCP) }
                    )
                    SidebarSubItem(
                        icon = Icons.Default.FilterNone,
                        label = "Web interface / API",
                        selected = currentTab == MainTab.SYSTEM &&
                            currentSystemSubTab == SystemSubTab.SETTINGS &&
                            currentSettingsSection == SettingsSection.WEB_API,
                        onClick = { onOpenSettingsSection(SettingsSection.WEB_API) }
                    )
                    SidebarSubItem(
                        icon = Icons.Default.Visibility,
                        label = "Privacy",
                        selected = currentTab == MainTab.SYSTEM &&
                            currentSystemSubTab == SystemSubTab.SETTINGS &&
                            currentSettingsSection == SettingsSection.PRIVACY,
                        onClick = { onOpenSettingsSection(SettingsSection.PRIVACY) }
                    )
                    SidebarSubItem(
                        icon = Icons.Default.UploadFile,
                        label = "Teleporter",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.TELEPORTER,
                        onClick = { onOpenSystemTab(SystemSubTab.TELEPORTER) }
                    )
                    SidebarSubItem(
                        icon = Icons.Default.ContactPage,
                        label = "Local DNS Records",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.LOCAL_DNS,
                        onClick = { onOpenSystemTab(SystemSubTab.LOCAL_DNS) }
                    )
                }
            }

            SidebarExpandableItem(
                icon = Icons.Default.Build,
                label = "Tools",
                expanded = toolsExpanded,
                selected = inToolsGroup,
                badge = counts.diagnosisCount.takeIf { it > 0 }?.let { SidebarBadge(it.toString(), BadgeAmber, isCircle = true) },
                onToggle = { toolsExpanded = !toolsExpanded }
            )
            AnimatedVisibility(visible = toolsExpanded) {
                Column(modifier = Modifier.background(SidebarSubmenuBg)) {
                    SidebarSubItem(
                        icon = Icons.Default.MonitorHeart,
                        label = "Pi-hole diagnosis",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.TOOLS,
                        badge = counts.diagnosisCount.takeIf { it > 0 }?.let { SidebarBadge(it.toString(), BadgeAmber, isCircle = true) },
                        onClick = { onOpenSystemTab(SystemSubTab.TOOLS) }
                    )
                    SidebarSubItem(
                        icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                        label = "Tail log files",
                        selected = currentTab == MainTab.QUERIES && currentQueriesSubTab == QueriesSubTab.LIVE_LOGS,
                        expanded = tailLogsExpanded,
                        onClick = { tailLogsExpanded = !tailLogsExpanded }
                    )
                    AnimatedVisibility(visible = tailLogsExpanded) {
                        Column(modifier = Modifier.background(SidebarNestedSubmenuBg)) {
                            SidebarSubItem(
                                icon = Icons.Default.Description,
                                label = "pihole.log",
                                selected = currentTab == MainTab.QUERIES &&
                                    currentQueriesSubTab == QueriesSubTab.LIVE_LOGS &&
                                    currentLogSource == LogSource.DNSMASQ,
                                indentStart = 44.dp,
                                onClick = { onOpenLiveLogSource(LogSource.DNSMASQ) }
                            )
                            SidebarSubItem(
                                icon = Icons.Default.Terminal,
                                label = "FTL.log",
                                selected = currentTab == MainTab.QUERIES &&
                                    currentQueriesSubTab == QueriesSubTab.LIVE_LOGS &&
                                    currentLogSource == LogSource.FTL,
                                indentStart = 44.dp,
                                onClick = { onOpenLiveLogSource(LogSource.FTL) }
                            )
                            SidebarSubItem(
                                icon = Icons.AutoMirrored.Filled.Article,
                                label = "webserver.log",
                                selected = currentTab == MainTab.QUERIES &&
                                    currentQueriesSubTab == QueriesSubTab.LIVE_LOGS &&
                                    currentLogSource == LogSource.WEBSERVER,
                                indentStart = 44.dp,
                                onClick = { onOpenLiveLogSource(LogSource.WEBSERVER) }
                            )
                        }
                    }
                    SidebarSubItem(
                        icon = Icons.Default.ArrowCircleDown,
                        label = "Update Gravity",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.UPDATE_GRAVITY,
                        onClick = { onOpenSystemTab(SystemSubTab.UPDATE_GRAVITY) }
                    )
                    SidebarSubItem(
                        icon = Icons.Default.Search,
                        label = "Search Lists",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.SEARCH_LISTS,
                        onClick = { onOpenSystemTab(SystemSubTab.SEARCH_LISTS) }
                    )
                    SidebarSubItem(
                        icon = Icons.Default.Wifi,
                        label = "Interfaces",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.INTERFACES,
                        onClick = { onOpenSystemTab(SystemSubTab.INTERFACES) }
                    )
                    SidebarSubItem(
                        icon = Icons.Default.Lan,
                        label = "Network",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.NETWORK_DHCP,
                        onClick = { onOpenSystemTab(SystemSubTab.NETWORK_DHCP) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
        status.version?.let { version ->
            SidebarVersionFooter(version = version)
        }
        }
    }
}

@Composable
private fun SidebarVersionFooter(version: PiHoleVersionSummary) {
    val entries = listOfNotNull(
        version.coreLocal?.takeIf { it.isNotBlank() }?.let { Triple("Core", it, version.coreRemote) },
        version.ftlLocal?.takeIf { it.isNotBlank() }?.let { Triple("FTL", it, version.ftlRemote) },
        version.webLocal?.takeIf { it.isNotBlank() }?.let { Triple("Web", it, version.webRemote) }
    )
    if (entries.isEmpty()) return

    HorizontalDivider(color = SidebarDividerColor)
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(SidebarHeaderBg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        entries.forEach { (name, local, remote) ->
            val hasUpdate = !remote.isNullOrBlank() && remote != local
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = SidebarSectionText
                )
                Text(
                    text = if (hasUpdate) "$local→$remote" else local,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = if (hasUpdate) SidebarAccentBlue else SidebarItemText,
                    fontWeight = if (hasUpdate) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class SidebarBadge(
    val text: String,
    val color: Color,
    val isCircle: Boolean = false
)

@Composable
private fun StatusMetricLine(
    icon: ImageVector,
    tint: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = SidebarItemText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SidebarSectionHeader(title: String) {
    HorizontalDivider(color = SidebarDividerColor)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(SidebarHeaderBg)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = SidebarSectionText,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
private fun SidebarNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badges: List<SidebarBadge> = emptyList(),
    iconTint: Color? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) SidebarActiveBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(end = 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(22.dp)
                .background(if (selected) SidebarAccentBlue else Color.Transparent)
        )
        Spacer(modifier = Modifier.width(13.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint ?: if (selected) Color.White else SidebarItemText,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else SidebarItemText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (badges.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                badges.forEach { badge ->
                    SidebarBadgeChip(badge)
                }
            }
        }
    }
}

@Composable
private fun SidebarExpandableItem(
    icon: ImageVector,
    label: String,
    expanded: Boolean,
    selected: Boolean = false,
    badge: SidebarBadge? = null,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) SidebarActiveBg else Color.Transparent)
            .clickable(onClick = onToggle)
            .padding(end = 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(22.dp)
                .background(if (selected) SidebarAccentBlue else Color.Transparent)
        )
        Spacer(modifier = Modifier.width(13.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else SidebarItemText,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else SidebarItemText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (badge != null) {
            SidebarBadgeChip(badge)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = if (expanded) {
                Icons.Default.KeyboardArrowDown
            } else {
                Icons.AutoMirrored.Filled.KeyboardArrowLeft
            },
            contentDescription = null,
            tint = SidebarItemText,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SidebarSubItem(
    icon: ImageVector,
    label: String,
    selected: Boolean = false,
    badge: SidebarBadge? = null,
    expanded: Boolean? = null,
    indentStart: Dp = 28.dp,
    onClick: () -> Unit
) {
    val contentTint = if (selected) Color.White else SidebarItemText
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = indentStart, end = 14.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentTint,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        badge?.let {
            SidebarBadgeChip(it)
            if (expanded != null) Spacer(modifier = Modifier.width(8.dp))
        }
        if (expanded != null) {
            Icon(
                imageVector = if (expanded) {
                    Icons.Default.KeyboardArrowDown
                } else {
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft
                },
                contentDescription = null,
                tint = SidebarItemText,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SidebarBadgeChip(badge: SidebarBadge) {
    Surface(
        color = badge.color,
        shape = if (badge.isCircle) CircleShape else RoundedCornerShape(4.dp)
    ) {
        Text(
            text = badge.text,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
        )
    }
}

private fun formatSidebarTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}

@Preview(showBackground = true)
@Composable
private fun PiHoleDrawerPreview() {
    PiHoleDroidTheme {
        PiHoleDrawerSheet(
            status = SidebarStatusInfo(
                blockingStatus = BlockingStatus.ENABLED,
                countdownSeconds = null,
                queryFrequencyPerSec = 8.0 / 60.0,
                loadAverages = listOf(0.0, 0.0, 0.0),
                memoryUsedPercent = 12.9,
                version = PiHoleVersionSummary(
                    coreLocal = "v6.4.3",
                    coreRemote = "v6.4.3",
                    webLocal = "v6.6",
                    webRemote = "v6.6",
                    ftlLocal = "v6.7",
                    ftlRemote = "v6.7.1"
                )
            ),
            counts = SidebarDrawerCounts(
                groupsCount = 2,
                clientsCount = 0,
                allowDomainsCount = 2,
                denyDomainsCount = 2,
                domainsOnLists = 2036348L,
                listsCount = 35,
                diagnosisCount = 5
            ),
            currentTab = MainTab.PANEL,
            currentQueriesSubTab = QueriesSubTab.QUERY_LOG,
            currentLogSource = LogSource.DNSMASQ,
            currentListsSubTab = ListsSubTab.GROUPS,
            currentSystemSubTab = SystemSubTab.SETTINGS,
            currentSettingsSection = SettingsSection.DNS,
            onOpenDashboard = {},
            onOpenQueryLog = {},
            onOpenLiveLogSource = {},
            onOpenListsTab = {},
            onOpenSystemTab = {},
            onOpenSettingsSection = {},
            onPauseBlocking = {},
            onOpenCustomPause = {},
            onResumeBlocking = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PiHoleDrawerExpandedPreview() {
    PiHoleDroidTheme {
        PiHoleDrawerSheet(
            status = SidebarStatusInfo(
                blockingStatus = BlockingStatus.ENABLED,
                countdownSeconds = null,
                queryFrequencyPerSec = 8.0 / 60.0,
                loadAverages = listOf(0.0, 0.0, 0.0),
                memoryUsedPercent = 12.9,
                version = PiHoleVersionSummary(
                    coreLocal = "v6.4.3",
                    coreRemote = "v6.4.3",
                    webLocal = "v6.6",
                    webRemote = "v6.6",
                    ftlLocal = "v6.7",
                    ftlRemote = "v6.7.1"
                )
            ),
            counts = SidebarDrawerCounts(
                groupsCount = 2,
                clientsCount = 0,
                allowDomainsCount = 2,
                denyDomainsCount = 2,
                domainsOnLists = 2036348L,
                listsCount = 35,
                diagnosisCount = 5
            ),
            currentTab = MainTab.SYSTEM,
            currentQueriesSubTab = QueriesSubTab.QUERY_LOG,
            currentLogSource = LogSource.DNSMASQ,
            currentListsSubTab = ListsSubTab.GROUPS,
            currentSystemSubTab = SystemSubTab.SETTINGS,
            currentSettingsSection = SettingsSection.DNS,
            onOpenDashboard = {},
            onOpenQueryLog = {},
            onOpenLiveLogSource = {},
            onOpenListsTab = {},
            onOpenSystemTab = {},
            onOpenSettingsSection = {},
            onPauseBlocking = {},
            onOpenCustomPause = {},
            onResumeBlocking = {},
            initialDnsControlExpanded = true,
            initialSettingsExpanded = true,
            initialToolsExpanded = true,
            initialTailLogsExpanded = true
        )
    }
}
