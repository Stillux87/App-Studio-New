package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.StudyWorld
import com.example.data.model.UserProfile
import com.example.data.model.WorldArchetype
import com.example.data.model.WorldZone
import com.example.ui.theme.DeepNightBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GameGlassPanel
import com.example.ui.theme.GoldReward
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.parseHexColor
import com.example.ui.world3d.Interactive3DWorldScene

@Composable
fun HomeWorldScreen(
    profile: UserProfile,
    worlds: List<StudyWorld>,
    activeWorld: StudyWorld?,
    onSelectWorld: (String) -> Unit,
    onZoneSelected: (WorldZone) -> Unit,
    onProfessorTapped: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpload: () -> Unit,
    modifier: Modifier = Modifier
) {
    var worldMenuExpanded by remember { mutableStateOf(false) }

    val archetype = activeWorld?.worldArchetype ?: WorldArchetype.ADVENTURE_ISLAND
    val primaryHex = activeWorld?.primaryHex ?: archetype.defaultPrimaryHex
    val accentHex = activeWorld?.accentHex ?: archetype.defaultAccentHex
    val exploredSet = remember(activeWorld) { activeWorld?.exploredZones?.toSet() ?: emptySet() }

    Box(modifier = modifier.fillMaxSize()) {
        // FULL-BLEED 3D INTERACTIVE WORLD (PROTAGONIST!)
        Interactive3DWorldScene(
            archetype = archetype,
            primaryHex = primaryHex,
            accentHex = accentHex,
            exploredZones = exploredSet,
            highQuality3d = profile.highQuality3d,
            onZoneSelected = onZoneSelected,
            onProfessorTapped = onProfessorTapped,
            modifier = Modifier.fillMaxSize()
        )

        // TOP COMPACT EXPLORER HUD (Avatar Riccardo, Level, XP, Active Topic, Settings)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Explorer Avatar + Level + XP pill
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MidnightVoid.copy(alpha = 0.78f))
                        .border(1.2.dp, GoldReward.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_riccardo_avatar),
                        contentDescription = "Avatar di ${profile.explorerName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .border(2.dp, LuminousCyan, CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = profile.explorerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = StarlightWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = GoldReward,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = "LV.${profile.level} · ${profile.xp} XP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = GoldReward
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (profile.xpInCurrentLevel / 200f).coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = GoldReward,
                            trackColor = RoyalIndigoSurface
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                // Settings / Parent quick button
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MidnightVoid.copy(alpha = 0.78f))
                        .border(1.dp, SubtleOutline, CircleShape)
                        .testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Impostazioni e Area Genitore",
                        tint = StarlightWhite
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Active World / Topic Selector Banner
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MidnightVoid.copy(alpha = 0.82f),
                                        parseHexColor(primaryHex, ElectricBlue).copy(alpha = 0.32f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                parseHexColor(accentHex, LuminousCyan).copy(alpha = 0.55f),
                                RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                if (worlds.isNotEmpty()) worldMenuExpanded = true else onOpenUpload()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("active_world_selector"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = (activeWorld?.subject?.uppercase() ?: archetype.displayName.uppercase()) +
                                    if (activeWorld != null) " · ${activeWorld.masteryPercent}%" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = LuminousCyan
                            )
                            Text(
                                text = activeWorld?.title ?: "Carica il tuo primo capitolo!",
                                style = MaterialTheme.typography.titleMedium,
                                color = StarlightWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (worlds.isNotEmpty()) Icons.Default.KeyboardArrowDown else Icons.Default.AddPhotoAlternate,
                            contentDescription = "Cambia mondo",
                            tint = GoldReward,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = worldMenuExpanded,
                        onDismissRequest = { worldMenuExpanded = false },
                        modifier = Modifier.background(DeepNightBlue)
                    ) {
                        worlds.forEach { w ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(w.title, color = StarlightWhite, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${w.subject} · ${w.worldArchetype.displayName}" +
                                                if (w.sourceType == "DEMO_SAMPLE") " (Demo)" else "",
                                            color = MistBlueText,
                                            fontSize = 11.sp
                                        )
                                    }
                                },
                                onClick = {
                                    worldMenuExpanded = false
                                    onSelectWorld(w.id)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AddPhotoAlternate, null, tint = LuminousCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Carica nuove pagine / PDF", color = LuminousCyan, fontWeight = FontWeight.Bold)
                                }
                            },
                            onClick = {
                                worldMenuExpanded = false
                                onOpenUpload()
                            }
                        )
                    }
                }
            }
        }

        // BOTTOM OVERLAY: Prompt to upload if no world yet, OR sleek quick-portal strip for one-hand mobile access!
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 34.dp)
        ) {
            if (activeWorld == null) {
                GameGlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenUpload)
                        .testTag("home_first_upload_cta"),
                    accentBorder = GoldReward.copy(alpha = 0.75f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(ElectricBlue, MysticViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = GoldReward,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Crea il tuo primo Mondo 3D!",
                                style = MaterialTheme.typography.titleMedium,
                                color = StarlightWhite
                            )
                            Text(
                                text = "Tocca qui o entra nel Laboratorio per caricare foto o PDF del libro.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistBlueText
                            )
                        }
                    }
                }
            } else {
                // Quick-jump chips mirroring the 7 3D island buildings for effortless one-hand tapping
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorldZone.entries.forEach { zone ->
                        val zColor = parseHexColor(zone.accentHex, LuminousCyan)
                        val visited = exploredSet.contains(zone.key)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(MidnightVoid.copy(alpha = 0.80f))
                                .border(
                                    width = 1.dp,
                                    color = if (visited) EmeraldSuccess else zColor.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { onZoneSelected(zone) }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("quick_zone_${zone.key.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (visited) EmeraldSuccess else zColor)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = zone.shortTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = StarlightWhite
                            )
                        }
                    }
                }
            }
        }
    }
}
