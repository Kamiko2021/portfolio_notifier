package com.example.portfolio_notifier

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.portfolio_notifier.model.ContactMessage
import com.example.portfolio_notifier.model.Visitor
import com.example.portfolio_notifier.ui.theme.Portfolio_notifierTheme
import com.example.portfolio_notifier.viewmodel.MainTab
import com.example.portfolio_notifier.viewmodel.SortType
import com.example.portfolio_notifier.viewmodel.VisitorViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Install Splash Screen before super.onCreate()
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Portfolio_notifierTheme {
                MainContainer()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun MainContainer(viewModel: VisitorViewModel = viewModel()) {
    val currentTab by viewModel.currentTab.collectAsState()
    val visitors by viewModel.visitors.collectAsState()
    val messages by viewModel.messages.collectAsState()
    
    // Notification state
    var showNotification by remember { mutableStateOf<String?>(null) }
    
    // Real-time notifications logic
    var lastVisitorCount by remember { mutableIntStateOf(0) }
    var lastMessageCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(visitors.size) {
        if (visitors.size > lastVisitorCount && (lastVisitorCount != 0)) {
            viewModel.playNotificationSound()
            showNotification = "New Visitor on your Profile!"
        }
        lastVisitorCount = visitors.size
    }

    LaunchedEffect(messages.size) {
        if (messages.size > lastMessageCount && (lastMessageCount != 0)) {
            viewModel.playNotificationSound()
            showNotification = "New Message: ${messages.firstOrNull()?.subject ?: "Contact Request"}"
        }
        lastMessageCount = messages.size
    }

    // Auto-hide notification pop-up
    LaunchedEffect(showNotification) {
        if (showNotification != null) {
            delay(4000)
            showNotification = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.icon_image),
                                contentDescription = null,
                                modifier = Modifier.size(32.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Portfolio Admin", fontWeight = FontWeight.ExtraBold)
                        }
                    },
                    actions = {
                        var showDeleteDialog by remember { mutableStateOf(false) }
                        val isVisitors = currentTab == MainTab.VISITORS
                        val isEmpty = if (isVisitors) visitors.isEmpty() else messages.isEmpty()

                        if (!isEmpty) {
                            IconButton(onClick = { showDeleteDialog = true }) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear all", tint = MaterialTheme.colorScheme.error)
                            }
                        }

                        if (showDeleteDialog) {
                            AlertDialog(
                                onDismissRequest = { showDeleteDialog = false },
                                title = { Text("Confirm Reset") },
                                text = { Text("Are you sure you want to delete all ${if (isVisitors) "visitor logs" else "messages"}? This action cannot be undone.") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        if (isVisitors) viewModel.clearVisitors() else viewModel.clearMessages()
                                        showDeleteDialog = false
                                    }) {
                                        Text("Delete All", color = MaterialTheme.colorScheme.error)
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showDeleteDialog = false }) {
                                        Text("Cancel")
                                    }
                                }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentTab == MainTab.VISITORS,
                        onClick = { viewModel.setTab(MainTab.VISITORS) },
                        icon = { Icon(Icons.Default.Group, null) },
                        label = { Text("Visitors") }
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.MESSAGES,
                        onClick = { viewModel.setTab(MainTab.MESSAGES) },
                        icon = { Icon(Icons.AutoMirrored.Filled.Message, null) },
                        label = { Text("Messages") }
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Column(modifier = Modifier.padding(innerPadding)) {
                if (currentTab == MainTab.VISITORS) {
                    VisitorContent(viewModel)
                } else {
                    MessageContent(messages)
                }
            }
        }

        // Custom Pop-up Notification
        AnimatedVisibility(
            visible = showNotification != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 60.dp, start = 16.dp, end = 16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.NotificationsActive, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = showNotification ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
fun VisitorContent(viewModel: VisitorViewModel) {
    val visitors by viewModel.visitors.collectAsState()
    val sortType by viewModel.sortType.collectAsState()

    Column {
        SortTabs(selectedType = sortType, onTypeSelected = { viewModel.setSortType(it) })
        if (visitors.isEmpty()) {
            EmptyState("No visitors found for this period", Icons.Default.PersonSearch)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visitors) { visitor -> VisitorItem(visitor) }
            }
        }
    }
}

@Composable
fun MessageContent(messages: List<ContactMessage>) {
    if (messages.isEmpty()) {
        EmptyState("No messages yet", Icons.Default.MailOutline)
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { message -> MessageItem(message) }
        }
    }
}

@Composable
fun EmptyState(text: String, icon: ImageVector) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortTabs(selectedType: SortType, onTypeSelected: (SortType) -> Unit) {
    val tabs = listOf(SortType.DAILY, SortType.MONTHLY, SortType.YEARLY)
    SecondaryTabRow(selectedTabIndex = tabs.indexOf(selectedType)) {
        tabs.forEach { type ->
            Tab(
                selected = selectedType == type,
                onClick = { onTypeSelected(type) },
                text = {
                    Text(type.name.lowercase().replaceFirstChar { it.uppercase() })
                }
            )
        }
    }
}

@Composable
fun VisitorItem(visitor: Visitor) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Visitor #${visitor.count ?: "1"}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("ID: ${visitor.id?.takeLast(6) ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(formatDate(visitor.timestamp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(formatTime(visitor.timestamp), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun MessageItem(message: ContactMessage) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(message.name ?: "Unknown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatDate(message.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text(formatTime(message.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                }
            }
            Text(message.subject ?: "No Subject", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(message.message ?: "", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(8.dp))
            Text(message.email ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

fun formatDate(timestamp: String?): String {
    if (timestamp == null) return "Unknown"
    return try {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val date = isoFormat.parse(timestamp)
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(date!!)
    } catch (e: Exception) { "Invalid" }
}

fun formatTime(timestamp: String?): String {
    if (timestamp == null) return ""
    return try {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val date = isoFormat.parse(timestamp)
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(date!!)
    } catch (e: Exception) { "" }
}
