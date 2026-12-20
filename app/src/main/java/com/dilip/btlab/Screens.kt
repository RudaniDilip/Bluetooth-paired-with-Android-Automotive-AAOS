package com.dilip.btlab

import android.bluetooth.BluetoothGattCharacteristic
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private data class NavItem(val title: String, val iconRes: Int)

private val navItems = listOf(
    NavItem("BLE", R.drawable.ic_nav_ble),
    NavItem("Classic", R.drawable.ic_nav_classic),
    NavItem("Server", R.drawable.ic_nav_server),
    NavItem("Log", R.drawable.ic_nav_log),
)

@Composable
fun BtLabApp(vm: BtViewModel, hasPermissions: Boolean, requestPermissions: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val logLines by EventLog.lines.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
            ) {
                navItems.forEachIndexed { index, item ->
                    val selected = tab == index
                    NavigationBarItem(
                        selected = selected,
                        onClick = { tab = index },
                        icon = {
                            if (index == 3 && logLines.isNotEmpty() && !selected) {
                                BadgedBox(
                                    badge = {
                                        Badge(
                                            containerColor = BtColors.Cobalt,
                                            contentColor = Color.White,
                                        ) {
                                            Text(
                                                if (logLines.size > 99) "99+" else "${logLines.size}",
                                                fontSize = 9.sp,
                                            )
                                        }
                                    },
                                ) {
                                    Icon(
                                        painter = painterResource(item.iconRes),
                                        contentDescription = item.title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    painter = painterResource(item.iconRes),
                                    contentDescription = item.title,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        },
                        label = {
                            Text(
                                item.title,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 12.sp,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
        ) {
            AppHeader(
                subtitle = when (tab) {
                    0 -> "BLE Scanner & GATT Client"
                    1 -> "Classic Discovery, A2DP & HFP"
                    2 -> "Peripheral & Echo GATT Server"
                    else -> "Live Bluetooth Event Timeline"
                },
                hasPermissions = hasPermissions,
            )

            if (!hasPermissions) {
                PermissionBanner(onRequest = requestPermissions)
            }

            when (tab) {
                0 -> BleTab(vm)
                1 -> ClassicTab(vm)
                2 -> ServerTab(vm)
                else -> LogTab(logLines)
            }
        }
    }
}

@Composable
private fun AppHeader(subtitle: String, hasPermissions: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(BtColors.NavyDeep, BtColors.NavyMid, BtColors.Cobalt),
                ),
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, BtColors.Cyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_btlab_mark),
                        contentDescription = "BtLab logo",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "BtLab",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp,
                    )
                    Text(
                        text = subtitle,
                        color = Color(0xFFBFDBFE),
                        fontSize = 12.sp,
                    )
                }
            }
            StatusPill(
                label = if (hasPermissions) "READY" else "NO PERM",
                dotColor = if (hasPermissions) BtColors.Emerald else BtColors.Amber,
                backgroundColor = Color.White.copy(alpha = 0.12f),
                textColor = Color.White,
            )
        }
    }
}

@Composable
private fun PermissionBanner(onRequest: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        shape = RoundedCornerShape(14.dp),
        color = BtColors.Amber.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(1.dp, BtColors.Amber.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Permissions required",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "Allow Bluetooth scan, connect & advertise.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onRequest,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BtColors.Amber, contentColor = Color(0xFF1F1600)),
            ) {
                Text("Grant", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun BleTab(vm: BtViewModel) {
    val found by vm.found.collectAsStateWithLifecycle()
    val gattState by vm.gattState.collectAsStateWithLifecycle()
    val chars by vm.chars.collectAsStateWithLifecycle()
    val last by vm.lastValue.collectAsStateWithLifecycle()
    var writePayload by rememberSaveable { mutableStateOf("hi") }

    val bleDevices = found.filter { it.isBle }.sortedByDescending { it.rssi }
    val gattColor = when {
        gattState.equals("Connected", ignoreCase = true) -> BtColors.Emerald
        gattState.equals("Connecting", ignoreCase = true) -> BtColors.Amber
        else -> BtColors.Slate
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            LabCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionTitle("LE Scanner")
                    StatusPill(
                        label = "${bleDevices.size} found",
                        dotColor = if (bleDevices.isNotEmpty()) BtColors.Cyan else BtColors.Slate,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(vm::startBleScan, modifier = Modifier.weight(1f)) {
                        Text("Start Scan")
                    }
                    OutlinedButton(vm::stopBleScan, modifier = Modifier.weight(1f)) {
                        Text("Stop")
                    }
                }
            }
        }

        item {
            LabCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        SectionTitle("GATT Client")
                        Spacer(Modifier.height(4.dp))
                        StatusPill(label = gattState, dotColor = gattColor)
                    }
                    OutlinedButton(
                        onClick = vm::disconnectGatt,
                        enabled = !gattState.equals("Disconnected", ignoreCase = true),
                    ) {
                        Text("Disconnect")
                    }
                }
                if (last.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = last,
                            modifier = Modifier.padding(10.dp),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        if (chars.isNotEmpty()) {
            item {
                SectionHeader("Characteristics (${chars.size})")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = writePayload,
                    onValueChange = { writePayload = it },
                    label = { Text("Write payload (UTF-8)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            items(chars, key = { it.serviceUuid.toString() + it.uuid }) { c ->
                LabCard {
                    Text(
                        "SVC  ${c.serviceUuid}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "CHR  ${c.uuid}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        propsString(c.props).split("|").filter { it != "none" }.forEach { prop ->
                            TagChip(prop, propertyColor(prop))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (c.props and BluetoothGattCharacteristic.PROPERTY_READ != 0) {
                            FilledTonalButton(
                                onClick = { vm.read(c.serviceUuid, c.uuid) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) { Text("Read", fontSize = 12.sp) }
                        }
                        if (c.props and (BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) {
                            FilledTonalButton(
                                onClick = { vm.write(c.serviceUuid, c.uuid, writePayload) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) { Text("Write", fontSize = 12.sp) }
                        }
                        if (c.props and (BluetoothGattCharacteristic.PROPERTY_NOTIFY or BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) {
                            OutlinedButton(
                                onClick = { vm.subscribe(c.serviceUuid, c.uuid) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) { Text("Subscribe", fontSize = 12.sp) }
                        }
                    }
                }
            }
        }

        item { SectionHeader("Nearby BLE Devices") }

        if (bleDevices.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No BLE devices scanned yet",
                    body = "Tap Start Scan to discover nearby Bluetooth Low Energy peripherals and connect via GATT.",
                )
            }
        } else {
            items(bleDevices, key = { "ble-" + it.address }) { d ->
                DeviceCard(
                    device = d,
                    actionLabel = "GATT",
                    onAction = { vm.connectGatt(d.address) },
                )
            }
        }
    }
}

@Composable
private fun ClassicTab(vm: BtViewModel) {
    val found by vm.found.collectAsStateWithLifecycle()
    val bonded by vm.bonded.collectAsStateWithLifecycle()
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val classicFound = found.filter { !it.isBle }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            LabCard {
                SectionTitle("Classic Controls")
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(vm::startClassicDiscovery, modifier = Modifier.weight(1f)) {
                        Text("Discover")
                    }
                    OutlinedButton(vm::refreshBonded, modifier = Modifier.weight(1f)) {
                        Text("Refresh Bonded")
                    }
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = vm::connectProfileProxies,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Attach A2DP + HFP Profile Proxies")
                }
            }
        }

        item {
            LabCard {
                SectionTitle("Profile Connections")
                Spacer(Modifier.height(8.dp))
                if (profiles.isEmpty()) {
                    Text(
                        "Proxies not attached yet. Tap the button above to inspect connected A2DP & HFP devices.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    profiles.forEachIndexed { idx, line ->
                        if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        val isConnected = !line.endsWith(": none")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isConnected) BtColors.Emerald else BtColors.Slate),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = line,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Tip: Pair a headset or car kit, play music (A2DP) and place a call (HFP/SCO), then watch the Log tab.",
                        modifier = Modifier.padding(10.dp),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item { SectionHeader("Bonded Devices (${bonded.size})") }
        if (bonded.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No bonded devices loaded",
                    body = "Tap Refresh Bonded to list devices paired with this phone.",
                )
            }
        } else {
            items(bonded, key = { "bond-" + it.address }) { d ->
                LabCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_nav_classic),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                d.name ?: "(unnamed)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                            )
                            Text(
                                d.address,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TagChip("BONDED", BtColors.Emerald)
                    }
                }
            }
        }

        item { SectionHeader("Discovered (Classic)") }
        if (classicFound.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Classic devices discovered",
                    body = "Tap Discover to run inquiry scan for nearby discoverable Bluetooth Classic devices.",
                )
            }
        } else {
            items(classicFound, key = { "cl-" + it.address }) { d ->
                DeviceCard(
                    device = d,
                    actionLabel = "Pair",
                    onAction = { vm.pair(d.address) },
                )
            }
        }
    }
}

@Composable
private fun ServerTab(vm: BtViewModel) {
    val status by vm.serverStatus.collectAsStateWithLifecycle()
    val statusColor = when {
        status.startsWith("Running") -> BtColors.Emerald
        status.startsWith("Starting") -> BtColors.Amber
        status.contains("failed", ignoreCase = true) -> BtColors.Rose
        else -> BtColors.Slate
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            LabCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionTitle("Echo GATT Server")
                    StatusPill(label = if (status.startsWith("Running")) "LIVE" else status.uppercase().take(12), dotColor = statusColor)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    status,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(vm::startServer, modifier = Modifier.weight(1f)) {
                        Text("Start Server")
                    }
                    OutlinedButton(vm::stopServer, modifier = Modifier.weight(1f)) {
                        Text("Stop")
                    }
                }
            }
        }

        item {
            LabCard {
                SectionTitle("Service Profile")
                Spacer(Modifier.height(8.dp))
                UuidRow("Echo Service", BtController.ECHO_SERVICE.toString())
                Spacer(Modifier.height(6.dp))
                UuidRow("Echo Characteristic", BtController.ECHO_CHAR.toString())
                Spacer(Modifier.height(6.dp))
                UuidRow("CCCD Descriptor", BtController.CCCD.toString())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagChip("READ", BtColors.Cobalt)
                    TagChip("WRITE", BtColors.Amber)
                    TagChip("NOTIFY", BtColors.Emerald)
                }
            }
        }

        item {
            LabCard {
                SectionTitle("How to test")
                Spacer(Modifier.height(8.dp))
                StepLine("1", "Tap Start Server to begin BLE advertising.")
                StepLine("2", "Open BtLab's BLE tab (or nRF Connect) on a second phone.")
                StepLine("3", "Connect, subscribe to notifications, and write bytes to Echo.")
                StepLine("4", "Subscribed clients receive echoed notifications; see every request in Log.")
            }
        }
    }
}

@Composable
private fun LogTab(lines: List<String>) {
    var selectedTag by rememberSaveable { mutableStateOf("ALL") }
    val tags = listOf("ALL", "GATT", "SCAN", "ADV", "SERVER", "A2DP", "HFP", "SCO", "BOND", "ACL", "ADAPTER", "PROFILE")
    val filtered = remember(lines, selectedTag) {
        if (selectedTag == "ALL") lines else lines.filter { it.contains("[$selectedTag]") }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${filtered.size} event${if (filtered.size == 1) "" else "s"}",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = EventLog::clear,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Text("Clear", fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(tags) { tag ->
                val active = tag == selectedTag
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (active) null else androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { selectedTag = tag },
                ) {
                    Text(
                        text = tag,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Box(Modifier.padding(horizontal = 14.dp)) {
                EmptyStateCard(
                    title = if (selectedTag == "ALL") "Timeline is empty" else "No $selectedTag events",
                    body = "Bluetooth callbacks, GATT requests, profile changes, and state transitions appear here live.",
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered) { raw ->
                    LogRow(raw)
                }
            }
        }
    }
}

@Composable
private fun LogRow(raw: String) {
    // Expected format: "HH:mm:ss.SSS [TAG] message"
    val time = raw.substringBefore(" [", "")
    val tag = raw.substringAfter("[", "").substringBefore("]", "LOG")
    val msg = raw.substringAfter("] ", raw)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TagChip(tag, logTagColor(tag))
                if (time.isNotEmpty()) {
                    Text(
                        time,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                msg,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun DeviceCard(device: Found, actionLabel: String, onAction: () -> Unit) {
    LabCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SignalBars(rssi = device.rssi)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = device.name ?: "(unnamed device)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${device.address}  •  ${device.rssi} dBm",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(actionLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SignalBars(rssi: Int) {
    val activeBars = when {
        rssi >= -55 -> 4
        rssi >= -68 -> 3
        rssi >= -82 -> 2
        else -> 1
    }
    val activeColor = when (activeBars) {
        4, 3 -> BtColors.Emerald
        2 -> BtColors.Amber
        else -> BtColors.Slate
    }
    Row(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(activeColor.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(6.dp, 10.dp, 14.dp, 18.dp).forEachIndexed { idx, h ->
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (idx < activeBars) activeColor else activeColor.copy(alpha = 0.25f)),
            )
        }
    }
}

@Composable
private fun LabCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) { content() }
    }
}

@Composable
private fun EmptyStateCard(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 2.dp, top = 4.dp),
    )
}

@Composable
private fun StatusPill(
    label: String,
    dotColor: Color,
    backgroundColor: Color = dotColor.copy(alpha = 0.14f),
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = backgroundColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
            )
        }
    }
}

@Composable
private fun TagChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.15f),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = color,
        )
    }
}

@Composable
private fun UuidRow(label: String, uuid: String) {
    Column {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            uuid,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun StepLine(num: String, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                num,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp,
        )
    }
}

private fun propertyColor(prop: String): Color = when (prop) {
    "READ" -> BtColors.CobaltBright
    "WRITE", "WRITE_NR" -> BtColors.Amber
    "NOTIFY", "INDICATE" -> BtColors.Emerald
    else -> BtColors.Slate
}

private fun logTagColor(tag: String): Color = when (tag) {
    "GATT" -> BtColors.CobaltBright
    "SERVER", "ADV" -> BtColors.Emerald
    "A2DP" -> BtColors.Violet
    "HFP", "SCO" -> BtColors.Amber
    "BOND" -> BtColors.Rose
    "SCAN", "DISCOVERY" -> BtColors.Cyan
    "ACL", "ADAPTER", "PROFILE" -> BtColors.Slate
    else -> BtColors.CobaltBright
}
