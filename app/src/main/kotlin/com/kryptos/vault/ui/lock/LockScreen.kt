package com.kryptos.vault.ui.lock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fmz.kryptos.R
import com.kryptos.vault.KryptosApp
import com.kryptos.vault.security.AuthManager
import com.kryptos.vault.security.BiometricAuth
import com.kryptos.vault.ui.findFragmentActivity
import com.kryptos.vault.ui.theme.BrandGold
import com.kryptos.vault.ui.theme.BrandGoldInk
import com.kryptos.vault.ui.theme.ErrorDark
import com.kryptos.vault.ui.theme.Obsidian800
import com.kryptos.vault.ui.theme.Obsidian850
import com.kryptos.vault.ui.theme.Obsidian950
import com.kryptos.vault.ui.theme.Slate900
import kotlinx.coroutines.launch

@Composable
fun LockScreen(onUnlocked: () -> Unit) {
    val ctx = LocalContext.current
    val activity = remember(ctx) { ctx.findFragmentActivity() }
    val auth = remember { (ctx.applicationContext as KryptosApp).authManager }
    val scope = rememberCoroutineScope()

    var attempts by remember { mutableStateOf(0) }
    var account by remember { mutableStateOf<AuthManager.Account?>(auth.currentAccount) }
    var signingIn by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }

    val shakeAnim = remember { Animatable(0f) }

    fun authenticate() {
        activity?.let {
            BiometricAuth.prompt(
                activity = it,
                title = "Unlock Kryptos",
                subtitle = "Authenticate to access your vault",
                onSuccess = onUnlocked,
                onFailure = {
                    attempts++
                    scope.launch {
                        repeat(3) {
                            shakeAnim.animateTo(18f, animationSpec = tween(45))
                            shakeAnim.animateTo(-18f, animationSpec = tween(45))
                        }
                        shakeAnim.animateTo(0f, animationSpec = tween(45))
                    }
                },
            )
        }
    }

    fun signIn() {
        scope.launch {
            signingIn = true
            signInError = null
            auth.signIn(ctx)
                .onSuccess { account = it }
                .onFailure { signInError = it.localizedMessage ?: "Sign-in failed" }
            signingIn = false
        }
    }

    LaunchedEffect(Unit) {
        if (account != null) authenticate()
    }

    LockScreenContent(
        account = account,
        attempts = attempts,
        signingIn = signingIn,
        signInError = signInError,
        shakeOffset = shakeAnim.value,
        onAuthenticate = ::authenticate,
        onSignIn = ::signIn,
    )
}

@Composable
internal fun LockScreenContent(
    account: AuthManager.Account?,
    attempts: Int,
    signingIn: Boolean,
    signInError: String?,
    shakeOffset: Float,
    onAuthenticate: () -> Unit,
    onSignIn: () -> Unit,
) {
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(Obsidian950, Color(0xFF101522), Obsidian950),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush),
    ) {
        // Subtle ambient champagne-gold vault glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BrandGold.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.30f),
                    radius = size.width * 0.72f,
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.5f, size.height * 0.30f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top zero-knowledge pill
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = BrandGold,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "ZERO-KNOWLEDGE VAULT",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        letterSpacing = 1.2.sp,
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Animated Vault Emblem
            VaultPulseEmblem(shakeOffset = shakeOffset)

            Spacer(Modifier.height(20.dp))

            Text(
                text = "Kryptos",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Your private identity & card vault",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.64f),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(32.dp))

            if (account != null) {
                AccountGlassPill(account = account)
            } else {
                TrustHighlights()
            }

            Spacer(Modifier.weight(1.2f))

            // Primary Action Area
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (account == null) {
                    Button(
                        onClick = onSignIn,
                        enabled = !signingIn,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Slate900,
                            disabledContainerColor = Color.White.copy(alpha = 0.7f),
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    ) {
                        if (signingIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Slate900,
                            )
                        } else {
                            GoogleIcon(Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (signingIn) "Signing in…" else "Continue with Google",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    signInError?.let {
                        Text(
                            text = it,
                            color = ErrorDark,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }

                    Text(
                        text = "Encrypted with AES-256 on your device. Keys never leave your hardware keystore unencrypted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.45f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                } else {
                    Button(
                        onClick = onAuthenticate,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandGold,
                            contentColor = BrandGoldInk,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (attempts == 0) "Unlock Vault" else "Try Biometrics Again",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Text(
                        text = if (attempts == 0) {
                            "Protected by device biometrics"
                        } else {
                            "Authentication wasn't recognized. Tap above to retry."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (attempts == 0) Color.White.copy(alpha = 0.48f) else ErrorDark,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultPulseEmblem(shakeOffset: Float) {
    val transition = rememberInfiniteTransition(label = "VaultPulse")
    val wave1 by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "Wave1",
    )
    val alpha1 by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "Alpha1",
    )
    val wave2 by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, delayMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "Wave2",
    )
    val alpha2 by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, delayMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "Alpha2",
    )

    Box(
        modifier = Modifier
            .graphicsLayer { translationX = shakeOffset }
            .size(164.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = 52.dp.toPx()
            drawCircle(
                color = BrandGold,
                radius = baseRadius * wave1,
                alpha = alpha1,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            drawCircle(
                color = Color.White,
                radius = baseRadius * wave2,
                alpha = alpha2,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Obsidian800,
            modifier = Modifier.size(104.dp),
            border = BorderStroke(1.5.dp, BrandGold.copy(alpha = 0.48f)),
            shadowElevation = 16.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF22293A),
                                Obsidian850,
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_monochrome),
                    contentDescription = null,
                    tint = BrandGold,
                    modifier = Modifier.size(60.dp),
                )
            }
        }
    }
}

@Composable
private fun AccountGlassPill(account: AuthManager.Account) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, BrandGold.copy(alpha = 0.6f), CircleShape)
                    .background(Obsidian800),
                contentAlignment = Alignment.Center,
            ) {
                if (!account.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = account.photoUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .clip(CircleShape),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = null,
                        tint = BrandGold,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.displayName ?: account.email ?: "Signed In",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                account.email?.takeIf { it != account.displayName }?.let { email ->
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = BrandGold,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun TrustHighlights() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TrustRow(
            icon = Icons.Filled.VerifiedUser,
            title = "AES-256 Encrypted Storage",
            subtitle = "Hardware-backed Android Keystore protection",
        )
        TrustRow(
            icon = Icons.Filled.CloudDone,
            title = "Private Google Drive Backup",
            subtitle = "Encrypted before upload with optional passphrase",
        )
    }
}

@Composable
private fun TrustRow(icon: ImageVector, title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BrandGold.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = BrandGold,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.58f),
                )
            }
        }
    }
}

@Composable
private fun GoogleIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val scale = size.width / 24f
        scale(scale, scale, Offset.Zero) {
            val p = Path()
            p.moveTo(22.56f, 12.25f)
            p.cubicTo(22.56f, 11.47f, 22.49f, 10.72f, 22.36f, 10f)
            p.lineTo(12f, 10f)
            p.lineTo(12f, 14.26f)
            p.lineTo(17.92f, 14.26f)
            p.cubicTo(17.66f, 15.63f, 16.88f, 16.79f, 15.71f, 17.57f)
            p.lineTo(15.71f, 20.34f)
            p.lineTo(19.28f, 20.34f)
            p.cubicTo(21.36f, 18.42f, 22.56f, 15.6f, 22.56f, 12.25f)
            drawPath(p, Color(0xFF4285F4))
            p.reset()
            p.moveTo(12f, 23f)
            p.cubicTo(15.24f, 23f, 17.95f, 21.92f, 19.93f, 20.09f)
            p.lineTo(16.36f, 17.32f)
            p.cubicTo(15.37f, 17.98f, 14.11f, 18.38f, 12.01f, 18.38f)
            p.cubicTo(8.66f, 18.38f, 5.82f, 16.11f, 4.81f, 13.06f)
            p.lineTo(1.23f, 13.06f)
            p.lineTo(1.23f, 15.83f)
            p.cubicTo(3.21f, 19.68f, 7.31f, 23f, 12f, 23f)
            drawPath(p, Color(0xFF34A853))
            p.reset()
            p.moveTo(4.8f, 13.06f)
            p.cubicTo(4.54f, 12.29f, 4.4f, 11.46f, 4.4f, 10.6f)
            p.cubicTo(4.4f, 9.74f, 4.54f, 8.91f, 4.8f, 8.14f)
            p.lineTo(4.8f, 5.37f)
            p.lineTo(1.23f, 5.37f)
            p.cubicTo(0.44f, 6.95f, 0f, 8.72f, 0f, 10.6f)
            p.cubicTo(0f, 12.48f, 0.44f, 14.25f, 1.23f, 15.83f)
            p.lineTo(4.8f, 13.06f)
            drawPath(p, Color(0xFFFBBC05))
            p.reset()
            p.moveTo(12f, 4.61f)
            p.cubicTo(13.76f, 4.61f, 15.34f, 5.21f, 16.58f, 6.4f)
            p.lineTo(20.01f, 2.97f)
            p.cubicTo(17.95f, 1.08f, 15.24f, 0f, 12f, 0f)
            p.cubicTo(7.31f, 0f, 3.21f, 3.32f, 1.23f, 7.83f)
            p.lineTo(4.8f, 10.6f)
            p.cubicTo(5.81f, 7.55f, 8.65f, 5.28f, 12f, 5.28f)
            drawPath(p, Color(0xFFEA4335))
        }
    }
}
