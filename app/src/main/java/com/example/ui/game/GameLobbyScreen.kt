package com.example.ui.game

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.math.cos
import kotlin.math.sin

// Genuinely stunning Geometric-Balanced Button composable with custom tap animation feedback
@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = NeonLime,
    testTagStr: String = ""
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.94f else 1.0f, label = "ButtonScale")

    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(0.dp), // handle padding manually
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .testTag(testTagStr)
            .height(54.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .background(
                Brush.horizontalGradient(
                    if (color == NeonLime) {
                        listOf(NeonCyan, NeonIndigo)
                    } else {
                        listOf(color.copy(alpha = 0.85f), color)
                    }
                ),
                RoundedCornerShape(16.dp)
            )
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = text.uppercase(),
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    color = Color.White,
                    style = LocalTextStyle.current.copy(letterSpacing = 2.sp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(Color.Black.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("▶", fontSize = 10.sp, color = Color.White)
                }
            }
        }
    }
}

// Custom Border Glowing container
@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GeoBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SlateGrey.copy(alpha = 0.8f)),
        modifier = modifier
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            content()
        }
    }
}

// 1. SPLASH SCREEN COMPOSABLE
@Composable
fun SplashScreenView(viewModel: GameViewModel) {
    var progress by remember { mutableStateOf(0.0f) }
    val targetProgress = 1.0f

    val progressAnim by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 2400, easing = LinearEasing),
        label = "Progress"
    )

    LaunchedEffect(Unit) {
        progress = targetProgress
        viewModel.startSplashTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack),
        contentAlignment = Alignment.Center
    ) {
        // Decorative grid line vectors
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = NeonLime.copy(alpha = 0.08f),
                center = center,
                radius = size.width * 0.6f,
                style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f)))
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // Big Animated Military Sniper target crosshair
            val infiniteTransition = rememberInfiniteTransition(label = "Crosshair")
            val angleRotate by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(4000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "Angle"
            )

            Box(
                modifier = Modifier
                    .size(140.dp)
                    .rotate(angleRotate),
                contentAlignment = Alignment.Center
            ) {
                // Outer circle
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = NeonLime,
                        style = Stroke(width = 4f)
                    )
                    // crosshair vertical/horizontal line segments
                    drawLine(
                        color = NeonLime,
                        start = Offset(size.width / 2f, 10f),
                        end = Offset(size.width / 2f, 35f),
                        strokeWidth = 4f
                    )
                    drawLine(
                        color = NeonLime,
                        start = Offset(size.width / 2f, size.height - 35f),
                        end = Offset(size.width / 2f, size.height - 10f),
                        strokeWidth = 4f
                    )
                    drawLine(
                        color = NeonLime,
                        start = Offset(10f, size.height / 2f),
                        end = Offset(35f, size.height / 2f),
                        strokeWidth = 4f
                    )
                    drawLine(
                        color = NeonLime,
                        start = Offset(size.width - 35f, size.height / 2f),
                        end = Offset(size.width - 10f, size.height / 2f),
                        strokeWidth = 4f
                    )
                }
                
                // Icon soldier center silhouette logo
                Icon(
                    imageVector = Icons.Default.FilterCenterFocus,
                    contentDescription = "Helmet",
                    tint = NeonCyan,
                    modifier = Modifier.size(60.dp)
                )
            }

            Spacer(modifier = Modifier.height(35.dp))

            Text(
                text = "SHADOW RECKON",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                style = TextStyle(letterSpacing = 4.sp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "CARTOONISH COMBAT MATRIX",
                color = NeonCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(letterSpacing = 2.sp)
            )

            Spacer(modifier = Modifier.height(45.dp))

            // Loading bar
            Column(modifier = Modifier.width(260.dp)) {
                LinearProgressIndicator(
                    progress = { progressAnim },
                    color = NeonLime,
                    trackColor = SlateGrey,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                )
                
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ESTABLISHING MULTIPLAYER SERVER...",
                        color = Color.LightGray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${(progressAnim * 100).toInt()}%",
                        color = NeonLime,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// 2. ONBOARDING TUTORIAL SCREEN
@Composable
fun OnboardingScreen(viewModel: GameViewModel) {
    var pName by remember { mutableStateOf("ReconSoldier") }
    var currentSlide by remember { mutableStateOf(1) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            
            Text(
                text = "CREATIVE COMBAT ACADEMY",
                color = NeonLime,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(letterSpacing = 2.sp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (currentSlide == 1) {
                // First slide details
                NeonCard(borderColor = NeonLime) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = "Esports Icon",
                            tint = NeonLime,
                            modifier = Modifier.size(100.dp)
                        )
                    }

                    Text(
                        text = "DUAL JOYSTICK GAMEPLAY",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Control character movement with Left virtual joystick.\nAim rotatory target and trigger auto-combat projectiles using Right Joystick drag triggers.",
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else if (currentSlide == 2) {
                // Second slide action utilities
                NeonCard(borderColor = NeonCyan) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Games,
                            contentDescription = "Tactics Icon",
                            tint = NeonCyan,
                            modifier = Modifier.size(100.dp)
                        )
                    }

                    Text(
                        text = "TACTICAL UTILITIES",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Utilize functional action buttons to Crouch (decrease outline target), Jump over structures, throw high-explosive grenades, or execute immediate short-range custom Melee Blades!",
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                // Register profile stage
                NeonCard(borderColor = NeonMagenta) {
                    Text(
                        text = "CREATE ONLINE SOLDIER ACCOUNT",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = pName,
                        onValueChange = { pName = it },
                        label = { Text("SOLDIER USERNAME") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonMagenta,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                            focusedLabelColor = NeonMagenta,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("username_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Unlock bonus: +500 SHADOW COINS instantly upon sign up authorization!",
                        color = NeonYellow,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Navigation row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentSlide > 1) {
                    TextButton(onClick = { currentSlide-- }) {
                        Text("BACK", color = Color.Gray, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Spacer(modifier = Modifier.width(60.dp))
                }

                // Slide indices indicator
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 1..3) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (currentSlide == i) NeonLime else Color.DarkGray)
                        )
                    }
                }

                if (currentSlide < 3) {
                    Button(
                        onClick = { currentSlide++ },
                        colors = ButtonDefaults.buttonColors(containerColor = SlateGrey)
                    ) {
                        Text("NEXT", color = NeonLime, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            viewModel.completeOnboarding()
                            // Update player username
                            viewModel.navigateTo(GameScreen.LOBBY)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonLime)
                    ) {
                        Text("START GAME!!!", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

// 3. MAIN DASHBOARD LOBBY SCREEN
@Composable
fun LobbyDashboardView(viewModel: GameViewModel) {
    val profile by viewModel.playerProfile.collectAsState()
    val chatMsgs by viewModel.chatMessages.collectAsState()
    val adNotification by viewModel.pendingNotification.collectAsState()
    
    var showChatFieldVal by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        // Beautiful ambient background drawing
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = NeonCyan.copy(alpha = 0.05f),
                center = Offset(size.width, 0f),
                radius = size.width * 0.5f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            
            // LOBBY BAR: Header Profile name, level, coins balance
            Spacer(modifier = Modifier.height(30.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Top profile segment
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { viewModel.navigateTo(GameScreen.PROFILE) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(SlateGrey, CircleShape)
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(listOf(NeonCyan, NeonIndigo)),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.username.take(2).uppercase(),
                            color = NeonCyan,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = profile.username.uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            style = TextStyle(letterSpacing = 1.sp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "LVL ${profile.level}",
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            // Small Level up bar
                            LinearProgressIndicator(
                                progress = { profile.xp.toFloat() / (profile.level * 1000f) },
                                color = NeonCyan,
                                trackColor = GeoBorder,
                                modifier = Modifier
                                    .width(50.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }

                // Balance Currencies indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Coins indicator
                    Card(
                        modifier = Modifier
                            .clickable { viewModel.navigateTo(GameScreen.STORE) }
                            .border(1.dp, GeoBorder, RoundedCornerShape(20.dp)),
                        colors = CardDefaults.cardColors(containerColor = SlateGrey.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = "Coins",
                                tint = NeonYellow,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${profile.coins}",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Premium Gems indicator (Matches HTML double currency balances)
                    Card(
                        modifier = Modifier
                            .clickable { viewModel.navigateTo(GameScreen.STORE) }
                            .border(1.dp, GeoBorder, RoundedCornerShape(20.dp)),
                        colors = CardDefaults.cardColors(containerColor = SlateGrey.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Diamond,
                                contentDescription = "Gems",
                                tint = NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "850",
                                color = NeonCyan,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // FLOATING SPONSORED ADS ROW / RETENTION REWARD TRIGGERS
            NeonCard(borderColor = NeonMagenta) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Sponsored Mission".uppercase(),
                            color = NeonMagenta,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Unlock +100 Coins instantly by executing simulation ads.",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    Button(
                        onClick = { viewModel.watchRewardAd { } },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp).testTag("watch_reward_ad_btn")
                    ) {
                        Text("CLAIM NOW", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // MAP SELECTION CONTAINER AND GAME SETUP
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Map picker card
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateGrey.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                        .clickable {
                            val targetMap = if (viewModel.activeMap.value == GameMap.CARGO_OUTPOST) GameMap.NEON_GRID else GameMap.CARGO_OUTPOST
                            viewModel.setMap(targetMap)
                        }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Map, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("TACTICAL MAP", fontSize = 9.sp, color = NeonCyan, fontWeight = FontWeight.Black)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(viewModel.activeMap.collectAsState().value.mapName.uppercase(), fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("TAP TO TOGGLE", fontSize = 8.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    }
                }

                // AI bot difficulty toggle
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateGrey.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                        .clickable {
                            val nextDif = when (viewModel.selectedDifficulty.value) {
                                "Easy" -> "Medium"
                                "Medium" -> "Hard"
                                "Hard" -> "Expert"
                                else -> "Easy"
                            }
                            viewModel.setDifficulty(nextDif)
                        }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Radar, contentDescription = null, tint = NeonLime, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("BOT DIFFICULTY", fontSize = 9.sp, color = NeonLime, fontWeight = FontWeight.Black)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(viewModel.selectedDifficulty.collectAsState().value.uppercase(), fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("TAP TO TOGGLE", fontSize = 8.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // DUAL COMBAT ENTRANCES: MULTIPLAYER PRO PVP OR SINGLE PRACTICE BOTS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Offline training mode
                Button(
                    onClick = {
                        viewModel.matchMode.value = MatchMode.SINGLE_PLAYER
                        viewModel.initializeMatch()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SlateGrey.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                        .testTag("offline_practice_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PrecisionManufacturing, contentDescription = "Bot Practice", tint = Color.LightGray, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("OFFLINE PRACTICE", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                }

                // PvP online multiplayer matchmaking action
                NeonButton(
                    text = "MATCHMAKING PVP",
                    onClick = { viewModel.startMatchmaking(MatchMode.MULTIPLAYER) },
                    color = NeonLime,
                    modifier = Modifier.weight(1f),
                    testTagStr = "pvp_matchmaking_btn"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // USER PROFILE EQUIPMENT LOADOUT
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateGrey.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                    .clickable { viewModel.navigateTo(GameScreen.INVENTORY) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("CURRENT LOADOUT ARSENAL", fontSize = 10.sp, color = NeonCyan, fontWeight = FontWeight.Black)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("🛡️ ${profile.selectedSkin}", fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("🔫 ${profile.selectedGun}", fontSize = 14.sp, color = NeonCyan, fontWeight = FontWeight.Bold)
                    }

                    // locker direction icon button
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(CyberBlack, RoundedCornerShape(8.dp))
                            .border(1.dp, GeoBorder, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = "Locker", tint = NeonCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // LOBBY REAL-TIME FEED INTEGRATED SOCIAL CHATBOX
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateGrey.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(NeonCyan, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "GLOBAL CHAT FEED RECON LOBBY",
                            color = NeonCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            style = TextStyle(letterSpacing = 1.sp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Chats listing Box
                    Box(modifier = Modifier.weight(1f)) {
                        LazyColumn(
                            reverseLayout = true,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(chatMsgs.asReversed()) { msg ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (msg.tag.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    if (msg.tag == "YOU") NeonLime else if (msg.tag == "MOD") TeamRed else NeonCyan,
                                                    RoundedCornerShape(4.dp)
                                                )
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Text(msg.tag, fontSize = 7.sp, fontWeight = FontWeight.Black, color = Color.Black)
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = "${msg.sender}: ",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (msg.tag == "YOU") NeonLime else Color.White
                                    )
                                    Text(
                                        text = msg.message,
                                        fontSize = 11.sp,
                                        color = Color.LightGray
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Text enter field
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = showChatFieldVal,
                            onValueChange = { showChatFieldVal = it },
                            placeholder = { Text("Write chat message...", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GeoBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.LightGray
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        )

                        Button(
                            onClick = {
                                viewModel.sendPlayerChatMessage(showChatFieldVal)
                                showChatFieldVal = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.Black, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // BOTTOM ROW SHORTCUTS MENU ACCORDION: Store, Settings, Leaderboards, Trophy claim
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Settings action button
                Button(
                    onClick = { viewModel.navigateTo(GameScreen.SETTINGS) },
                    colors = ButtonDefaults.buttonColors(containerColor = SlateGrey.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                        .testTag("settings_nav_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CONFIGS", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Leaderboard action button
                Button(
                    onClick = { viewModel.navigateTo(GameScreen.LEADERBOARD) },
                    colors = ButtonDefaults.buttonColors(containerColor = SlateGrey.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                        .testTag("leaderboard_nav_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Leaderboard, contentDescription = "Rankings", tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RANKS", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Store action button
                Button(
                    onClick = { viewModel.navigateTo(GameScreen.STORE) },
                    colors = ButtonDefaults.buttonColors(containerColor = SlateGrey.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                        .testTag("store_nav_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = "Shop", tint = NeonYellow, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SHOP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonYellow)
                    }
                }
            }

            Spacer(modifier = Modifier.height(110.dp))
        }

        // FLOATING SYSTEM TOAST/MISSION NOTIFICATION PANEL OVERLAY
        AnimatedVisibility(
            visible = adNotification != null,
            enter = slideInVertically { -it },
            exit = slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 24.dp, vertical = 50.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberBlack),
                modifier = Modifier.border(1.5.dp, NeonLime, RoundedCornerShape(8.dp)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = "Notification", tint = NeonLime)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = adNotification ?: "",
                        fontSize = 11.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// 4. MATCHMAKING SCREEN VIEWER
@Composable
fun MatchmakingView(viewModel: GameViewModel) {
    val status by viewModel.matchmakingStatus.collectAsState()
    val progress by viewModel.matchmakingProgress.collectAsState()
    val ping by viewModel.matchmakingPing.collectAsState()
    val matched by viewModel.matchedPlayers.collectAsState()

    val infiniteTransition = rememberInfiniteTransition(label = "RadarSweep")
    val angleRadSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "AngleRotate"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            
            // Spinning radar circle graphic mockup
            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = NeonLime.copy(alpha = 0.15f), style = Stroke(width = 2f))
                    drawCircle(color = NeonLime.copy(alpha = 0.08f), radius = size.width * 0.35f, style = Stroke(width = 1f))
                    drawCircle(color = NeonLime.copy(alpha = 0.05f), radius = size.width * 0.2f, style = Stroke(width = 1f))

                    // Radar hand sweeping rotates
                    val angleRad = Math.toRadians(angleRadSweep.toDouble())
                    val handX = center.x + cos(angleRad).toFloat() * (size.width / 2f)
                    val handY = center.y + sin(angleRad).toFloat() * (size.height / 2f)
                    drawLine(
                        color = NeonLime,
                        start = center,
                        end = Offset(handX, handY),
                        strokeWidth = 3f
                    )
                }

                Icon(
                    imageVector = Icons.Default.WifiTethering,
                    contentDescription = "Radar Scan",
                    tint = NeonLime,
                    modifier = Modifier.size(52.dp)
                )
            }

            Spacer(modifier = Modifier.height(35.dp))

            Text(
                text = "MATCHMAKING TO SECURE PLAYERS",
                fontSize = 11.sp,
                color = NeonCyan,
                fontWeight = FontWeight.Black,
                style = TextStyle(letterSpacing = 2.sp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = status,
                fontSize = 14.sp,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Estimated latencies display box
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.SignalCellularAlt, contentDescription = "Ping", tint = NeonLime, modifier = Modifier.size(16.dp))
                Text(
                    text = "LOBBY RELENTLESS LATENCY: ${ping}ms",
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(25.dp))

            LinearProgressIndicator(
                progress = { progress },
                color = NeonLime,
                trackColor = SlateGrey,
                modifier = Modifier
                    .width(220.dp)
                    .height(6.dp)
                    .clip(CircleShape)
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Matched candidates listing boxes
            if (matched.isNotEmpty()) {
                Text(
                    text = "TACTICAL COMBATANTS FOUND:",
                    fontSize = 10.sp,
                    color = NeonYellow,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    matched.forEach { name ->
                        Box(
                            modifier = Modifier
                                .background(SlateGrey, RoundedCornerShape(4.dp))
                                .border(1.dp, NeonYellow.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(name, fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = { viewModel.cancelMatchmaking() },
                colors = ButtonDefaults.buttonColors(containerColor = SlateGrey),
                modifier = Modifier.testTag("cancel_matchmaking_btn")
            ) {
                Text("ABORT MATCHMAKING", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// 5. SHOP SCREEN VIEWER
@Composable
fun StoreView(viewModel: GameViewModel) {
    val profile by viewModel.playerProfile.collectAsState()

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("CYBERPUNK SHADOW SHOP", fontWeight = FontWeight.Black, fontSize = 16.sp, color = NeonYellow) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(GameScreen.LOBBY) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberBlack, titleContentColor = Color.White)
            )
        },
        containerColor = CyberBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            
            // Coins dashboard details
            Row(
                modifier = Modifier.fillMaxWidth().background(SlateGrey, RoundedCornerShape(8.dp)).padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("CURRENT SHADOW BALANCES", fontWeight = FontWeight.Bold, color = Color.LightGray, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = "Coins", tint = NeonYellow, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${profile.coins}", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Black)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // CATEGORY 1: PRESET ARMOR SUITS (Skins)
            Text("TACTICAL ARMOR COMBAT SKINS", fontSize = 14.sp, color = NeonLime, fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.height(10.dp))

            Skin.ALL_SKINS.forEach { skin ->
                val alreadyUnlocked = profile.unlockedSkins.split(",").contains(skin.name)

                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateGrey.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .border(1.dp, if (alreadyUnlocked) Color.LightGray else NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(12.dp).background(Color(android.graphics.Color.parseColor(skin.primaryColorHex)), CircleShape))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(skin.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                            }
                            Text(skin.description, color = Color.LightGray, fontSize = 11.sp)
                        }

                        if (alreadyUnlocked) {
                            Button(
                                onClick = { viewModel.selectSkinItem(skin.name) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(if (profile.selectedSkin == skin.name) "EQUIPPED" else "EQUIP", fontSize = 9.sp, color = Color.White)
                            }
                        } else {
                            Button(
                                onClick = { viewModel.buySkinItem(skin) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = "", tint = Color.Black, modifier = Modifier.size(10.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${skin.price}", fontSize = 9.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // CATEGORY 2: DESTRUCTIVE BALLISTIC WEAPONS
            Text("PRIMARY MODIFIED WEAPONRY", fontSize = 14.sp, color = NeonMagenta, fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.height(10.dp))

            Weapon.ALL_WEAPONS.forEach { weapon ->
                val alreadyUnlocked = profile.unlockedGuns.split(",").contains(weapon.name)

                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateGrey.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .border(1.dp, if (alreadyUnlocked) Color.LightGray else NeonMagenta.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(weapon.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                            Text(weapon.description, color = Color.LightGray, fontSize = 11.sp)
                            Text("Damage: ${weapon.damage} | Capacity: ${weapon.ammoCapacity}", fontSize = 9.sp, color = NeonYellow)
                        }

                        if (alreadyUnlocked) {
                            Button(
                                onClick = { viewModel.selectWeaponItem(weapon.name) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(if (profile.selectedGun == weapon.name) "EQUIPPED" else "EQUIP", fontSize = 9.sp, color = Color.White)
                            }
                        } else {
                            Button(
                                onClick = { viewModel.buyWeaponItem(weapon) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = "", tint = Color.White, modifier = Modifier.size(10.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${weapon.price}", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

// 6. SYSTEM CONFIGURATION SETTINGS SCREEN
@Composable
fun SettingsView(viewModel: GameViewModel) {
    val sound by viewModel.soundEnabled.collectAsState()
    val music by viewModel.musicEnabled.collectAsState()
    val sens by viewModel.controlSensitivity.collectAsState()
    val quality by viewModel.graphicsQuality.collectAsState()

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("DECISIVE SYSTEM CONFIGS", fontWeight = FontWeight.Black, fontSize = 15.sp) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(GameScreen.LOBBY) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberBlack, titleContentColor = Color.White)
            )
        },
        containerColor = CyberBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            NeonCard(borderColor = NeonLime) {
                Text("INTEGRATED AUDIO CONTROLS", fontWeight = FontWeight.Bold, color = NeonLime, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("In-Game Fire/Explosions Sound FX", color = Color.White, fontSize = 12.sp)
                    Switch(
                        checked = sound,
                        onCheckedChange = { viewModel.soundEnabled.value = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonLime)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lobby Synthesizer Soundtracks", color = Color.White, fontSize = 12.sp)
                    Switch(
                        checked = music,
                        onCheckedChange = { viewModel.musicEnabled.value = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonLime)
                    )
                }
            }

            NeonCard(borderColor = NeonCyan) {
                Text("JOYSTICKS RESPONSIVENESS CAP", fontWeight = FontWeight.Bold, color = NeonCyan, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Sensitivity Matrix Coeff", color = Color.White, fontSize = 12.sp)
                    Text(String.format("%.1fx", sens), color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                
                Slider(
                    value = sens,
                    onValueChange = { viewModel.controlSensitivity.value = it },
                    valueRange = 0.5f..2.5f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                )
            }

            NeonCard(borderColor = NeonMagenta) {
                Text("DENSE ADAPTIVE GRAPHICS MATRIX", fontWeight = FontWeight.Bold, color = NeonMagenta, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Low", "Medium", "High").forEach { item ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (quality == item) NeonMagenta else SlateGrey)
                                .clickable { viewModel.graphicsQuality.value = item }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(item.uppercase(), color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = { viewModel.navigateTo(GameScreen.LOBBY) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonLime),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_settings_btn")
            ) {
                Text("CONFIRM DEPLOY", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// 7. ONLINE USERS HISTORIC PROFILE AND METRIC STORES
@Composable
fun ProfileAndAchievementView(viewModel: GameViewModel) {
    val profile by viewModel.playerProfile.collectAsState()
    val achievementsList by viewModel.achievements.collectAsState()

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("SOLDIER HISTORIC LOGS", fontWeight = FontWeight.Black, fontSize = 15.sp) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(GameScreen.LOBBY) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberBlack, titleContentColor = Color.White)
            )
        },
        containerColor = CyberBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            // Stats overall summary Box
            NeonCard(borderColor = NeonLime) {
                Text("OPERATIVE HIGHLIGHT SUMMARY", fontWeight = FontWeight.Black, color = NeonLime, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("SOLDIER CODE", color = Color.Gray, fontSize = 9.sp)
                        Text(profile.username, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("CURRENT RANK LEVEL", color = Color.Gray, fontSize = 9.sp)
                        Text("LEVEL ${profile.level}", color = NeonCyan, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Kills metrics
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(CyberBlack, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("ALL KILLS", fontSize = 8.sp, color = Color.Gray)
                            Text("${profile.kills}", fontSize = 15.sp, color = NeonLime, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Deaths metrics
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(CyberBlack, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("DEATHS", fontSize = 8.sp, color = Color.Gray)
                            Text("${profile.deaths}", fontSize = 15.sp, color = TeamRed, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Wins metrics
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(CyberBlack, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("WINS", fontSize = 8.sp, color = Color.Gray)
                            Text("${profile.wins}", fontSize = 15.sp, color = NeonYellow, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ACCUMULATED COMBAT MISSIONS AND ACHIEVEMENTS
            Text("MILITARY CAMPAIGNS & CAMPS", fontSize = 14.sp, color = NeonMagenta, fontWeight = FontWeight.Black)
            
            achievementsList.forEach { ach ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateGrey.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (ach.progress >= ach.targetProgress && !ach.isClaimed) NeonLime else SlateGrey, RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ach.title.uppercase(), fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                Text(ach.description, fontSize = 10.sp, color = Color.LightGray)
                            }

                            // Claim actions
                            if (ach.isClaimed) {
                                Text("COMPLETED", fontSize = 9.sp, color = Color.Gray, fontWeight = FontWeight.Black)
                            } else if (ach.progress >= ach.targetProgress) {
                                Button(
                                    onClick = { viewModel.claimAchievementReward(ach.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonLime),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.height(28.dp).testTag("claim_reward_btn_${ach.id}")
                                ) {
                                    Text("CLAIM REWARD", fontSize = 8.sp, color = Color.Black, fontWeight = FontWeight.Black)
                                }
                            } else {
                                Text("${ach.progress}/${ach.targetProgress}", fontSize = 9.sp, color = NeonCyan, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Progress line bar
                        LinearProgressIndicator(
                            progress = { ach.progress.toFloat() / ach.targetProgress },
                            color = if (ach.progress >= ach.targetProgress) NeonLime else NeonCyan,
                            trackColor = CyberBlack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

// 8. GLOBAL PVP LEADERBOARDS SCREEN
@Composable
fun LeaderboardView(viewModel: GameViewModel) {
    val ranks by viewModel.leaderboardList.collectAsState()

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("GLOBAL CONTEXT BOARD", fontWeight = FontWeight.Black, fontSize = 15.sp) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(GameScreen.LOBBY) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberBlack, titleContentColor = Color.White)
            )
        },
        containerColor = CyberBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            
            Text(
                text = "GLOBAL SHADOW RATING FORCE",
                fontSize = 10.sp,
                color = NeonCyan,
                fontWeight = FontWeight.Black,
                style = TextStyle(letterSpacing = 2.sp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ranks) { runner ->
                    val isPlayer = runner.name.contains("YOU")
                    val ratingBorderColor = if (runner.rank == 1) NeonYellow else if (isPlayer) NeonLime else SlateGrey

                    Card(
                        colors = CardDefaults.cardColors(containerColor = SlateGrey.copy(alpha = if (isPlayer) 0.8f else 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.2.dp, ratingBorderColor, RoundedCornerShape(8.dp)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Position rank sphere
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(
                                            if (runner.rank == 1) NeonYellow else if (runner.rank == 2) Color.LightGray else Color.DarkGray,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${runner.rank}",
                                        color = Color.Black,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = runner.name,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPlayer) NeonLime else Color.White,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "LVL ${runner.level} | ${runner.ratio}",
                                        fontSize = 9.sp,
                                        color = Color.LightGray
                                    )
                                }
                            }

                            // Cumulative operational rating points score
                            Text(
                                text = "${runner.score} PTS",
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
