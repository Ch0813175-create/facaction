package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppProject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeminiHelperModal(
    geminiApiKey: String,
    geminiResponse: String?,
    isLoading: Boolean,
    errorMessage: String?,
    selectedProject: AppProject? = null,
    onSaveApiKey: (String) -> Unit,
    onAskGemini: (prompt: String, model: String) -> Unit,
    onClearState: () -> Unit,
    onDismiss: () -> Unit
) {
    var customPrompt by remember { mutableStateOf("") }
    var selectedModel by remember { mutableStateOf("gemini-3.5-flash") }
    var keyInput by remember(geminiApiKey) { mutableStateOf(geminiApiKey) }
    var isKeyEditing by remember { mutableStateOf(geminiApiKey.isBlank()) }
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Gemini AI Helper",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Build Diagnostics & Code Assistant",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // API Key Config Section
                if (isKeyEditing || geminiApiKey.isBlank()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Enter Gemini API Key to enable AI Diagnostics:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = keyInput,
                                    onValueChange = { keyInput = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("AIzaSy...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Button(
                                    onClick = {
                                        onSaveApiKey(keyInput)
                                        isKeyEditing = false
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Save Key")
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Model Selection Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Model:", style = MaterialTheme.typography.labelMedium)
                    FilterChip(
                        selected = selectedModel == "gemini-3.5-flash",
                        onClick = { selectedModel = "gemini-3.5-flash" },
                        label = { Text("gemini-3.5-flash") }
                    )
                    FilterChip(
                        selected = selectedModel == "gemini-3.1-pro-preview",
                        onClick = { selectedModel = "gemini-3.1-pro-preview" },
                        label = { Text("gemini-3.1-pro") }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Response & Conversation Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        .padding(14.dp)
                ) {
                    val scrollState = rememberScrollState()

                    if (isLoading) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Gemini is analyzing build code...", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else if (errorMessage != null) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        }
                    } else if (!geminiResponse.isNullOrBlank()) {
                        Column(modifier = Modifier.verticalScroll(scrollState)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🤖 Gemini Diagnostic Insight",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Gemini Response", geminiResponse)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Copied response to clipboard!", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Response", modifier = Modifier.size(18.dp))
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Text(
                                text = geminiResponse,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 20.sp
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Ask Gemini AI to analyze logs, fix Gradle errors, or refactor Kotlin code.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Preset Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedProject != null && !selectedProject.errorMessage.isNullOrBlank()) {
                        AssistChip(
                            onClick = {
                                val log = selectedProject.errorMessage ?: ""
                                customPrompt = "Analyze this Android build failure for ${selectedProject.appName}:\n$log"
                                onAskGemini(customPrompt, selectedModel)
                            },
                            label = { Text("🔍 Diagnose Build Log", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        )
                    }
                    AssistChip(
                        onClick = {
                            customPrompt = "Explain how to fix Android Gradle Plugin version mismatch and AGP 8 namespace requirements."
                            onAskGemini(customPrompt, selectedModel)
                        },
                        label = { Text("🛠️ AGP Fixes", fontSize = 11.sp) }
                    )
                    AssistChip(
                        onClick = {
                            customPrompt = "How do I configure Android release APK signing or assembleRelease in GitHub Actions?"
                            onAskGemini(customPrompt, selectedModel)
                        },
                        label = { Text("🚀 Release Signing", fontSize = 11.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Input Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customPrompt,
                        onValueChange = { customPrompt = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Ask Gemini a build or code question...") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp)
                    )

                    IconButton(
                        onClick = {
                            if (customPrompt.isNotBlank()) {
                                onAskGemini(customPrompt, selectedModel)
                            }
                        },
                        enabled = !isLoading && customPrompt.isNotBlank() && geminiApiKey.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                color = if (customPrompt.isNotBlank() && geminiApiKey.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send",
                            tint = if (customPrompt.isNotBlank() && geminiApiKey.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
