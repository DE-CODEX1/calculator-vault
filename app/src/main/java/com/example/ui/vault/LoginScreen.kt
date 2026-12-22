package com.example.ui.vault

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.CloudVaultNote
import com.example.data.UserAccountProfile
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutFromCloud
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteSurfaceVariant
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanBright
import com.example.ui.theme.VaultCyanContainer
import com.example.ui.theme.VaultError
import com.example.ui.theme.VaultSuccess
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import com.google.firebase.auth.FirebaseUser

/**
 * Account sign-in and optional Cloud Sync screen powered by real Firebase Auth
 * with Google Sign-In via Jetpack Credential Manager.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    currentUser: FirebaseUser?,
    accountProfile: UserAccountProfile?,
    cloudNotes: List<CloudVaultNote>,
    localNotesCount: Int,
    isDecoyMode: Boolean,
    onSuppressAutoLock: (Boolean) -> Unit,
    onLoginSuccess: () -> Unit,
    onBackupNotes: (onDone: (String) -> Unit) -> Unit,
    onRestoreNotes: (onDone: (String) -> Unit) -> Unit,
    onSignOutComplete: () -> Unit,
    onSkip: () -> Unit = {},
    allowSkip: Boolean = true
) {
    BackHandler(enabled = allowSkip) { onSkip() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isSyncing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = ObsidianBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBackground,
                    titleContentColor = VaultTextPrimary
                ),
                navigationIcon = {
                    if (allowSkip) {
                        IconButton(
                            onClick = onSkip,
                            modifier = Modifier.testTag("login_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = VaultCyanBright
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = if (currentUser == null) "Account & Backup" else "Cloud Account",
                        style = MaterialTheme.typography.titleLarge,
                        color = VaultTextPrimary
                    )
                },
                actions = {
                    if (currentUser == null && allowSkip) {
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("login_top_skip_button")
                        ) {
                            Text(
                                text = "Skip",
                                style = MaterialTheme.typography.labelLarge,
                                color = VaultTextSecondary
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBackground,
                            CharcoalSurface.copy(alpha = 0.55f),
                            ObsidianBackground
                        )
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            if (currentUser == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.height(4.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(CharcoalSurface)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo),
                                contentDescription = stringResource(R.string.logo_content_description),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = "Welcome Back",
                            style = MaterialTheme.typography.headlineMedium,
                            color = VaultTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Sign in with Google to back up your vault notes privately and sync across your devices.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VaultTextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Surface(
                            color = CharcoalSurface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.VerifiedUser,
                                        contentDescription = null,
                                        tint = VaultCyanBright,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "Private Per-User Cloud Storage",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = VaultTextPrimary
                                    )
                                }
                                Text(
                                    text = "Only your own Google account can read or update your cloud note backups. Photos, videos, and audio stay on your device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VaultTextSecondary
                                )
                                Text(
                                    text = "Google Sign-In is enabled for this app. To add Email/Password Auth, enable it in the Firebase Console.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VaultTextSecondary.copy(alpha = 0.8f)
                                )
                            }
                        }

                        errorMessage?.let { msg ->
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = VaultError,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isLoading) return@OutlinedButton
                                errorMessage = null
                                statusMessage = null
                                isLoading = true
                                onSuppressAutoLock(true)
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        onSuppressAutoLock(false)
                                        isLoading = false
                                        onLoginSuccess()
                                    },
                                    onAuthError = { msg ->
                                        onSuppressAutoLock(false)
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        onSuppressAutoLock(false)
                                        isLoading = false
                                    }
                                )
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VaultTextPrimary.copy(alpha = 0.85f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = VaultTextPrimary,
                                contentColor = ObsidianBackground,
                                disabledContainerColor = VaultTextPrimary.copy(alpha = 0.65f),
                                disabledContentColor = ObsidianBackground
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = ObsidianBackground,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Surface(
                                    color = ObsidianBackground.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "G",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ObsidianBackground
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Continue with Google (Gmail)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ObsidianBackground
                                )
                            }
                        }

                        if (allowSkip) {
                            OutlinedButton(
                                onClick = onSkip,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("login_skip_button")
                            ) {
                                Text(
                                    text = "Continue Without Account",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VaultCyanBright
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(CharcoalSurface)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo),
                            contentDescription = stringResource(R.string.logo_content_description),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    val displayName = currentUser.displayName?.takeIf { it.isNotBlank() }
                        ?: accountProfile?.displayName?.takeIf { it.isNotBlank() }
                        ?: "CalcVault User"
                    val email = currentUser.email.orEmpty()

                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = VaultTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    if (email.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VaultCyanBright,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Surface(
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SyncStatBox(
                                    label = "Local Notes",
                                    value = if (isDecoyMode) "0" else localNotesCount.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                                SyncStatBox(
                                    label = "Cloud Notes",
                                    value = if (isDecoyMode) "0" else cloudNotes.size.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HorizontalDivider(color = HairlineOutline)

                            Button(
                                onClick = {
                                    if (isSyncing || isDecoyMode) return@Button
                                    isSyncing = true
                                    errorMessage = null
                                    statusMessage = null
                                    onBackupNotes { message ->
                                        isSyncing = false
                                        statusMessage = message
                                    }
                                },
                                enabled = !isSyncing && !isDecoyMode,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VaultCyan,
                                    contentColor = ObsidianBackground
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("cloud_backup_notes_button")
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        color = ObsidianBackground,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudUpload,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Back Up Notes to Cloud")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    if (isSyncing || isDecoyMode) return@OutlinedButton
                                    isSyncing = true
                                    errorMessage = null
                                    statusMessage = null
                                    onRestoreNotes { message ->
                                        isSyncing = false
                                        statusMessage = message
                                    }
                                },
                                enabled = !isSyncing && !isDecoyMode && cloudNotes.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("cloud_restore_notes_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDownload,
                                    contentDescription = null,
                                    tint = VaultCyanBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Restore Cloud Notes",
                                    color = VaultCyanBright
                                )
                            }

                            if (isDecoyMode) {
                                Text(
                                    text = "Cloud sync is disabled while in decoy mode.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VaultTextSecondary
                                )
                            }
                        }
                    }

                    statusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultSuccess,
                            textAlign = TextAlign.Center
                        )
                    }

                    errorMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultError,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedButton(
                        onClick = {
                            signOutFromCloud(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = {
                                    statusMessage = null
                                    errorMessage = null
                                    onSignOutComplete()
                                }
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, VaultError.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("cloud_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            tint = VaultError,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out", color = VaultError)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("login_done_button")
                    ) {
                        Text(
                            text = "Back to Vault",
                            style = MaterialTheme.typography.labelLarge,
                            color = VaultTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = GraphiteSurfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = VaultCyanBright
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = VaultTextSecondary
            )
        }
    }
}
