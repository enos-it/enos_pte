package com.enos.enospte.ui.login

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.enos.enospte.R
import com.enos.enospte.data.datastore.UserPrefsStorage
import com.enos.enospte.data.network.ReadingApiService
import com.enos.enospte.data.repository.AuthException
import com.enos.enospte.data.repository.AuthRepository
import com.enos.enospte.domain.model.UserProfile
import com.enos.enospte.domain.model.UserRole
import com.google.gson.JsonParseException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { UserPrefsStorage(context) }
    var allUsers by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var usersLoading by remember { mutableStateOf(true) }
    var usersError by remember { mutableStateOf<String?>(null) }
    var refreshCount by remember { mutableIntStateOf(0) }

    // ---- Entrance animation (replaces splash) ----
    val scope = rememberCoroutineScope()
    var loginJob by remember { mutableStateOf<Job?>(null) }
    var loggingIn by remember { mutableStateOf(false) }

    fun errorMessage(exception: Exception): String = when (exception) {
        is AuthException -> exception.message ?: "Napaka pri prijavi."
        is IOException -> "Povezava s strežnikom ni uspela. Preveri omrežje in poskusi znova."
        is JsonParseException -> "Strežnik je vrnil neveljavne podatke."
        else -> "Naslov strežnika ali odgovor strežnika ni veljaven."
    }

    LaunchedEffect(refreshCount) {
        usersLoading = true
        usersError = null
        allUsers = emptyList()
        try {
            prefs.removeLegacyPins()
            allUsers = AuthRepository(ReadingApiService.create(prefs.getServerUrl())).getUsers()
        } catch (e: AuthException) {
            usersError = errorMessage(e)
        } catch (e: IOException) {
            usersError = errorMessage(e)
        } catch (e: JsonParseException) {
            usersError = errorMessage(e)
        } catch (e: IllegalArgumentException) {
            usersError = errorMessage(e)
        } finally {
            usersLoading = false
        }
    }
    val bgAlpha = remember { Animatable(0f) }
    val contentAlpha = remember { Animatable(0f) }
    val contentOffsetY = remember { Animatable(16f) } // px-ish, used as translationY

    LaunchedEffect(Unit) {
        // background fades in first, content follows
        scope.launch {
            bgAlpha.animateTo(
                targetValue = 0.58f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        scope.launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 380, delayMillis = 120, easing = FastOutSlowInEasing)
            )
        }
        scope.launch {
            contentOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 420, delayMillis = 120, easing = FastOutSlowInEasing)
            )
        }
    }

    val admins = allUsers.filter { it.role == UserRole.ADMIN }
    val users = allUsers.filter { it.role == UserRole.USER }

    var selected by remember { mutableStateOf<UserProfile?>(null) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    var showPinSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // ----- Admin easter egg: 5 taps in 2.5s, chip visible 3s -----
    var adminArmed by remember { mutableStateOf(false) }
    var tapCount by remember { mutableIntStateOf(0) }
    var firstTapMs by remember { mutableLongStateOf(0L) }
    val windowMs = 2_500L

    fun resetTap() {
        tapCount = 0
        firstTapMs = 0L
    }

    fun registerLogoTap() {
        val now = System.currentTimeMillis()
        if (firstTapMs == 0L || (now - firstTapMs) > windowMs) {
            firstTapMs = now
            tapCount = 1
            return
        }
        tapCount += 1
        if (tapCount >= 5) {
            adminArmed = true
            resetTap()
        }
    }

    LaunchedEffect(adminArmed) {
        if (adminArmed) {
            delay(3_000)
            adminArmed = false
        }
    }

    fun startAdminLogin(admin: UserProfile) {
        pin = ""
        error = null
        selected = admin
        adminArmed = false
    }

    // open sheet when user selected
    LaunchedEffect(selected?.id) {
        pin = ""
        error = null
        showPinSheet = selected != null
    }

    fun tryLoginIfReady() {
        val user = selected ?: return
        if (pin.length == 4 && !loggingIn) {
            val submittedPin = pin
            loggingIn = true
            loginJob = scope.launch {
                try {
                    val authenticated = AuthRepository(
                        ReadingApiService.create(prefs.getServerUrl())
                    ).login(user.id, submittedPin)
                    pin = ""
                    selected = null
                    showPinSheet = false
                    onLoginSuccess(authenticated)
                } catch (e: AuthException) {
                    error = errorMessage(e)
                } catch (e: IOException) {
                    error = errorMessage(e)
                } catch (e: JsonParseException) {
                    error = errorMessage(e)
                } catch (e: IllegalArgumentException) {
                    error = errorMessage(e)
                } finally {
                    pin = ""
                    loggingIn = false
                }
            }
        }
    }

    fun appendDigit(d: Char) {
        if (loggingIn || pin.length >= 4) return
        pin += d
        error = null
        if (pin.length == 4) tryLoginIfReady()
    }

    fun backspace() {
        if (pin.isNotEmpty()) pin = pin.dropLast(1)
        error = null
    }

    fun clearPin() {
        pin = ""
        error = null
    }

    var menuExpanded by remember { mutableStateOf(false) }

    // “glass” dropdown field/menu
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
        disabledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
        focusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
        unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        focusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
    )

    Box(Modifier.fillMaxSize()) {

        // background image (animated alpha)
        Image(
            painter = painterResource(R.drawable.enos_login_bg),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .offset(y = 120.dp),
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter,
            alpha = bgAlpha.value
        )

        // overlay gradient (stays constant)
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .padding(top = 60.dp)
                .graphicsLayer {
                    alpha = contentAlpha.value
                    translationY = contentOffsetY.value
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.enos_logo_icon),
                contentDescription = "ENOS",
                modifier = Modifier
                    .size(124.dp)
                    .clip(CircleShape)
                    .clickable { registerLogoTap() }
            )

            Text(
                text = "ENOS PTE",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            if (adminArmed && admins.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                admins.forEach { admin ->
                    AssistChip(
                        onClick = { startAdminLogin(admin) },
                        label = { Text("Admin prijava: ${admin.displayName}") }
                    )
                }
            }

            Spacer(Modifier.height(34.dp))

            ExposedDropdownMenuBox(
                expanded = menuExpanded,
                onExpandedChange = { menuExpanded = !menuExpanded }
            ) {
                val label = selected?.displayName?.takeIf { selected?.role != UserRole.ADMIN }
                    ?: "Izberi uporabnika"

                OutlinedTextField(
                    value = label,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Uporabnik") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuExpanded) },
                    colors = fieldColors,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .menuAnchor(
                            type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                            enabled = true
                        )
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                    shadowElevation = 14.dp
                ) {
                    users.forEachIndexed { idx, u ->
                        DropdownMenuItem(
                            text = { Text(u.displayName) },
                            onClick = {
                                selected = u
                                menuExpanded = false
                            }
                        )
                        if (idx != users.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                            )
                        }
                    }
                }
            }

            if (usersLoading) {
                Text("Nalaganje uporabnikov...")
            } else if (usersError != null) {
                Text(usersError!!, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { refreshCount++ }) { Text("Poskusi znova") }
            } else if (allUsers.isEmpty()) {
                Text("Ni aktivnih uporabnikov. Obrni se na administratorja.")
                TextButton(onClick = { refreshCount++ }) { Text("Osveži") }
            } else {
                TextButton(onClick = {
                    loginJob?.cancel()
                    selected = null
                    showPinSheet = false
                    refreshCount++
                }) { Text("Osveži seznam uporabnikov") }
            }

            if (selected != null) {
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = {
                        loginJob?.cancel()
                        selected = null
                        showPinSheet = false
                        pin = ""
                        error = null
                    },
                    modifier = Modifier.align(Alignment.End)
                ) { Text("Počisti izbiro") }
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = "ENOS PTE • v0.1 (2026)",
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // PIN bottom sheet
    if (showPinSheet && selected != null) {
        val isAdmin = selected?.role == UserRole.ADMIN

        ModalBottomSheet(
            onDismissRequest = {
                loginJob?.cancel()
                showPinSheet = false
                pin = ""
                error = null
                selected = null
            },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isAdmin) "Admin PIN" else "Vnesi PIN",
                    style = MaterialTheme.typography.titleMedium
                )

                if (!isAdmin) {
                    Spacer(Modifier.height(6.dp))
                    AssistChip(
                        onClick = {},
                        enabled = false,
                        label = { Text(selected?.displayName ?: "") }
                    )
                }

                Spacer(Modifier.height(12.dp))

                val masked = "•".repeat(pin.length).padEnd(4, '—')
                Text(masked, style = MaterialTheme.typography.headlineLarge)

                error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = MaterialTheme.colorScheme.error)
                }

                if (loggingIn) Text("Prijavljanje...")

                Spacer(Modifier.height(12.dp))

                Keypad(
                    onDigit = { appendDigit(it) },
                    onBackspace = { backspace() },
                    onClear = { clearPin() },
                    enabled = !loggingIn
                )

                Spacer(Modifier.height(10.dp))

                TextButton(onClick = {
                    loginJob?.cancel()
                    showPinSheet = false
                    pin = ""
                    error = null
                    selected = null
                }) { Text("Zapri") }
            }
        }
    }
}

@Composable
private fun Keypad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    enabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {

        @Composable
        fun row(vararg keys: String) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                keys.forEach { k ->
                    Button(
                        enabled = enabled,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.0f),
                        onClick = {
                            when (k) {
                                "C" -> onClear()
                                "⌫" -> onBackspace()
                                else -> onDigit(k[0])
                            }
                        }
                    ) {
                        Text(k, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }

        row("1", "2", "3")
        row("4", "5", "6")
        row("7", "8", "9")
        row("C", "0", "⌫")
    }
}