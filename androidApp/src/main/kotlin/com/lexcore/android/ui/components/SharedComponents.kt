package com.lexcore.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lexcore.android.ui.theme.LexCoreColors
import com.lexcore.domain.model.CasePriority
import com.lexcore.domain.model.CaseStage

@Composable
fun StageBadge(stage: CaseStage) {
    val (bg, text) = when (stage) {
        CaseStage.INTAKE    -> LexCoreColors.Gray200    to LexCoreColors.Gray700
        CaseStage.ACTIVE    -> LexCoreColors.Navy100    to LexCoreColors.Navy800
        CaseStage.DISCOVERY -> LexCoreColors.WarningBg  to LexCoreColors.Warning
        CaseStage.HEARING   -> Color(0xFFEDE9FE)        to Color(0xFF5B21B6)
        CaseStage.JUDGMENT  -> LexCoreColors.Gold50     to LexCoreColors.Gold600
        CaseStage.CLOSED    -> LexCoreColors.SuccessBg  to LexCoreColors.Success
    }
    Surface(
        color = bg, shape = RoundedCornerShape(12.dp),
        modifier = Modifier.padding(0.dp)
    ) {
        Text(
            text = stage.name,
            color = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun PriorityDot(priority: CasePriority, modifier: Modifier = Modifier) {
    val color = when (priority) {
        CasePriority.LOW    -> LexCoreColors.Gray500
        CasePriority.MEDIUM -> LexCoreColors.Navy500
        CasePriority.HIGH   -> LexCoreColors.Warning
        CasePriority.URGENT -> LexCoreColors.Error
    }
    Box(modifier.size(8.dp).clip(CircleShape).background(color))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LexCoreTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = LexCoreColors.Navy900,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = Color.White
        )
    )
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String, action: @Composable (() -> Unit)? = null) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) { Spacer(Modifier.height(20.dp)); action() }
    }
}

@Composable
fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = LexCoreColors.Navy800)
    }
}
