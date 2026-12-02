package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoFilter
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.automation.PhoneAutomation
import com.example.data.local.MemoryFactEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.WorkspaceFileEntity
import com.example.ui.AppToolRoute
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.RedstoneRed
import com.example.ui.theme.SteveCyan

private data class AppTileItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@Composable
fun AppsHubScreen(
    route: AppToolRoute,
    workspaceFiles: List<WorkspaceFileEntity>,
    selectedEditorFileId: Long?,
    memoryFacts: List<MemoryFactEntity>,
    reminders: List<ReminderEntity>,
    isVisionActive: Boolean,
    onNavigateRoute: (AppToolRoute) -> Unit,
    onSaveWorkspaceFile: (String, String, String) -> Unit,
    onDeleteWorkspaceFile: (Long) -> Unit,
    onSelectEditorFile: (Long?) -> Unit,
    onAddMemory: (String, String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onAddReminder: (String, String) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onGenerateViaAgent: (String) -> Unit,
    onToggleVision: () -> Unit
) {
    val context = LocalContext.current

    if (route != AppToolRoute.HUB) {
        BackHandler { onNavigateRoute(AppToolRoute.HUB) }
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onNavigateRoute(AppToolRoute.HUB) },
                    modifier = Modifier.testTag("tool_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Apps Hub",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = when (route) {
                        AppToolRoute.WHATSAPP -> "WhatsApp Automation"
                        AppToolRoute.YOUTUBE -> "YouTube Player & Search"
                        AppToolRoute.CODE_EDITOR -> "Code Editor & Live Preview"
                        AppToolRoute.NOTES_MEMORY -> "Notes & Memory Vault"
                        AppToolRoute.ALARM_REMINDER -> "Alarm & Reminders"
                        AppToolRoute.YT_SHORT_SCRIPT -> "YouTube Short Script Studio"
                        AppToolRoute.KALI_TERMUX -> "Kali / Termux Helper"
                        AppToolRoute.PHOTO_EDITOR -> "Photo Editor Studio"
                        AppToolRoute.HUB -> ""
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when (route) {
                    AppToolRoute.WHATSAPP -> WhatsAppToolView()
                    AppToolRoute.YOUTUBE -> YouTubeToolView()
                    AppToolRoute.CODE_EDITOR -> CodeEditorToolView(
                        files = workspaceFiles,
                        selectedId = selectedEditorFileId,
                        onSelectFile = onSelectEditorFile,
                        onSaveFile = onSaveWorkspaceFile,
                        onDeleteFile = onDeleteWorkspaceFile,
                        onAskAiToBuild = onGenerateViaAgent
                    )
                    AppToolRoute.NOTES_MEMORY -> NotesMemoryToolView(
                        facts = memoryFacts,
                        onAddMemory = onAddMemory,
                        onDeleteMemory = onDeleteMemory
                    )
                    AppToolRoute.ALARM_REMINDER -> AlarmReminderToolView(
                        reminders = reminders,
                        onAddReminder = onAddReminder,
                        onToggleReminder = onToggleReminder,
                        onDeleteReminder = onDeleteReminder
                    )
                    AppToolRoute.YT_SHORT_SCRIPT -> YtShortScriptToolView(
                        onGenerateScript = onGenerateViaAgent,
                        files = workspaceFiles
                    )
                    AppToolRoute.KALI_TERMUX -> KaliTermuxToolView()
                    AppToolRoute.PHOTO_EDITOR -> PhotoEditorToolView()
                    AppToolRoute.HUB -> Unit
                }
            }
        }
        return
    }

    val tiles = listOf(
        AppTileItem("WhatsApp", "Open ya Msg bhejo", Icons.AutoMirrored.Filled.Chat, Color(0xFF25D366)) {
            onNavigateRoute(AppToolRoute.WHATSAPP)
        },
        AppTileItem("YouTube", "Gana / Video chalao", Icons.Default.PlayCircle, RedstoneRed) {
            onNavigateRoute(AppToolRoute.YOUTUBE)
        },
        AppTileItem("Instagram", "Direct Instagram kholo", Icons.Default.CameraAlt, Color(0xFFE1306C)) {
            val msg = PhoneAutomation.openInstagram(context)
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        },
        AppTileItem("Code Studio", "HTML/Python + Preview", Icons.Default.Code, SteveCyan) {
            onNavigateRoute(AppToolRoute.CODE_EDITOR)
        },
        AppTileItem("Notes & Memory", "Yaadein aur Notes", Icons.Default.Description, GoldAccent) {
            onNavigateRoute(AppToolRoute.NOTES_MEMORY)
        },
        AppTileItem("Alarm & Reminder", "Subah utho time pe", Icons.Default.Alarm, Color(0xFF8E44AD)) {
            onNavigateRoute(AppToolRoute.ALARM_REMINDER)
        },
        AppTileItem("Short Script", "YouTube Shorts Viral", Icons.Default.MovieCreation, Color(0xFFFF6D00)) {
            onNavigateRoute(AppToolRoute.YT_SHORT_SCRIPT)
        },
        AppTileItem("Kali / Termux", "Linux & Termux Cmds", Icons.Default.Terminal, Color(0xFF263238)) {
            onNavigateRoute(AppToolRoute.KALI_TERMUX)
        },
        AppTileItem("Photo Editor", "Filters + Gallery Save", Icons.Default.PhotoFilter, EmeraldGreen) {
            onNavigateRoute(AppToolRoute.PHOTO_EDITOR)
        },
        AppTileItem("Screen Vision", if (isVisionActive) "Active (2s Loop)" else "Screen Dekho ON", Icons.Default.Visibility, Color(0xFF00897B)) {
            onToggleVision()
        },
        AppTileItem("Scroll Down", "Hands-free Scroll", Icons.Default.SwapVert, Color(0xFF546E7A)) {
            val msg = PhoneAutomation.scrollScreen(up = false)
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    )

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(tiles) { tile ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { tile.onClick() }
                    .testTag("app_tile_${tile.title.lowercase().replace(" ", "_")}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tile.color),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = tile.title,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = tile.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tile.subtitle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
