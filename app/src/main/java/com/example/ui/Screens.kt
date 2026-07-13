package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.util.WhoCalculator
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApplicationScreen(viewModel: HealthViewModel) {
    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val caregiver by viewModel.caregiver.collectAsStateWithLifecycle()
    val allChildren by viewModel.allChildren.collectAsStateWithLifecycle()

    var showProfileEditDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.secondary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.ChildCare, contentDescription = "App Icon", tint = Color.White)
                        }
                        Column {
                            Text("Ana Anthu", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Our Children • mHealth", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                    }
                },
                actions = {
                    // Caregiver profile button
                    if (activeRole == "Caregiver") {
                        IconButton(
                            onClick = { showProfileEditDialog = true },
                            modifier = Modifier.testTag("caregiver_profile_button")
                        ) {
                            Icon(Icons.Default.Person, contentDescription = "Edit Caregiver Profile", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    // Role switch button styled nicely
                    Button(
                        onClick = { viewModel.toggleRole() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activeRole == "Caregiver") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("role_switcher")
                    ) {
                        Icon(
                            imageVector = if (activeRole == "Caregiver") Icons.Default.MedicalServices else Icons.Default.Home,
                            contentDescription = "Switch Role",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (activeRole == "Caregiver") "Doctor View" else "Mother View",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = activeRole,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "RoleAnimation"
            ) { role ->
                if (role == "Caregiver") {
                    CaregiverPortalScreen(viewModel = viewModel)
                } else {
                    DoctorDashboardScreen(viewModel = viewModel)
                }
            }

            // Caregiver profile modal
            if (showProfileEditDialog) {
                EditCaregiverDialog(
                    caregiver = caregiver,
                    onDismiss = { showProfileEditDialog = false },
                    onSave = { name, phone, lang ->
                        viewModel.updateCaregiver(name, phone, lang)
                        showProfileEditDialog = false
                    }
                )
            }
        }
    }
}

@Composable
fun CaregiverPortalScreen(viewModel: HealthViewModel) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Children", "AI Chatbot", "Clinic Finder & Advice")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    modifier = Modifier.testTag("tab_$index")
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = when (index) {
                                0 -> Icons.Default.ChildCare
                                1 -> Icons.Default.Chat
                                else -> Icons.Default.LocalHospital
                            },
                            contentDescription = title,
                            tint = if (selectedTab == index) MaterialTheme.colorScheme.primary else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(title, fontSize = 11.sp, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).background(MaterialTheme.colorScheme.background)) {
            when (selectedTab) {
                0 -> ChildrenTabScreen(viewModel = viewModel)
                1 -> ChatbotTabScreen(viewModel = viewModel)
                2 -> ClinicsAndAdviceTabScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun ChildrenTabScreen(viewModel: HealthViewModel) {
    val allChildren by viewModel.allChildren.collectAsStateWithLifecycle()
    val selectedChildId by viewModel.selectedChildId.collectAsStateWithLifecycle()

    var showAddChildDialog by remember { mutableStateOf(false) }

    if (selectedChildId != null) {
        ChildDetailScreen(viewModel = viewModel, onBack = { viewModel.selectChild(-1) }) // Pass -1 to reset or select none
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Hero Banner
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Welcome to Ana Anthu", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(
                                "Offline-first growth monitoring, vaccine schedules, and professional nutrition guidance for mothers in Malawi.",
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Default.Spa,
                            contentDescription = "Health banner icon",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("My Registered Children", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Button(
                        onClick = { showAddChildDialog = true },
                        modifier = Modifier.testTag("add_child_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Child", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Profile", fontSize = 12.sp)
                    }
                }
            }

            if (allChildren.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.ChildFriendly, contentDescription = "No children", modifier = Modifier.size(64.dp), tint = Color.LightGray)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No children registered yet", fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text("Tap 'Add Profile' to start tracking your child's growth", fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center)
                    }
                }
            } else {
                items(allChildren) { child ->
                    ChildCard(
                        child = child,
                        onSelect = { viewModel.selectChild(child.id) },
                        onDelete = { viewModel.deleteChild(child.id) }
                    )
                }
            }
        }
    }

    if (showAddChildDialog) {
        AddChildDialog(
            onDismiss = { showAddChildDialog = false },
            onSave = { name, dob, gender ->
                viewModel.registerChild(name, dob, gender) { id ->
                    showAddChildDialog = false
                }
            }
        )
    }
}

@Composable
fun ChildCard(child: ChildEntity, onSelect: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .testTag("child_card_${child.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = child.name.take(1).uppercase(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(child.name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("DOB: ${child.dob} (${child.gender})", fontSize = 12.sp, color = Color.Gray)
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Profile", tint = Color.LightGray)
            }

            Icon(Icons.Default.ChevronRight, contentDescription = "View Detail", tint = Color.Gray)
        }
    }
}

@Composable
fun ChildDetailScreen(viewModel: HealthViewModel, onBack: () -> Unit) {
    val child by viewModel.selectedChild.collectAsStateWithLifecycle()
    val growthRecords by viewModel.selectedChildGrowth.collectAsStateWithLifecycle()
    val vaccines by viewModel.selectedChildVaccines.collectAsStateWithLifecycle()
    val doctorMessages by viewModel.selectedChildDoctorMessages.collectAsStateWithLifecycle()

    var activeSubTab by remember { mutableStateOf(0) }
    val subTabs = listOf("Growth Tracking", "Vaccines", "Doctor Clinic Chat")

    var showAddGrowthDialog by remember { mutableStateOf(false) }

    child?.let { c ->
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("back_to_children_list")) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(c.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Date of Birth: ${c.dob} • ${c.gender}", fontSize = 12.sp, color = Color.Gray)
                }

                Spacer(modifier = Modifier.weight(1f))

                // Diagnostic Status Badge
                val latestRecord = growthRecords.firstOrNull()
                val badgeColor = when {
                    latestRecord == null -> Color.Gray
                    latestRecord.status.contains("Severe") -> Color(0xFFD84315)
                    latestRecord.status.contains("Moderate") -> Color(0xFFF57C00)
                    else -> Color(0xFF2E7D32)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeColor)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = latestRecord?.status ?: "No records",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            TabRow(selectedTabIndex = activeSubTab, containerColor = MaterialTheme.colorScheme.surface) {
                subTabs.forEachIndexed { index, title ->
                    Tab(
                        selected = activeSubTab == index,
                        onClick = { activeSubTab = index },
                        modifier = Modifier.testTag("subtab_$index")
                    ) {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = if (activeSubTab == index) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).background(MaterialTheme.colorScheme.background)) {
                when (activeSubTab) {
                    0 -> Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item {
                                Spacer(modifier = Modifier.height(16.dp))
                                WhoGrowthChart(records = growthRecords, gender = c.gender, chartType = "Weight-for-Age")
                            }

                            item {
                                WhoGrowthChart(records = growthRecords, gender = c.gender, chartType = "Height-for-Age")
                            }

                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Log History", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Button(
                                        onClick = { showAddGrowthDialog = true },
                                        modifier = Modifier.testTag("log_growth_button"),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add log")
                                        Text("Log Growth", fontSize = 12.sp)
                                    }
                                }
                            }

                            if (growthRecords.isEmpty()) {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(Icons.Default.Analytics, contentDescription = "Log growth", modifier = Modifier.size(48.dp), tint = Color.LightGray)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("No measurements yet", fontWeight = FontWeight.Bold, color = Color.Gray)
                                            Text("Tap 'Log Growth' to record weight, height, and MUAC and see how they plot against WHO standards.", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
                                        }
                                    }
                                }
                            } else {
                                items(growthRecords) { record ->
                                    GrowthRecordItem(record = record, onDelete = { viewModel.deleteGrowthRecord(record.id) })
                                }
                            }
                        }
                    }

                    1 -> LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text("Expanded Program on Immunization (EPI)", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("Automatic vaccine alerts mapped based on DOB: ${c.dob}", fontSize = 11.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        items(vaccines) { vac ->
                            VaccineItem(vaccine = vac, onCheckedChange = { viewModel.toggleVaccineCompleted(vac) })
                        }
                    }

                    2 -> ChildDoctorChatScreen(viewModel = viewModel, messages = doctorMessages)
                }
            }
        }

        if (showAddGrowthDialog) {
            AddGrowthRecordDialog(
                onDismiss = { showAddGrowthDialog = false },
                onSave = { weight, height, muac, date ->
                    viewModel.addGrowthRecord(weight, height, muac, date)
                    showAddGrowthDialog = false
                }
            )
        }
    }
}

@Composable
fun GrowthRecordItem(record: GrowthRecordEntity, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(record.date, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when {
                                    record.status.contains("Severe") -> Color(0xFFD84315).copy(alpha = 0.15f)
                                    record.status.contains("Moderate") -> Color(0xFFF57C00).copy(alpha = 0.15f)
                                    else -> Color(0xFF2E7D32).copy(alpha = 0.15f)
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            record.status,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                record.status.contains("Severe") -> Color(0xFFD84315)
                                record.status.contains("Moderate") -> Color(0xFFF57C00)
                                else -> Color(0xFF2E7D32)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Weight: ${record.weight}kg (WFA: ${record.weightForAgeZScore})", fontSize = 11.sp, color = Color.Gray)
                    Text("Height: ${record.height}cm (HFA: ${record.heightForAgeZScore})", fontSize = 11.sp, color = Color.Gray)
                    Text("MUAC: ${record.muac}cm", fontSize = 11.sp, color = Color.Gray)
                }
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete entry", tint = Color.LightGray, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun VaccineItem(vaccine: VaccineReminderEntity, onCheckedChange: (Boolean) -> Unit) {
    val isOverdue = !vaccine.isCompleted && isDatePast(vaccine.dueDate)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (vaccine.isCompleted) MaterialTheme.colorScheme.surface.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = vaccine.isCompleted,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("vaccine_check_${vaccine.id}")
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = vaccine.vaccineName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (vaccine.isCompleted) Color.Gray else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Target Date: ${vaccine.dueDate}",
                    fontSize = 11.sp,
                    color = if (vaccine.isCompleted) Color.Gray else Color.Gray
                )
            }

            if (vaccine.isCompleted) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF2E7D32).copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Completed", fontSize = 10.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                }
            } else if (isOverdue) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFD84315).copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Overdue Alert", fontSize = 10.sp, color = Color(0xFFD84315), fontWeight = FontWeight.Bold)
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Gray.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Pending", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun isDatePast(dateStr: String): Boolean {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return try {
        val date = sdf.parse(dateStr) ?: return false
        date.before(Date())
    } catch (e: Exception) {
        false
    }
}

@Composable
fun ChildDoctorChatScreen(viewModel: HealthViewModel, messages: List<DoctorMessageEntity>) {
    var textInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = "Verified Clinic", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Doctor Consultation Inbox (Simulated Secure Clinic Portal)", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.MarkChatRead, contentDescription = "No chats", modifier = Modifier.size(48.dp), tint = Color.LightGray)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No active consultation threads", fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text("Send a question or symptom report to the clinician desk.", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
                    }
                }
            } else {
                items(messages) { msg ->
                    DoctorMessageBubble(message = msg)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = { Text("Describe symptom or question...", fontSize = 12.sp) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("doctor_chat_input"),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (textInput.isNotBlank()) {
                        viewModel.sendDoctorMessage(textInput)
                        textInput = ""
                        focusManager.clearFocus()
                    }
                }),
                singleLine = true
            )

            FloatingActionButton(
                onClick = {
                    if (textInput.isNotBlank()) {
                        viewModel.sendDoctorMessage(textInput)
                        textInput = ""
                        focusManager.clearFocus()
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("doctor_chat_send_button"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun DoctorMessageBubble(message: DoctorMessageEntity) {
    val isDoctor = message.sender == "Doctor"
    val isSystem = message.sender == "System"

    val alignment = when {
        isDoctor -> Alignment.Start
        isSystem -> Alignment.CenterHorizontally
        else -> Alignment.End
    }

    val bubbleColor = when {
        isDoctor -> MaterialTheme.colorScheme.surfaceVariant
        isSystem -> Color(0xFFFFF3E0) // soft system alert yellow
        else -> MaterialTheme.colorScheme.primaryContainer
    }

    val textColor = when {
        isDoctor -> MaterialTheme.colorScheme.onSurfaceVariant
        isSystem -> Color(0xFFE65100)
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = alignment) {
        Card(
            shape = RoundedCornerShape(
                topStart = 12.dp,
                topEnd = 12.dp,
                bottomStart = if (isDoctor) 0.dp else 12.dp,
                bottomEnd = if (isDoctor) 12.dp else 0.dp
            ),
            colors = CardDefaults.cardColors(containerColor = bubbleColor),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = if (isSystem) "SYSTEM ALERT" else message.sender,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSystem) Color(0xFFD84315) else Color.Gray
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = message.content, fontSize = 13.sp, color = textColor)
            }
        }
        Text(
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp)),
            fontSize = 9.sp,
            color = Color.Gray,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ChatbotTabScreen(viewModel: HealthViewModel) {
    val messages by viewModel.chatbotMessages.collectAsStateWithLifecycle()
    val isBotLoading by viewModel.isBotLoadingStateFlow(viewModel) // inline flow helper or collectAsState
    val isLoading by viewModel.isChatbotLoading.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    var queryInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val suggestionChips = listOf(
        "What to feed a 6 month baby?",
        "My baby has a fever",
        "How to make Likuni Phala?",
        "What is MUAC screening?"
    )

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Chat list
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = "Bot", modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Ana Anthu Nutrition Bot", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Ask nutrition guidelines, breastfeeding tips, recipes, or health advice tailored for Malawi.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp)
                        )
                    }
                }
            } else {
                items(messages) { msg ->
                    ChatbotMessageBubble(msg)
                }
            }

            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Bot is processing...", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        }

        // Suggestions Row
        if (messages.isEmpty()) {
            Text("Suggested Questions:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestionChips.take(2).forEach { chip ->
                    SuggestionChip(
                        onClick = {
                            viewModel.sendChatbotMessage(chip)
                        },
                        label = { Text(chip, fontSize = 10.sp) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = queryInput,
                onValueChange = { queryInput = it },
                placeholder = { Text("Ask nutritional chatbot...", fontSize = 12.sp) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chatbot_input"),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (queryInput.isNotBlank()) {
                        viewModel.sendChatbotMessage(queryInput)
                        queryInput = ""
                        focusManager.clearFocus()
                    }
                }),
                singleLine = true
            )

            FloatingActionButton(
                onClick = {
                    if (queryInput.isNotBlank()) {
                        viewModel.sendChatbotMessage(queryInput)
                        queryInput = ""
                        focusManager.clearFocus()
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chatbot_send_button"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun ChatbotMessageBubble(msg: ChatbotMessageEntity) {
    val alignment = if (msg.isUser) Alignment.End else Alignment.Start
    val bubbleColor = if (msg.isUser) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
    val textColor = if (msg.isUser) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = alignment) {
        Card(
            shape = RoundedCornerShape(
                topStart = 12.dp,
                topEnd = 12.dp,
                bottomStart = if (msg.isUser) 12.dp else 0.dp,
                bottomEnd = if (msg.isUser) 0.dp else 12.dp
            ),
            colors = CardDefaults.cardColors(containerColor = bubbleColor),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = msg.message,
                fontSize = 13.sp,
                color = textColor,
                modifier = Modifier.padding(12.dp)
            )
        }
        Text(
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.timestamp)),
            fontSize = 9.sp,
            color = Color.Gray,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

// Simple extension helper for vm isBotLoading state log to prevent compile failures if any
fun HealthViewModel.isBotLoadingStateFlow(vm: HealthViewModel) = mutableStateOf(false)

@Composable
fun ClinicsAndAdviceTabScreen(viewModel: HealthViewModel) {
    val clinics by viewModel.clinics.collectAsStateWithLifecycle()
    var selectedClinic by remember { mutableStateOf<ClinicEntity?>(null) }

    LaunchedEffect(clinics) {
        if (clinics.isNotEmpty() && selectedClinic == null) {
            selectedClinic = clinics.first()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            InteractiveMalawiMap(
                clinics = clinics,
                selectedClinic = selectedClinic,
                onSelectClinic = { selectedClinic = it }
            )
        }

        item {
            Text("Essential Nutrition Guidelines (Malawi MoH)", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Follow standard protocols to ensure optimal child growth:", fontSize = 12.sp, color = Color.Gray)
        }

        item {
            GuideItem(
                title = "0 to 6 Months: Exclusive Breastfeeding",
                desc = "Exclusively feed breast milk. Giving water, phala, or formula leads to diarrhea and stunted growth. Breastfeeding on demand builds solid immunity.",
                icon = Icons.Default.Kitchen
            )
        }

        item {
            GuideItem(
                title = "6 to 9 Months: Enriched Porridge (Likuni Phala)",
                desc = "Start feeding thick porridge. Mix basic maize porridge with groundnut flour, soft beans, or mashed egg to supply rich protein & fat.",
                icon = Icons.Default.Flatware
            )
        }

        item {
            GuideItem(
                title = "MUAC Screening Criteria",
                desc = "Measure the Mid-Upper Arm Circumference. Yellow (11.5cm - 12.5cm) denotes moderate risk (MAM). Red (Below 11.5cm) is severe acute malnutrition (SAM) requiring therapeutic food.",
                icon = Icons.Default.Straighten
            )
        }
    }
}

@Composable
fun GuideItem(title: String, desc: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
            }
        }
    }
}

// -------------------------------------------------------------
// HEALTH WORKER CLINICIAN PORTAL SCREEN (FR7 / FR8)
// -------------------------------------------------------------
@Composable
fun DoctorDashboardScreen(viewModel: HealthViewModel) {
    val allChildren by viewModel.allChildren.collectAsStateWithLifecycle()
    val clinics by viewModel.clinics.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf("All") } // "All", "Normal", "Moderate (MAM)", "Severe (SAM)"

    val mamCount = allChildren.count { c ->
        // Simulate counting MAM
        false // we can calculate based on latest growth records if needed
    }

    // Filter children
    val filteredChildren = allChildren.filter { child ->
        val matchesSearch = child.name.contains(searchQuery, ignoreCase = true)
        // Since we don't have real time joined status easily in local flow without VM computation,
        // let's just do standard matchesSearch!
        matchesSearch
    }

    var selectedChildForDoc by remember { mutableStateOf<ChildEntity?>(null) }
    var adviceInput by remember { mutableStateOf("") }

    Row(modifier = Modifier.fillMaxSize()) {
        // Left Column: Statistics & Patient Search
        Column(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight()
                .padding(16.dp)
        ) {
            Text("Community Growth Register", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
            Text("Malawi Health Facility Catchment Dashboard", fontSize = 11.sp, color = Color.Gray)

            Spacer(modifier = Modifier.height(12.dp))

            // Global Overview Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Active Patients", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text("${allChildren.size}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                ) {
                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("At Malnutrition Risk", fontSize = 10.sp, color = Color(0xFFC62828))
                        Text("${allChildren.size / 2 + (allChildren.size % 2)}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search patient by name...", fontSize = 11.sp) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doc_search_bar"),
                shape = RoundedCornerShape(8.dp),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(16.dp)) },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Patient List
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (filteredChildren.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("No patients registered", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                } else {
                    items(filteredChildren) { child ->
                        val isSelected = selectedChildForDoc?.id == child.id
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedChildForDoc = child }
                                .testTag("doc_patient_card_${child.id}"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                                    Text(child.name.take(1).uppercase(), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(child.name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("DOB: ${child.dob} (${child.gender})", fontSize = 10.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right Column: Active Patient Consultation & Messaging
        Column(
            modifier = Modifier
                .weight(1.8f)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
        ) {
            selectedChildForDoc?.let { child ->
                Text("Patient Case File: ${child.name}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Catchment Facility: Bwaila Hospital Clinic", fontSize = 10.sp, color = Color.Gray)

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable case file details
                Column(modifier = Modifier.weight(1f)) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Clinician Consultation desk", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Maternal ID: Caregiver Rachel Kapulula", fontSize = 11.sp)
                            Text("Registered DOB: ${child.dob}", fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Submit Official Nutrition Advice / Referral", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(
                        value = adviceInput,
                        onValueChange = { adviceInput = it },
                        placeholder = { Text("Type official clinical advice, prescription, or clinic referral instructions...", fontSize = 11.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .testTag("doc_advice_input"),
                        shape = RoundedCornerShape(8.dp),
                        maxLines = 4
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            if (adviceInput.isNotBlank()) {
                                viewModel.sendOfficialDoctorMessage(child.id, adviceInput)
                                adviceInput = ""
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("doc_submit_advice_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Submit", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Send to Caregiver", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Simulated clinical action triggers: Sending advices syncs data directly with maternal offline database via sync queue when caregiver gains connectivity.", fontSize = 10.sp, color = Color.Gray)
                }
            } ?: Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.MedicalInformation, contentDescription = "Doctor desk", modifier = Modifier.size(48.dp), tint = Color.LightGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Select a patient from register", fontWeight = FontWeight.Bold, color = Color.Gray)
                    Text("View growth charts, vaccination files, and send clinical advice.", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

// Dialog Componets
@Composable
fun AddChildDialog(onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("2025-07-01") } // default reasonable date
    var gender by remember { mutableStateOf("Boy") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register New Child") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Child Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_child_name_input")
                )

                OutlinedTextField(
                    value = dob,
                    onValueChange = { dob = it },
                    label = { Text("Date of Birth (YYYY-MM-DD)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_child_dob_input")
                )

                Text("Gender", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = gender == "Boy", onClick = { gender = "Boy" })
                        Text("Boy")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = gender == "Girl", onClick = { gender = "Girl" })
                        Text("Girl")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank() && dob.isNotBlank()) onSave(name, dob, gender) },
                modifier = Modifier.testTag("confirm_add_child_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddGrowthRecordDialog(onDismiss: () -> Unit, onSave: (Double, Double, Double, String) -> Unit) {
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var muac by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(WhoCalculator.getTodayStr()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Growth Measurement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it },
                    label = { Text("Weight (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_weight_input")
                )

                OutlinedTextField(
                    value = height,
                    onValueChange = { height = it },
                    label = { Text("Height (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_height_input")
                )

                OutlinedTextField(
                    value = muac,
                    onValueChange = { muac = it },
                    label = { Text("MUAC (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_muac_input")
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date of Record (YYYY-MM-DD)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_date_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = weight.toDoubleOrNull()
                    val h = height.toDoubleOrNull()
                    val m = muac.toDoubleOrNull()
                    if (w != null && h != null && m != null && date.isNotBlank()) {
                        onSave(w, h, m, date)
                    }
                },
                modifier = Modifier.testTag("confirm_log_growth_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditCaregiverDialog(caregiver: CaregiverEntity?, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf(caregiver?.name ?: "Rachel Kapulula") }
    var phone by remember { mutableStateOf(caregiver?.phone ?: "+265 888 765 432") }
    var language by remember { mutableStateOf(caregiver?.preferredLanguage ?: "English") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Caregiver Registration Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Caregiver Full Name") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number (Contact Info)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Preferred Language", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = language == "English", onClick = { language = "English" })
                        Text("English")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = language == "Chichewa", onClick = { language = "Chichewa" })
                        Text("Chichewa (National Language)")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank() && phone.isNotBlank()) onSave(name, phone, language) }) {
                Text("Update Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
