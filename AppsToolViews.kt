package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.automation.PhoneAutomation
import com.example.automation.PhotoFilterPreset
import com.example.data.local.MemoryFactEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.WorkspaceFileEntity
import com.example.ui.theme.MonoCodeFont

@Composable
fun WhatsAppToolView() {
    val context = LocalContext.current
    var phone by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Direct WhatsApp Message Bhejo", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone with Country Code (Optional, e.g. +9198...)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message Likho") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val res = PhoneAutomation.openWhatsApp(context, message.ifBlank { null }, phone.ifBlank { null })
                            Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Send / Open WhatsApp")
                    }
                }
            }
        }
    }
}

@Composable
fun YouTubeToolView() {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("YouTube Gana / Video Chalao", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Gana ya Video ka naam likho") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val res = PhoneAutomation.openYouTube(context, query.ifBlank { null })
                            Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("YouTube Chalao")
                    }
                }
            }
        }
    }
}

@Composable
fun CodeEditorToolView(
    files: List<WorkspaceFileEntity>,
    selectedId: Long?,
    onSelectFile: (Long?) -> Unit,
    onSaveFile: (String, String, String) -> Unit,
    onDeleteFile: (Long) -> Unit,
    onAskAiToBuild: (String) -> Unit
) {
    val context = LocalContext.current
    val activeFile = files.firstOrNull { it.id == selectedId } ?: files.firstOrNull()

    var fileName by remember(activeFile?.id) { mutableStateOf(activeFile?.fileName ?: "pandu_site.html") }
    var language by remember(activeFile?.id) { mutableStateOf(activeFile?.language ?: "html") }
    var codeText by remember(activeFile?.id) {
        mutableStateOf(
            activeFile?.content ?: """
                <!DOCTYPE html>
                <html>
                <body style="font-family:sans-serif;background:#3DA9FC;color:#fff;padding:24px;">
                  <h1>Namaste Bhai!</h1>
                  <p>Pandu Code Studio ready hai.</p>
                </body>
                </html>
            """.trimIndent()
        )
    }
    var showPreview by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Saved files strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = activeFile == null,
                onClick = {
                    onSelectFile(null)
                    fileName = "new_code_${System.currentTimeMillis() % 100}.html"
                    language = "html"
                    codeText = "<h1>Hello Bhai</h1>"
                },
                label = { Text("+ New File") }
            )
            files.forEach { file ->
                FilterChip(
                    selected = activeFile?.id == file.id,
                    onClick = { onSelectFile(file.id) },
                    label = { Text(file.fileName) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text("File Name") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = showPreview,
                onClick = { showPreview = !showPreview },
                label = { Text(if (showPreview) "Edit Code" else "Live Preview") }
            )
        }

        if (showPreview) {
            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            loadDataWithBaseURL(null, codeText, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL(null, codeText, "text/html", "UTF-8", null)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            OutlinedTextField(
                value = codeText,
                onValueChange = { codeText = it },
                textStyle = TextStyle(fontFamily = MonoCodeFont, fontSize = 12.sp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val inferredLang = if (fileName.endsWith(".py")) "python" else if (fileName.endsWith(".html")) "html" else language
                    onSaveFile(fileName, inferredLang, codeText)
                    Toast.makeText(context, "Saved $fileName!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Save File")
            }
            OutlinedButton(
                onClick = {
                    onAskAiToBuild("Mere liye ek mast interactive Minecraft-themed HTML website bana de")
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("AI Website Banao")
            }
            if (activeFile != null) {
                IconButton(onClick = { onDeleteFile(activeFile.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete File")
                }
            }
        }
    }
}

@Composable
fun NotesMemoryToolView(
    facts: List<MemoryFactEntity>,
    onAddMemory: (String, String) -> Unit,
    onDeleteMemory: (Long) -> Unit
) {
    var noteInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Naya Note ya Memory Save Karo", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Kuch yaad rakhna hai? Yaha likho...") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (noteInput.isNotBlank()) {
                            onAddMemory("user_note", noteInput.trim())
                            noteInput = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Memory Me Save Karo")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(facts, key = { it.id }) { fact ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${fact.factKey} • ${fact.dateLabel}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            Text(fact.factValue, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = { onDeleteMemory(fact.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Memory")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlarmReminderToolView(
    reminders: List<ReminderEntity>,
    onAddReminder: (String, String) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit
) {
    val context = LocalContext.current
    var hour by remember { mutableIntStateOf(7) }
    var minute by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Alarm / Reminder Lagao", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Reminder Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { hour = (hour + 1) % 24 }) {
                        Text("Hour: ${hour.toString().padStart(2, '0')}")
                    }
                    OutlinedButton(onClick = { minute = (minute + 5) % 60 }) {
                        Text("Min: ${minute.toString().padStart(2, '0')}")
                    }
                    Button(
                        onClick = {
                            val lbl = title.ifBlank { "Pandu Reminder" }
                            val t = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
                            onAddReminder(lbl, t)
                            val msg = PhoneAutomation.setAlarm(context, hour, minute, lbl)
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            title = ""
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Set Alarm")
                    }
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(reminders, key = { it.id }) { rem ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = rem.isDone, onCheckedChange = { onToggleReminder(rem) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rem.title, fontWeight = FontWeight.SemiBold)
                            Text(rem.timeLabel, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeleteReminder(rem.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Reminder")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun YtShortScriptToolView(
    onGenerateScript: (String) -> Unit,
    files: List<WorkspaceFileEntity>
) {
    var topic by remember { mutableStateOf("") }
    val latestScript = files.firstOrNull { it.language == "script" || it.fileName.contains("short") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Viral YouTube Short Script Generator", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic likho (e.g., AI Tools, Minecraft Facts, Tech)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val prompt = "Mere liye YouTube Short script banao topic: ${topic.ifBlank { "Amazing AI Tech" }}. Hinglish me Hook, Body, CTA, aur Hashtags do."
                        onGenerateScript(prompt)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Script Banao Bhai!")
                }
            }
        }

        if (latestScript != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(latestScript.fileName, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Text(latestScript.content, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun KaliTermuxToolView() {
    val context = LocalContext.current
    var customCmd by remember { mutableStateOf("pkg update && pkg upgrade -y") }

    val presets = listOf(
        "System Info" to "uname -a && whoami && uptime",
        "Update Termux" to "pkg update && pkg upgrade -y",
        "Install Python & Git" to "pkg install python git -y",
        "Check Network IP" to "ip addr show || ifconfig",
        "List Workspace" to "ls -la && pwd"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kali / Termux Command Launcher", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = customCmd,
                    onValueChange = { customCmd = it },
                    textStyle = TextStyle(fontFamily = MonoCodeFont, fontSize = 13.sp),
                    label = { Text("Command") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val msg = PhoneAutomation.openTermuxCommand(context, customCmd)
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Copy & Open Termux")
                }
            }
        }

        presets.forEach { (title, cmd) ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { customCmd = cmd }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(title, fontWeight = FontWeight.Bold)
                    Text(cmd, fontFamily = MonoCodeFont, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun PhotoEditorToolView() {
    val context = LocalContext.current
    var originalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var editedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedPreset by remember { mutableStateOf(PhotoFilterPreset.ORIGINAL) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bmp = BitmapFactory.decodeStream(stream)
                if (bmp != null) {
                    val maxDim = 900
                    val scale = (maxDim.toFloat() / maxOf(bmp.width, bmp.height)).coerceAtMost(1f)
                    val resized = Bitmap.createScaledBitmap(
                        bmp,
                        (bmp.width * scale).toInt().coerceAtLeast(1),
                        (bmp.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                    originalBitmap = resized
                    editedBitmap = resized
                }
            }
        }
    }

    LaunchedEffect(originalBitmap, selectedPreset, brightness, contrast) {
        val src = originalBitmap
        if (src != null) {
            editedBitmap = PhoneAutomation.applyPhotoFilter(src, selectedPreset, brightness, contrast)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (originalBitmap == null) "Gallery se Photo Chuno" else "Dusra Photo Chuno")
        }

        val preview = editedBitmap
        if (preview != null) {
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = "Edited Photo Preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(12.dp))
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PhotoFilterPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = { selectedPreset = preset },
                        label = { Text(preset.label) }
                    )
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Brightness: ${brightness.toInt()}", fontSize = 12.sp)
                    Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -80f..80f)
                    Text("Contrast: ${String.format("%.2f", contrast)}", fontSize = 12.sp)
                    Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.5f..1.8f)
                }
            }

            Button(
                onClick = {
                    val savedUri = PhoneAutomation.saveBitmapToGallery(context, preview)
                    val msg = if (savedUri != null) "Photo Gallery me save ho gaya bhai!" else "Save error!"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Gallery Me Save Karo")
            }
        }
    }
}
