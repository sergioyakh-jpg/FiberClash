package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.audio.SoundEngine
import com.example.audio.SoundId
import com.example.model.AppLanguage
import com.example.model.BrigadierId
import com.example.model.L10n
import com.example.ui.art.PlayerHeroAvatar
import com.example.ui.components.CartoonText
import com.example.ui.components.DiamondPatternBackground
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyStyle
import com.example.ui.theme.BlueBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GreenBright
import com.example.ui.theme.RedBright
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun GoogleAuthScreen(
    soundEngine: SoundEngine,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var silentAttempted by remember { mutableStateOf(false) }

    suspend fun handleGoogleCredentialSignIn(silentOnly: Boolean) {
        val webClientId = runCatching {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.getString(resId) else ""
        }.getOrDefault("")
        if (webClientId.isBlank()) {
            if (!silentOnly) {
                errorMessage = L10n.t(
                    language,
                    "Ошибка конфигурации Google OAuth (отсутствует default_web_client_id).",
                    "Errore configurazione Google OAuth (manca default_web_client_id)."
                )
            }
            return
        }

        loading = true
        if (!silentOnly) errorMessage = null
        try {
            val request = if (silentOnly) {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(true)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(true)
                    .build()
                GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
            } else {
                val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
                GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
            }

            val response = credentialManager.getCredential(context, request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                Firebase.auth.signInWithCredential(firebaseCred).await()
                soundEngine.play(SoundId.HERO_UNLOCK)
            } else if (!silentOnly) {
                errorMessage = L10n.t(
                    language,
                    "Получен неподдерживаемый тип учетных данных.",
                    "Tipo di credenziale non supportato."
                )
            }
        } catch (e: GetCredentialCancellationException) {
            if (!silentOnly) {
                errorMessage = L10n.t(language, "Вход отменен пользователем.", "Accesso annullato.")
            }
        } catch (e: NoCredentialException) {
            if (!silentOnly) {
                errorMessage = L10n.t(
                    language,
                    "На устройстве не найден Google-аккаунт. Добавьте аккаунт в настройках Android.",
                    "Nessun account Google trovato sul dispositivo."
                )
            }
        } catch (e: Exception) {
            Log.e("GoogleAuthScreen", "Google sign-in failed", e)
            if (!silentOnly) {
                errorMessage = L10n.t(
                    language,
                    "Ошибка Google входа: ${e.localizedMessage ?: "попробуйте снова"}",
                    "Errore accesso Google: ${e.localizedMessage ?: "riprova"}"
                )
            }
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        if (!silentAttempted && Firebase.auth.currentUser == null) {
            silentAttempted = true
            handleGoogleCredentialSignIn(silentOnly = true)
        }
    }

    DiamondPatternBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Language selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                LanguageSwitchPill(language = language, onSelect = {
                    soundEngine.play(SoundId.UI_CLICK)
                    onLanguageChange(it)
                })
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF282068), Color(0xFF131538))),
                        RoundedCornerShape(24.dp)
                    )
                    .border(3.dp, GoldBright, RoundedCornerShape(24.dp))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1D4ED8))
                        .border(3.dp, GoldBright, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(54.dp)
                    )
                }

                CartoonText(
                    text = L10n.t(language, "Авторизация Google", "Accesso Google"),
                    fontSize = 23.sp,
                    color = GoldBright,
                    strokeWidthPx = 5f,
                    textAlign = TextAlign.Center
                )

                CartoonText(
                    text = L10n.t(
                        language,
                        "Без пропуска Google даже на объект Sirti не пустят. Вход сохранит уровень, друзей по LAN/сети и кооп-рейды!",
                        "Senza badge Google non entri neanche in tombino Sirti. Salva livello, amici LAN/online e missioni co-op!"
                    ),
                    fontSize = 13.sp,
                    color = Color(0xFFE2E8F0),
                    maxLines = 4,
                    textAlign = TextAlign.Center,
                    strokeWidthPx = 2.5f
                )

                if (errorMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x44DC2626), RoundedCornerShape(12.dp))
                            .border(1.5.dp, RedBright, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = RedBright, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(errorMessage.orEmpty(), color = Color.White, fontSize = 12.sp)
                    }
                }

                if (loading) {
                    CircularProgressIndicator(color = GoldBright, modifier = Modifier.size(40.dp))
                } else {
                    GlossyButton(
                        text = L10n.t(language, "Войти через Google", "Accedi con Google"),
                        onClick = {
                            soundEngine.play(SoundId.UI_CLICK)
                            scope.launch { handleGoogleCredentialSignIn(silentOnly = false) }
                        },
                        style = GlossyStyle.BLUE,
                        fontSize = 17.sp,
                        height = 56.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("google_signin_button")
                    )
                }
            }

            CartoonText(
                text = L10n.darkHumorTip(language, 2),
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                maxLines = 2,
                textAlign = TextAlign.Center,
                strokeWidthPx = 2f
            )
        }
    }
}

@Composable
fun HeroSetupScreen(
    initialName: String,
    initialPhotoUri: String,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onCompleteSetup: (heroName: String, photoPath: String, language: AppLanguage) -> Unit,
    onUiClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var heroName by remember(initialName) {
        mutableStateOf(initialName.ifBlank { "" })
    }
    var photoPath by remember(initialPhotoUri) { mutableStateOf(initialPhotoUri) }
    var nameError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = copyPickerImageToInternalStorage(context, uri)
                if (savedPath != null) {
                    photoPath = savedPath
                }
            }
        }
    }

    DiamondPatternBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CartoonText(
                    text = L10n.t(language, "Личное дело стажера", "Scheda Tirocinante"),
                    fontSize = 19.sp,
                    color = GoldBright,
                    strokeWidthPx = 4.5f
                )
                LanguageSwitchPill(language = language, onSelect = {
                    onUiClick()
                    onLanguageChange(it)
                })
            }

            // Photo Picker Preview Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A214D), RoundedCornerShape(20.dp))
                    .border(2.5.dp, Color(0xFF0A0D1C), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(126.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0F172A))
                        .border(3.5.dp, GoldBright, RoundedCornerShape(22.dp))
                        .clickable {
                            onUiClick()
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("pick_hero_photo_button"),
                    contentAlignment = Alignment.Center
                ) {
                    PlayerHeroAvatar(
                        photoUri = photoPath,
                        fallbackBrigadier = BrigadierId.NIKO,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(34.dp)
                            .background(BlueBright, CircleShape)
                            .border(2.dp, Color(0xFF0A0D1C), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }

                CartoonText(
                    text = L10n.t(
                        language,
                        "Нажмите на портрет, чтобы выбрать фото героя",
                        "Tocca il ritratto per caricare la foto dell'eroe"
                    ),
                    fontSize = 12.sp,
                    color = BlueBright,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    strokeWidthPx = 2.5f
                )

                OutlinedTextField(
                    value = heroName,
                    onValueChange = {
                        heroName = it.take(22)
                        nameError = null
                    },
                    label = {
                        Text(
                            L10n.t(language, "Позывной / Имя героя", "Nome in codice / Eroe"),
                            color = Color(0xFF93C5FD)
                        )
                    },
                    placeholder = {
                        Text(
                            L10n.t(language, "Например: Niko_FTTH", "Esempio: Marco_FTTH"),
                            color = Color(0xFF64748B)
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF0F172A),
                        unfocusedContainerColor = Color(0xFF0F172A),
                        focusedBorderColor = GoldBright,
                        unfocusedBorderColor = Color(0xFF475569)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_name_input")
                )

                if (nameError != null) {
                    CartoonText(nameError.orEmpty(), fontSize = 12.sp, color = RedBright, strokeWidthPx = 3f)
                }
            }

            // Dark Humor Briefing Banner
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF28183A), RoundedCornerShape(16.dp))
                    .border(2.dp, Color(0xFF7C3AED), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CartoonText(
                    text = L10n.t(language, "Инструктаж по ТБ (1-й уровень)", "Briefing Sicurezza (Livello 1)"),
                    fontSize = 14.sp,
                    color = GoldBright,
                    strokeWidthPx = 3.5f
                )
                CartoonText(
                    text = L10n.darkHumorTip(language, 5),
                    fontSize = 12.sp,
                    color = Color(0xFFE2E8F0),
                    maxLines = 3,
                    strokeWidthPx = 2f
                )
                CartoonText(
                    text = L10n.t(
                        language,
                        "Стартовые ресурсы: 1 ур., 0 €, 0 ◆. Пройдите учебный бой и откройте других героев из кейсов!",
                        "Risorse iniziali: Liv. 1, 0 €, 0 ◆. Completa il tutorial e sblocca gli altri eroi dalle casse!"
                    ),
                    fontSize = 11.sp,
                    color = GreenBright,
                    maxLines = 3,
                    strokeWidthPx = 2f
                )
            }

            Spacer(Modifier.height(6.dp))

            GlossyButton(
                text = L10n.t(language, "Начать обучение", "Inizia Addestramento"),
                onClick = {
                    val trimmed = heroName.trim()
                    if (trimmed.length < 2) {
                        nameError = L10n.t(
                            language,
                            "Введите имя героя (минимум 2 символа)",
                            "Inserisci un nome (minimo 2 caratteri)"
                        )
                    } else {
                        onUiClick()
                        onCompleteSetup(trimmed, photoPath, language)
                    }
                },
                style = GlossyStyle.YELLOW,
                fontSize = 19.sp,
                height = 58.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("complete_onboarding_button")
            )
        }
    }
}

@Composable
fun LanguageSwitchPill(
    language: AppLanguage,
    onSelect: (AppLanguage) -> Unit
) {
    Row(
        modifier = Modifier
            .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
            .border(1.5.dp, Color(0xFF475569), RoundedCornerShape(12.dp))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Language,
            contentDescription = null,
            tint = BlueBright,
            modifier = Modifier
                .padding(start = 4.dp)
                .size(16.dp)
        )
        AppLanguage.entries.forEach { lang ->
            val selected = lang == language
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) GoldBright else Color.Transparent)
                    .clickable { onSelect(lang) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                CartoonText(
                    text = lang.code,
                    fontSize = 11.sp,
                    color = if (selected) Color(0xFF0A0D1C) else Color.White,
                    outlineColor = if (selected) Color.White else Color(0xFF0A0D1C),
                    strokeWidthPx = 2f
                )
            }
        }
    }
}

private suspend fun copyPickerImageToInternalStorage(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val outFile = File(context.filesDir, "hero_avatar_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            outFile.absolutePath
        }.getOrNull()
    }
