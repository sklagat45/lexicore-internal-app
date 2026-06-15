package com.lexcore.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.lexcore.android.ui.navigation.LexCoreNavGraph
import com.lexcore.android.ui.theme.LexCoreColors
import com.lexcore.domain.model.*
import com.lexcore.presentation.viewmodel.*
import org.koin.compose.koinInject

// ─── Root App shell ───────────────────────────────────────────────────────────

@Composable
fun LexCoreApp() {
    val authVm: AuthViewModel = koinInject()
    val authState by authVm.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    LexCoreNavGraph(
        navController   = navController,
        isAuthenticated = authState.isAuthenticated
    )
}
