package com.gatobolso.piholedroid.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gatobolso.piholedroid.R
import com.gatobolso.piholedroid.domain.model.BlockingStatus
import com.gatobolso.piholedroid.ui.lists.ListsSubTab
import com.gatobolso.piholedroid.ui.queries.QueriesSubTab
import com.gatobolso.piholedroid.ui.system.SystemSubTab
import com.gatobolso.piholedroid.ui.theme.PiHoleDroidTheme
import java.text.NumberFormat

private val SidebarBg = Color(0xFF222D32)
private val SidebarHeaderBg = Color(0xFF1A2226)
private val SidebarActiveBg = Color(0xFF1E282C)
private val SidebarSubmenuBg = Color(0xFF2C3B41)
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
    val instanceName: String,
    val blockingStatus: BlockingStatus,
    val countdownSeconds: Int?,
    val queryFrequencyPerSec: Double?,
    val loadAverages: List<Double>,
    val memoryUsedPercent: Double?
)

@Composable
fun PiHoleDrawerSheet(
    status: SidebarStatusInfo,
    counts: SidebarDrawerCounts,
    currentTab: MainTab,
    currentQueriesSubTab: QueriesSubTab,
    currentListsSubTab: ListsSubTab,
    currentSystemSubTab: SystemSubTab,
    onOpenDashboard: () -> Unit,
    onOpenQueryLog: () -> Unit,
    onOpenLiveLogs: () -> Unit,
    onOpenListsTab: (ListsSubTab) -> Unit,
    onOpenSystemTab: (SystemSubTab) -> Unit,
    onRunGravity: () -> Unit,
    onPauseBlocking: (Int?) -> Unit,
    onOpenCustomPause: () -> Unit,
    onResumeBlocking: () -> Unit,
    onManageInstances: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val nf = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val uriHandler = LocalUriHandler.current

    var dnsControlExpanded by rememberSaveable { mutableStateOf(false) }
    var settingsExpanded by rememberSaveable { mutableStateOf(false) }
    var toolsExpanded by rememberSaveable { mutableStateOf(false) }

    ModalDrawerSheet(
        drawerContainerColor = SidebarBg,
        drawerContentColor = SidebarItemText,
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
        ) {
            // Top Pi-hole brand bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SidebarHeaderBg)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color(0xFF7EC8E3), fontWeight = FontWeight.Normal)) {
                                append("Pi-")
                            }
                            withStyle(SpanStyle(color = Color(0xFF3C8DBC), fontWeight = FontWeight.Bold)) {
                                append("hole")
                            }
                        },
                        fontSize = 22.sp
                    )
                    Text(
                        text = status.instanceName,
                        style = MaterialTheme.typography.labelSmall,
                        color = SidebarSectionText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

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
                        text = "Estado",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    val (statusDotColor, statusLabel) = when (status.blockingStatus) {
                        BlockingStatus.ENABLED -> BadgeGreen to "Activo"
                        BlockingStatus.DISABLED -> {
                            val timer = status.countdownSeconds?.takeIf { it > 0 }?.let { sec ->
                                " (${formatSidebarTimer(sec)})"
                            }.orEmpty()
                            BadgeAmber to "Pausado$timer"
                        }
                        BlockingStatus.UNKNOWN -> SidebarSectionText to "Desconectado"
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
                            text = "Memoria: ${String.format(locale, "%.1f", mem)} %"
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
                        SidebarSubItem("Indefinidamente") {
                            dnsControlExpanded = false
                            onPauseBlocking(null)
                        }
                        SidebarSubItem("10 segundos") {
                            dnsControlExpanded = false
                            onPauseBlocking(10)
                        }
                        SidebarSubItem("30 segundos") {
                            dnsControlExpanded = false
                            onPauseBlocking(30)
                        }
                        SidebarSubItem("5 minutos") {
                            dnsControlExpanded = false
                            onPauseBlocking(300)
                        }
                        SidebarSubItem("Personalizado...") {
                            dnsControlExpanded = false
                            onOpenCustomPause()
                        }
                    }
                }
            }

            // SYSTEM
            SidebarSectionHeader("SYSTEM")
            SidebarExpandableItem(
                icon = Icons.Default.Settings,
                label = "Settings",
                expanded = settingsExpanded,
                selected = currentTab == MainTab.SYSTEM &&
                    (currentSystemSubTab == SystemSubTab.LOCAL_DNS || currentSystemSubTab == SystemSubTab.SETTINGS),
                onToggle = { settingsExpanded = !settingsExpanded }
            )
            AnimatedVisibility(visible = settingsExpanded) {
                Column(modifier = Modifier.background(SidebarSubmenuBg)) {
                    SidebarSubItem(
                        label = "Local DNS Records",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.LOCAL_DNS,
                        onClick = { onOpenSystemTab(SystemSubTab.LOCAL_DNS) }
                    )
                    SidebarSubItem(
                        label = "DHCP & Network",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.NETWORK_DHCP,
                        onClick = { onOpenSystemTab(SystemSubTab.NETWORK_DHCP) }
                    )
                    SidebarSubItem(
                        label = "All Settings",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.SETTINGS,
                        onClick = { onOpenSystemTab(SystemSubTab.SETTINGS) }
                    )
                    SidebarSubItem(
                        label = "Pi-hole Instances",
                        selected = false,
                        onClick = onManageInstances
                    )
                }
            }

            SidebarExpandableItem(
                icon = Icons.Default.Build,
                label = "Tools",
                expanded = toolsExpanded,
                selected = (currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.TOOLS) ||
                    (currentTab == MainTab.QUERIES && currentQueriesSubTab == QueriesSubTab.LIVE_LOGS),
                badge = counts.diagnosisCount.takeIf { it > 0 }?.let { SidebarBadge(it.toString(), BadgeAmber, isCircle = true) },
                onToggle = { toolsExpanded = !toolsExpanded }
            )
            AnimatedVisibility(visible = toolsExpanded) {
                Column(modifier = Modifier.background(SidebarSubmenuBg)) {
                    SidebarSubItem(
                        label = "Pi-hole diagnosis",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.TOOLS,
                        badge = counts.diagnosisCount.takeIf { it > 0 }?.let { SidebarBadge(it.toString(), BadgeAmber, isCircle = true) },
                        onClick = { onOpenSystemTab(SystemSubTab.TOOLS) }
                    )
                    SidebarSubItem(
                        label = "Update Gravity",
                        onClick = onRunGravity
                    )
                    SidebarSubItem(
                        label = "Network",
                        selected = currentTab == MainTab.SYSTEM && currentSystemSubTab == SystemSubTab.NETWORK_DHCP,
                        onClick = { onOpenSystemTab(SystemSubTab.NETWORK_DHCP) }
                    )
                    SidebarSubItem(
                        label = "Tail pihole.log / FTL",
                        selected = currentTab == MainTab.QUERIES && currentQueriesSubTab == QueriesSubTab.LIVE_LOGS,
                        onClick = onOpenLiveLogs
                    )
                    SidebarSubItem(
                        label = "Teleporter",
                        onClick = { onOpenSystemTab(SystemSubTab.TOOLS) }
                    )
                }
            }

            // DONATE
            SidebarSectionHeader("DONATE")
            SidebarNavItem(
                icon = Icons.Default.Paid,
                label = "Donate",
                selected = false,
                onClick = { uriHandler.openUri("https://pi-hole.net/donate/") }
            )

            Spacer(modifier = Modifier.height(20.dp))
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
    label: String,
    selected: Boolean = false,
    badge: SidebarBadge? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 46.dp, end = 14.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "•  $label",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else SidebarItemText,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        badge?.let { SidebarBadgeChip(it) }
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
                instanceName = "Casa · Raspberry Pi 5",
                blockingStatus = BlockingStatus.ENABLED,
                countdownSeconds = null,
                queryFrequencyPerSec = 8.0 / 60.0,
                loadAverages = listOf(0.0, 0.0, 0.0),
                memoryUsedPercent = 12.9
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
            currentListsSubTab = ListsSubTab.GROUPS,
            currentSystemSubTab = SystemSubTab.TOOLS,
            onOpenDashboard = {},
            onOpenQueryLog = {},
            onOpenLiveLogs = {},
            onOpenListsTab = {},
            onOpenSystemTab = {},
            onRunGravity = {},
            onPauseBlocking = {},
            onOpenCustomPause = {},
            onResumeBlocking = {},
            onManageInstances = {}
        )
    }
}
