package com.lexcore.android.ui.screens.documents

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lexcore.android.ui.components.EmptyState
import com.lexcore.android.ui.theme.LexCoreColors
import com.lexcore.domain.model.Document

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(
    caseId: String,
    onBack: () -> Unit
) {
    // Documents ViewModel - loads from DocumentRepository
    var documents by remember { mutableStateOf<List<Document>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Documents", fontWeight = FontWeight.SemiBold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { /* open file picker */ }) {
                        Icon(Icons.Filled.Upload, "Upload", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = LexCoreColors.Navy900)
            )
        },
        containerColor = LexCoreColors.Gray50
    ) { padding ->
        if (documents.isEmpty() && !isLoading) {
            EmptyState(
                icon = Icons.Outlined.FolderOff,
                title = "No documents",
                subtitle = "Upload documents related to this case",
                action = {
                    Button(
                        onClick = { /* open file picker */ },
                        colors = ButtonDefaults.buttonColors(containerColor = LexCoreColors.Navy800)
                    ) {
                        Icon(Icons.Filled.Upload, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Upload Document")
                    }
                }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top   = padding.calculateTopPadding() + 12.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(documents, key = { it.id }) { doc ->
                    DocumentCard(document = doc)
                }
            }
        }
    }
}

@Composable
fun DocumentCard(document: Document) {
    val ext = document.name.substringAfterLast('.', "").uppercase()
    val (iconTint, iconBg) = when (ext) {
        "PDF"  -> LexCoreColors.Error     to LexCoreColors.ErrorBg
        "DOCX", "DOC" -> LexCoreColors.Navy800  to LexCoreColors.Navy100
        "XLSX", "XLS" -> LexCoreColors.Success   to LexCoreColors.SuccessBg
        else          -> LexCoreColors.Gray700   to LexCoreColors.Gray100
    }

    Card(
        shape   = RoundedCornerShape(12.dp),
        colors  = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = iconBg, shape = RoundedCornerShape(8.dp)) {
                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Description, null, Modifier.size(22.dp), tint = iconTint)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(document.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("v${document.version} · ${formatBytes(document.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = LexCoreColors.Gray500)
                if (document.legalHold) {
                    Spacer(Modifier.height(4.dp))
                    Surface(color = LexCoreColors.WarningBg, shape = RoundedCornerShape(6.dp)) {
                        Row(Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, null, Modifier.size(9.dp), tint = LexCoreColors.Warning)
                            Spacer(Modifier.width(3.dp))
                            Text("Legal Hold", style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Warning)
                        }
                    }
                }
            }
            IconButton(onClick = { /* download */ }) {
                Icon(Icons.Filled.Download, "Download", tint = LexCoreColors.Navy600)
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024       -> "$bytes B"
    bytes < 1048576    -> "${bytes / 1024} KB"
    bytes < 1073741824 -> "${"%.1f".format(bytes / 1048576.0)} MB"
    else               -> "${"%.1f".format(bytes / 1073741824.0)} GB"
}
