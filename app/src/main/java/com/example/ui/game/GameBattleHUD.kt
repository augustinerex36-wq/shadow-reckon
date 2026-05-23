package com.example.ui.game

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.*

@Composable
fun GameBattleHUD(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val isRunning by viewModel.isMatchRunning.collectAsState()
    val timer by viewModel.matchTimerSeconds.collectAsState()
    val blueScore by viewModel.teamBlueScore.collectAsState()
    val redScore by viewModel.teamRedScore.collectAsState()
    
    val player by viewModel.playerUnit.collectAsState()
    val bots by viewModel.botsList.collectAsState()
    val bullets by viewModel.bulletsList.collectAsState()
    val grenades by viewModel.grenadesList.collectAsState()
    val explosions by viewModel.explosionsList.collectAsState()
    val powerUps by viewModel.powerUpsList.collectAsState()
    val killFeeds by viewModel.killFeeds.collectAsState()

    val announcer by viewModel.gameAnnouncer.collectAsState()
    val isHurt by viewModel.isScreenHurt.collectAsState()
    val isDoubleDamageFlash by viewModel.isDoubleDamageFlash.collectAsState()
    val cheatAlert by viewModel.cheatAlertMsg.collectAsState()

    // Joystick internal states to represent interactive visuals
    var leftKnobOffset by remember { mutableStateOf(Offset.Zero) }
    var rightKnobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        if (player != null) {
            val p = player!!

            // TACTICAL COMBAT VIEWPORT (centered on active Player coordinate positions)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
            ) {
                val mapColor = remember(viewModel.activeMap.value) { Color(android.graphics.Color.parseColor(viewModel.activeMap.value.primaryColorHex)) }
                val neonBorder = remember(viewModel.activeMap.value) { Color(android.graphics.Color.parseColor(viewModel.activeMap.value.neonColorHex)) }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            // Backup tap listeners or fire actions
                        }
                ) {
                    val canvasWidth = size.width
                    val canvasHeight = size.height

                    // Translate world coordinates top-left so that player is exactly in physical center of the screen
                    val cameraOffsetX = canvasWidth / 2f - p.x
                    val cameraOffsetY = canvasHeight / 2f - p.y

                    // Draw digital tactical neon grid lines on background
                    val gridSize = 100f
                    val startGridX = (cameraOffsetX % gridSize) - gridSize
                    val startGridY = (cameraOffsetY % gridSize) - gridSize

                    // Draw map bounds background
                    drawRect(
                        color = mapColor,
                        topLeft = Offset(cameraOffsetX, cameraOffsetY),
                        size = Size(viewModel.mapWidth, viewModel.mapHeight)
                    )

                    // Draw fluorescent cyberpunk neon guidelines
                    for (gx in 0..(viewModel.mapWidth / gridSize).toInt() + 2) {
                        val cx = gx * gridSize + cameraOffsetX
                        if (cx >= 0 && cx <= canvasWidth) {
                            drawLine(
                                color = neonBorder.copy(alpha = 0.12f),
                                start = Offset(cx, max(0f, cameraOffsetY)),
                                end = Offset(cx, min(canvasHeight, viewModel.mapHeight + cameraOffsetY)),
                                strokeWidth = 1.5f
                            )
                        }
                    }
                    for (gy in 0..(viewModel.mapHeight / gridSize).toInt() + 2) {
                        val cy = gy * gridSize + cameraOffsetY
                        if (cy >= 0 && cy <= canvasHeight) {
                            drawLine(
                                color = neonBorder.copy(alpha = 0.12f),
                                start = Offset(max(0f, cameraOffsetX), cy),
                                end = Offset(min(canvasWidth, viewModel.mapWidth + cameraOffsetX), cy),
                                strokeWidth = 1.5f
                            )
                        }
                    }

                    // RENDER MAP WALL OBSTACLES (Containers / Shields)
                    for (wall in viewModel.wallsOfMap) {
                        val leftScreen = wall.left + cameraOffsetX
                        val topScreen = wall.top + cameraOffsetY
                        val widthRect = wall.right - wall.left
                        val heightRect = wall.bottom - wall.top

                        val wallMainColor = Color(android.graphics.Color.parseColor(wall.colorHex))
                        val wallGlowColor = Color(android.graphics.Color.parseColor(wall.glowColorHex))

                        // Draw base wall container
                        drawRect(
                            color = wallMainColor,
                            topLeft = Offset(leftScreen, topScreen),
                            size = Size(widthRect, heightRect)
                        )
                        // Draw decorative high-contrast neon outline edge
                        drawRect(
                            color = wallGlowColor,
                            topLeft = Offset(leftScreen, topScreen),
                            size = Size(widthRect, heightRect),
                            style = Stroke(width = 3f)
                        )
                        // Inner crossed lines to symbolize military cargo containers
                        drawLine(
                            color = wallGlowColor.copy(alpha = 0.25f),
                            start = Offset(leftScreen, topScreen),
                            end = Offset(leftScreen + widthRect, topScreen + heightRect),
                            strokeWidth = 1.5f
                        )
                        drawLine(
                            color = wallGlowColor.copy(alpha = 0.25f),
                            start = Offset(leftScreen + widthRect, topScreen),
                            end = Offset(leftScreen, topScreen + heightRect),
                            strokeWidth = 1.5f
                        )
                    }

                    // DRAW SPAWNED POWER-UPS
                    for (pw in powerUps) {
                        val sX = pw.x + cameraOffsetX
                        val sY = pw.y + cameraOffsetY

                        val colorPw = when (pw.type) {
                            PowerUpType.SHIELD -> NeonCyan
                            PowerUpType.AMMO -> NeonYellow
                            PowerUpType.SPEED -> NeonLime
                            PowerUpType.DOUBLE_DAMAGE -> NeonMagenta
                        }

                        // Drawing animated pulsing hexagonal outline
                        drawCircle(
                            color = colorPw.copy(alpha = 0.25f),
                            center = Offset(sX, sY),
                            radius = 28f
                        )
                        drawCircle(
                            color = colorPw,
                            center = Offset(sX, sY),
                            radius = 16f,
                            style = Stroke(width = 2.5f)
                        )
                        // inner core dot
                        drawCircle(
                            color = colorPw,
                            center = Offset(sX, sY),
                            radius = 7f
                        )
                    }

                    // DRAW GRENADES WITH ARCS
                    for (gr in grenades) {
                        val sX = gr.x + cameraOffsetX
                        val sY = gr.y + cameraOffsetY
                        
                        // grenade shadow
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.4f),
                            center = Offset(sX, sY + 10f),
                            radius = 10f
                        )

                        // Thrown grenade glowing indicator
                        drawCircle(
                            color = NeonYellow,
                            center = Offset(sX, sY),
                            radius = 11f
                        )
                        // Flashing safety red light
                        val pulseColor = if ((gr.timerMs / 200) % 2 == 0L) Color.Red else NeonYellow
                        drawCircle(
                            color = pulseColor,
                            center = Offset(sX, sY),
                            radius = 4f
                        )
                    }

                    // DRAW BULLET TRACERS
                    for (b in bullets) {
                        val bColor = Color(android.graphics.Color.parseColor(b.colorHex))
                        val startScreenX = b.x - (b.dx * 1.5f) + cameraOffsetX
                        val startScreenY = b.y - (b.dy * 1.5f) + cameraOffsetY
                        val endScreenX = b.x + cameraOffsetX
                        val endScreenY = b.y + cameraOffsetY

                        // Bullet glow tail
                        drawLine(
                            color = bColor,
                            start = Offset(startScreenX, startScreenY),
                            end = Offset(endScreenX, endScreenY),
                            strokeWidth = 4f
                        )
                        // Bullet core point
                        drawCircle(
                            color = Color.White,
                            center = Offset(endScreenX, endScreenY),
                            radius = 2f
                        )
                    }

                    // DRAW BOTS
                    for (bot in bots) {
                        if (bot.isDead) continue

                        val bX = bot.x + cameraOffsetX
                        val bY = bot.y + cameraOffsetY
                        
                        // Team ring marker
                        val teamRingColor = if (bot.team == "BLUE") TeamBlue else TeamRed

                        drawCircle(
                            color = teamRingColor.copy(alpha = 0.25f),
                            center = Offset(bX, bY),
                            radius = 35f
                        )

                        // Bot Directional Rotated Avatar (Cartoonish Tank/Soldier shape)
                        rotate(degrees = Math.toDegrees(bot.angle.toDouble()).toFloat(), pivot = Offset(bX, bY)) {
                            // Weapon barrel projection
                            drawLine(
                                color = Color.LightGray,
                                start = Offset(bX + 15f, bY),
                                end = Offset(bX + 45f, bY),
                                strokeWidth = 8f
                            )
                            // Tip highlight of weapon muzzle
                            drawCircle(
                                color = teamRingColor,
                                center = Offset(bX + 45f, bY),
                                radius = 4f
                            )
                            // Outer body shell
                            drawCircle(
                                color = teamRingColor,
                                center = Offset(bX, bY),
                                radius = 25f
                            )
                            // Visor glass neon look
                            drawRect(
                                color = Color.White,
                                topLeft = Offset(bX + 10f, bY - 8f),
                                size = Size(10f, 16f)
                            )
                        }

                        // Bot Status HUD: Health line, username indicator
                        val healthRatio = bot.health.toFloat() / bot.maxHealth
                        val fillHealthColor = if (healthRatio > 0.45f) NeonLime else TeamRed

                        drawRect(
                            color = Color.DarkGray,
                            topLeft = Offset(bX - 30f, bY - 45f),
                            size = Size(60f, 6f)
                        )
                        drawRect(
                            color = fillHealthColor,
                            topLeft = Offset(bX - 30f, bY - 45f),
                            size = Size(60f * healthRatio, 6f)
                        )

                        // Shield segment line
                        if (bot.shield > 0) {
                            drawRect(
                                color = NeonCyan,
                                topLeft = Offset(bX - 30f, bY - 37f),
                                size = Size(60f * (bot.shield.toFloat() / bot.maxShield), 3f)
                            )
                        }
                    }

                    // DRAW MAIN INDEPENDENT PLAYER (YOU)
                    if (!p.isDead) {
                        val pX = p.x + cameraOffsetX
                        val pY = p.y + cameraOffsetY

                        // Active jump scaling animation modifier
                        val jumpScale = 1.0f + sin(p.jumpProgress) * 0.4f
                        val radiusPlayerBase = 26f * jumpScale

                        // Neon direction tactical radar ring
                        drawCircle(
                            color = NeonLime.copy(alpha = 0.15f),
                            center = Offset(pX, pY),
                            radius = 45f * jumpScale
                        )
                        // Dashing outline when speed boosted active
                        if (p.isPowerUpSpeedActive) {
                            drawCircle(
                                color = NeonCyan,
                                center = Offset(pX, pY),
                                radius = 42f * jumpScale,
                                style = Stroke(width = 1.5f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
                            )
                        }

                        // Weapon Direction Laser Aim Sight Line
                        val laserLength = p.activeWeapon.range
                        val laserEndX = pX + cos(p.angle) * laserLength
                        val laserEndY = pY + sin(p.angle) * laserLength

                        drawLine(
                            color = TeamBlue.copy(alpha = 0.35f),
                            start = Offset(pX, pY),
                            end = Offset(laserEndX, laserEndY),
                            strokeWidth = 1.5f
                        )

                        // Melee slash sweep path drawing
                        if (p.isMeleeAttacking) {
                            val sweepAngle = Math.toDegrees(p.angle.toDouble()).toFloat()
                            val sweepRadius = 85f
                            rotate(degrees = sweepAngle - 45f, pivot = Offset(pX, pY)) {
                                drawArc(
                                    color = NeonCyan.copy(alpha = 0.6f),
                                    startAngle = 0f,
                                    sweepAngle = 90f * p.meleeProgress,
                                    useCenter = false,
                                    topLeft = Offset(pX - sweepRadius, pY - sweepRadius),
                                    size = Size(sweepRadius * 2, sweepRadius * 2),
                                    style = Stroke(width = 10f)
                                )
                            }
                        }

                        // Rotated Core character physics structures
                        rotate(degrees = Math.toDegrees(p.angle.toDouble()).toFloat(), pivot = Offset(pX, pY)) {
                            // Weapon gun handle barrel
                            drawLine(
                                color = Color.White,
                                start = Offset(pX + 15f, pY),
                                end = Offset(pX + 48f * jumpScale, pY),
                                strokeWidth = 9f
                            )
                            // Glowing primary gun muzzle indicators
                            drawCircle(
                                color = NeonLime,
                                center = Offset(pX + 48f * jumpScale, pY),
                                radius = 5f
                            )

                            // Main body of player
                            drawCircle(
                                color = NeonLime,
                                center = Offset(pX, pY),
                                radius = radiusPlayerBase
                            )
                            
                            // Visual Crouch shield contracting indicators
                            if (p.isCrouching) {
                                drawCircle(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    center = Offset(pX, pY),
                                    radius = radiusPlayerBase * 0.7f
                                )
                            } else {
                                // Default internal chest details
                                drawCircle(
                                    color = CyberBlack,
                                    center = Offset(pX, pY),
                                    radius = radiusPlayerBase * 0.4f
                                )
                            }
                            
                            // Yellow Cyber Visor visor line
                            drawRect(
                                color = Color.White,
                                topLeft = Offset(pX + (8f * jumpScale), pY - 8f),
                                size = Size(11f, 16f)
                            )
                        }

                        // Reload visual loader spinner
                        if (p.isReloading) {
                            drawArc(
                                color = NeonYellow,
                                startAngle = -90f,
                                sweepAngle = 360f * p.reloadProgress,
                                useCenter = false,
                                topLeft = Offset(pX - 50f, pY - 50f),
                                size = Size(100f, 100f),
                                style = Stroke(width = 4.5f)
                            )
                        }
                    }

                    // DRAW EXPULSION RADIAL BLASTS ON MAP
                    for (ex in explosions) {
                        val sX = ex.x + cameraOffsetX
                        val sY = ex.y + cameraOffsetY
                        
                        val opacity = 1.0f - ex.age
                        
                        // Outer neon expansion heatwave
                        drawCircle(
                            color = NeonMagenta.copy(alpha = 0.35f * opacity),
                            center = Offset(sX, sY),
                            radius = ex.currentRadius
                        )
                        // Fire core circle
                        drawCircle(
                            color = NeonYellow.copy(alpha = 0.8f * opacity),
                            center = Offset(sX, sY),
                            radius = ex.currentRadius * 0.7f
                        )
                        // Central white point blast offset
                        drawCircle(
                            color = Color.White.copy(alpha = opacity),
                            center = Offset(sX, sY),
                            radius = ex.currentRadius * 0.3f
                        )
                    }
                }
            }

            // DOUBLE DAMAGE GLOW RIPPLE OVERLAY
            if (isDoubleDamageFlash) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.radialGradient(listOf(Color.Transparent, NeonMagenta.copy(alpha = 0.4f))))
                )
            }

            // DYNAMIC HURT EDGE RED VIGNETTE
            AnimatedVisibility(
                visible = isHurt,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(10.dp, Brush.verticalGradient(listOf(TeamRed, TeamRed.copy(alpha = 0.2f), TeamRed)), androidx.compose.ui.graphics.RectangleShape)
                )
            }

            // TOP SCREEN HEADS UP STATS HUD (Time, Team Scores, Mode name)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 45.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Team Blue (You) Score Box
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = TeamBlue.copy(alpha = 0.85f)),
                    modifier = Modifier.border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("BLUE (YOU)", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("$blueScore", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                }

                // Centered dynamic Time and Arena tag
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .background(CyberBlack.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (viewModel.matchMode.value == MatchMode.MULTIPLAYER) "PVP MULTIPLAYER" else "OFFLINE BOT PRACTICE",
                        fontSize = 9.sp,
                        color = NeonLime,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "0:${timer.toString().padStart(2, '0')}",
                        fontSize = 24.sp,
                        color = if (timer <= 10) TeamRed else Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Team Red (Opponent) Score Box
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = TeamRed.copy(alpha = 0.85f)),
                    modifier = Modifier.border(1.dp, NeonMagenta, RoundedCornerShape(8.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("RED (FOES)", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("$redScore", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // BOTTOM LEFT PORTRAIT RADAR MINI-MAP SHOWING EVERY COMBATANT
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(16.dp, 120.dp)
                    .size(100.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.8f))
                    .border(2.dp, NeonLime.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            ) {
                // Draws mini radar spots representing dots
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rWidth = size.width
                    val rHeight = size.height

                    // Drawing concentric sweep radar circles
                    drawCircle(color = NeonLime.copy(alpha = 0.15f), center = Offset(rWidth / 2f, rHeight / 2f), radius = rWidth * 0.45f)
                    drawCircle(color = NeonLime.copy(alpha = 0.15f), center = Offset(rWidth / 2f, rHeight / 2f), radius = rWidth * 0.25f, style = Stroke(width = 1f))

                    // Represent positions in percentage of coordinates (0..2000 world box mapping to 0..100 mini-map width)
                    val scaleX = rWidth / viewModel.mapWidth
                    val scaleY = rHeight / viewModel.mapHeight

                    // 1. Draw solid walls as gray rectangles on miniature radar
                    for (wall in viewModel.wallsOfMap) {
                        drawRect(
                            color = Color.DarkGray,
                            topLeft = Offset(wall.left * scaleX, wall.top * scaleY),
                            size = Size((wall.right - wall.left) * scaleX, (wall.bottom - wall.top) * scaleY)
                        )
                    }

                    // 2. Draw enemies as red dots
                    for (bot in bots.filter { !it.isDead }) {
                        val col = if (bot.team == "BLUE") NeonCyan else TeamRed
                        drawCircle(
                            color = col,
                            center = Offset(bot.x * scaleX, bot.y * scaleY),
                            radius = 3.5f
                        )
                    }

                    // 3. Draw Player as green triangle center arrow
                    if (!p.isDead) {
                        drawCircle(
                            color = NeonLime,
                            center = Offset(p.x * scaleX, p.y * scaleY),
                            radius = 4.5f
                        )
                    }
                }
            }

            // MULTI-KILL EVENT FLOATING BANNER
            if (announcer.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = (-100).dp)
                        .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                        .border(2.dp, NeonLime, RoundedCornerShape(12.dp))
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = announcer,
                        color = NeonYellow,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        style = TextStyle(letterSpacing = 2.sp)
                    )
                }
            }

            // TACTICAL MULTIPLAYER HIGH-CONTRAST LOG (KILLFEED ON SCREEN RIGHT TOP)
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = 120.dp)
                    .padding(end = 16.dp)
                    .width(170.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                killFeeds.take(4).forEach { feed ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CyberBlack.copy(alpha = 0.7f)),
                        modifier = Modifier.border(1.dp, SlateGrey, RoundedCornerShape(4.dp)),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = feed.killerName.take(8),
                                color = if (feed.killerTeam == "BLUE") TeamBlue else TeamRed,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = "Eliminated",
                                tint = NeonLime,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = feed.victimName.take(8),
                                color = if (feed.victimTeam == "BLUE") TeamBlue else TeamRed,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // HUD STATUS BAR CARDS (Bottom screen center left - Health, Shields & active gun status)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 16.dp, y = (-120).dp)
                    .widthIn(max = 280.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Player Avatar icon index and stats indicators
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(CyberBlack.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .border(1.dp, NeonLime.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    // Health row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = "Health", tint = TeamRed, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        // Progress line bar
                        LinearProgressIndicator(
                            progress = { p.health.toFloat() / p.maxHealth },
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(CircleShape),
                            color = NeonLime,
                            trackColor = Color.DarkGray
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${p.health}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Shield row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = "Shield", tint = NeonCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        LinearProgressIndicator(
                            progress = { p.shield.toFloat() / p.maxShield },
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(CircleShape),
                            color = NeonCyan,
                            trackColor = Color.DarkGray
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${p.shield}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // EQUIIPED ACTIVE RECON GUN AND AMMUNITION ROUNDS
                Column(
                    modifier = Modifier
                        .background(CyberBlack.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = p.activeWeapon.name.uppercase(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${p.currentAmmo}/${p.activeWeapon.ammoCapacity}",
                        color = if (p.currentAmmo <= p.activeWeapon.ammoCapacity * 0.25f) TeamRed else NeonYellow,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // CONTROLS INTERACTIVE LAYER: DUAL JOYSTICKS TOUCH REGIONS
            // Left region bounds: movement, Right region bounds: shoot orientation
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            ) {

                // LEFT JOYSTICK (Movement direction controls)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(140.dp)
                        .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                        .border(2.dp, NeonLime.copy(alpha = 0.5f), CircleShape)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { },
                                onDragEnd = {
                                    viewModel.moveJoystickOffset = Offset.Zero
                                    leftKnobOffset = Offset.Zero
                                },
                                onDragCancel = {
                                    viewModel.moveJoystickOffset = Offset.Zero
                                    leftKnobOffset = Offset.Zero
                                },
                                onDrag = { change, dragAmount ->
                                    val limitRadius = 150f
                                    val proposedNewKnob = leftKnobOffset + dragAmount
                                    val dist = sqrt(proposedNewKnob.x.pow(2) + proposedNewKnob.y.pow(2))

                                    if (dist <= limitRadius) {
                                        leftKnobOffset = proposedNewKnob
                                    } else {
                                        val angle = atan2(proposedNewKnob.y, proposedNewKnob.x)
                                        leftKnobOffset = Offset(cos(angle) * limitRadius, sin(angle) * limitRadius)
                                    }

                                    // Send scaled normalized movement coordinate vectors to ViewModel [-1f..1f]
                                    viewModel.moveJoystickOffset = Offset(
                                        leftKnobOffset.x / limitRadius,
                                        leftKnobOffset.y / limitRadius
                                    )
                                }
                            )
                        }
                ) {
                    // Central physical knob thumb tracker
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(leftKnobOffset.x.toInt(), leftKnobOffset.y.toInt()) }
                            .align(Alignment.Center)
                            .size(54.dp)
                            .background(
                                Brush.radialGradient(listOf(NeonLime, NeonLime.copy(alpha = 0.4f))),
                                CircleShape
                            )
                            .border(1.dp, Color.White, CircleShape)
                    )
                }

                // ACTION BUTTON COLLATED TACTICAL ROW: Crouch, Knife-Melee, Grenade, Jump
                // Anchored Bottom Center right region
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 120.dp, end = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    // 1. CROUCH BUTTON TACTILE TOGGLE
                    IconButton(
                        onClick = {
                            p.isCrouching = !p.isCrouching
                            viewModel.playerUnit.value = p.copy()
                            viewModel.triggerPlayerJump() // trigger refresh
                        },
                        modifier = Modifier
                            .testTag("crouch_button")
                            .size(46.dp)
                            .background(if (p.isCrouching) NeonCyan else Color.Black.copy(alpha = 0.7f), CircleShape)
                            .border(1.dp, NeonCyan, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingDown,
                            contentDescription = "Crouch Toggle",
                            tint = if (p.isCrouching) Color.Black else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // 2. GRENADE LAUNCHER BUTTON
                    IconButton(
                        onClick = { viewModel.throwTacticalGrenade() },
                        modifier = Modifier
                            .testTag("grenade_button")
                            .size(46.dp)
                            .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                            .border(1.dp, NeonYellow, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SettingsInputAntenna, // Grenade visual replacement
                            contentDescription = "Throw Grenade",
                            tint = NeonYellow,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // 3. MELEE SWIPE SWORD BUTTON
                    IconButton(
                        onClick = { viewModel.triggerMeleeSwipe() },
                        modifier = Modifier
                            .testTag("melee_button")
                            .size(52.dp)
                            .background(Color.Black.copy(alpha = 0.8f), CircleShape)
                            .border(2.dp, NeonMagenta, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hardware, // representing blade
                            contentDescription = "Melee Slash",
                            tint = NeonMagenta,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // 4. JUMP LEAP HUD TRIGGER
                    IconButton(
                        onClick = { viewModel.triggerPlayerJump() },
                        modifier = Modifier
                            .testTag("jump_button")
                            .size(58.dp)
                            .background(Color.Black.copy(alpha = 0.8f), CircleShape)
                            .border(2.dp, NeonLime, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowOutward,
                            contentDescription = "Jump Action",
                            tint = NeonLime,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // RIGHT JOYSTICK (Aim Rotations and Auto Trigger Firing Controls)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(140.dp)
                        .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                        .border(2.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { },
                                onDragEnd = {
                                    viewModel.aimJoystickOffset = Offset.Zero
                                    rightKnobOffset = Offset.Zero
                                },
                                onDragCancel = {
                                    viewModel.aimJoystickOffset = Offset.Zero
                                    rightKnobOffset = Offset.Zero
                                },
                                onDrag = { change, dragAmount ->
                                    val limitRadius = 150f
                                    val proposedNewKnob = rightKnobOffset + dragAmount
                                    val dist = sqrt(proposedNewKnob.x.pow(2) + proposedNewKnob.y.pow(2))

                                    if (dist <= limitRadius) {
                                        rightKnobOffset = proposedNewKnob
                                    } else {
                                        val angle = atan2(proposedNewKnob.y, proposedNewKnob.x)
                                        rightKnobOffset = Offset(cos(angle) * limitRadius, sin(angle) * limitRadius)
                                    }

                                    // Aim vector tracking
                                    viewModel.aimJoystickOffset = Offset(
                                        rightKnobOffset.x / limitRadius,
                                        rightKnobOffset.y / limitRadius
                                    )
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(rightKnobOffset.x.toInt(), rightKnobOffset.y.toInt()) }
                            .align(Alignment.Center)
                            .size(54.dp)
                            .background(
                                Brush.radialGradient(listOf(NeonCyan, NeonCyan.copy(alpha = 0.4f))),
                                CircleShape
                            )
                            .border(1.dp, Color.White, CircleShape)
                    )
                }
            }

            // TOP FLOATING EMERGENCY MANUAL MATCH FORCES EXIT
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 115.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.forceEndMatch() },
                    colors = ButtonDefaults.buttonColors(containerColor = TeamRed),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp).testTag("exit_battle_btn")
                ) {
                    Text("END MATCH", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                // FORCE RELOAD MANNUAL BUTTON
                if (!p.isReloading && p.currentAmmo < p.activeWeapon.ammoCapacity) {
                    Button(
                        onClick = {
                            p.isReloading = true
                            p.reloadProgress = 0f
                            viewModel.playerUnit.value = p.copy()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SlateGrey),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp).testTag("manual_reload_btn")
                    ) {
                        Text("RELOAD", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonLime)
                    }
                }
            }

            // ANTI CHEAT NOTIFY DIALOG WARNING BANNER overlay
            if (cheatAlert != null) {
                Card(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    colors = CardDefaults.cardColors(containerColor = TeamRed)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = "Security Alert", tint = Color.White)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("SECURITY COMPLIANCE ACT", fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = cheatAlert!!,
                            fontSize = 12.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.cheatAlertMsg.value = null },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberBlack)
                        ) {
                            Text("VERIFY & RESYNC", color = NeonLime)
                        }
                    }
                }
            }
        }
    }
}
