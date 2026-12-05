package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConceptEdge
import com.example.data.model.ConceptNode
import com.example.data.model.StudyWorld
import com.example.ui.theme.AmberHint
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CosmicBackdrop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GameGlassPanel
import com.example.ui.theme.GameTopBar
import com.example.ui.theme.GlowActionButton
import com.example.ui.theme.GoldReward
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.SubtleOutline

/**
 * Deep 4-Level Visual Tree Concept Map (Tier 0 -> Tier 1 -> Tier 2 -> Tier 3):
 * - Draws real graphical tree trunk, vertical spines, and L-shaped branch connectors with node joints
 * - Distinct color-coded branches per chapter for instant visual memory
 * - Expand/collapse at every branch level (Tier 1 and Tier 2)
 * - Pinned top inspector with full explanation, concrete book example, audio read-aloud, "Spiegami", and "Domandina"
 */
@Composable
fun ConceptMapScreen(
    world: StudyWorld?,
    conceptNodes: List<ConceptNode> = world?.conceptNodes.orEmpty(),
    conceptEdges: List<ConceptEdge> = world?.conceptEdges.orEmpty(),
    generatingExtra: Boolean = false,
    onNodeFocused: (ConceptNode) -> Unit,
    onListenNode: (String) -> Unit,
    onAskProfessorAboutNode: (ConceptNode) -> Unit,
    onQuizNode: (ConceptNode) -> Unit,
    onDeepenMap: () -> Unit = {},
    onOpenUpload: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val nodes = conceptNodes
    val edges = conceptEdges
    var selectedNode by remember(world?.id, nodes.size) { mutableStateOf(nodes.firstOrNull()) }
    val expandedNodes = remember(world?.id) { mutableStateMapOf<String, Boolean>() }
    var animatingTree by remember(world?.id) { mutableStateOf(false) }
    var revealedBranches by remember(world?.id, nodes.size) { mutableIntStateOf(Int.MAX_VALUE) }

    val rootNode = remember(nodes) { nodes.firstOrNull { it.tier == 0 } ?: nodes.firstOrNull() }
    val childrenByParent = remember(nodes, rootNode) {
        val map = mutableMapOf<String, MutableList<ConceptNode>>()
        nodes.forEach { n ->
            if (n.id != rootNode?.id) {
                val pId = n.parentId.ifBlank { rootNode?.id.orEmpty() }
                map.getOrPut(pId) { mutableListOf() }.add(n)
            }
        }
        map
    }

    val tier1Nodes = remember(nodes, rootNode, childrenByParent) {
        val direct = rootNode?.let { childrenByParent[it.id].orEmpty() }.orEmpty()
        if (direct.isNotEmpty()) direct
        else nodes.filter { it.id != rootNode?.id && it.tier == 1 }
            .ifEmpty { nodes.filter { it.id != rootNode?.id } }
    }

    // Progressive step-by-step animated reveal of the concept tree!
    LaunchedEffect(animatingTree, tier1Nodes.size) {
        if (animatingTree) {
            revealedBranches = 0
            for (step in 1..tier1Nodes.size) {
                delay(550L)
                revealedBranches = step
            }
            animatingTree = false
        }
    }

    val visibleTier1Nodes = if (revealedBranches >= tier1Nodes.size) tier1Nodes else tier1Nodes.take(revealedBranches)

    val maxTier = remember(nodes) { (nodes.maxOfOrNull { it.tier } ?: 0) + 1 }

    val relationLookup: (String, String) -> String = remember(edges) {
        { fromId, toId ->
            edges.firstOrNull { it.fromId == fromId && it.toId == toId }?.relationLabel
                ?.takeIf { it.isNotBlank() } ?: "comprende"
        }
    }

    val branchPalette = remember {
        listOf(
            MysticViolet,
            ElectricBlue,
            EmeraldSuccess,
            AmberHint,
            CoralAlert,
            LuminousCyan
        )
    }

    CosmicBackdrop(primaryGlow = MysticViolet, accentGlow = LuminousCyan) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            GameTopBar(
                title = "Mappa ad Albero",
                subtitle = if (nodes.isNotEmpty()) {
                    "${world?.title.orEmpty()} · ${nodes.size} nodi · $maxTier livelli"
                } else {
                    world?.title ?: "Navigazione gerarchica ad albero"
                },
                accentColor = MysticViolet,
                onBack = onBack
            )

            if (world == null || nodes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GameGlassPanel(accentBorder = MysticViolet.copy(alpha = 0.5f)) {
                        Text("Nessuna mappa disponibile", style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
                        Spacer(Modifier.height(6.dp))
                        Text("Carica un PDF o delle foto per generare la mappa concettuale ad albero.", color = MistBlueText)
                        Spacer(Modifier.height(14.dp))
                        GlowActionButton(
                            text = "Carica materiale",
                            icon = Icons.Default.UploadFile,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onOpenUpload
                        )
                    }
                }
            } else {
                // PINNED Explanation Inspector at the top (stays visible while scrolling the tree!)
                selectedNode?.let { node ->
                    val tierColor = when (node.tier) {
                        0 -> ElectricBlue
                        1 -> MysticViolet
                        2 -> EmeraldSuccess
                        else -> AmberHint
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        GameGlassPanel(accentBorder = tierColor.copy(alpha = 0.85f)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 215.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(node.emoji.ifBlank { "🌿" }, fontSize = 24.sp)
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = when (node.tier) {
                                                    0 -> "RADICE · TEMA CENTRALE"
                                                    1 -> "LIVELLO 1 · RAMO PRINCIPALE"
                                                    2 -> "LIVELLO 2 · SOTTO-CONCETTO"
                                                    else -> "LIVELLO 3 · DETTAGLIO APPROFONDITO"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tierColor,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = node.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = StarlightWhite,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        onListenNode("${node.label}. ${node.explanation}. ${node.example}")
                                    }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Ascolta",
                                            tint = tierColor
                                        )
                                    }
                                }
                                if (node.explanation.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = node.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StarlightWhite
                                    )
                                }
                                if (node.example.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(GoldReward.copy(alpha = 0.14f))
                                            .padding(8.dp)
                                    ) {
                                        Text(
                                            text = "💡 Esempio: ${node.example}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GoldReward,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onAskProfessorAboutNode(node) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, null, tint = GoldReward, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Spiegami", color = GoldReward)
                                    }
                                    OutlinedButton(
                                        onClick = { onQuizNode(node) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Quiz, null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Domandina", color = EmeraldSuccess)
                                    }
                                }
                            }
                        }
                    }
                }

                // Visual Hierarchical Tree below the pinned inspector
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 110.dp)
                ) {
                    // Action Strip: Deepen 4-level tree + Expand/Collapse All
                    item(key = "tree_controls") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlowActionButton(
                                text = if (generatingExtra) "Espando albero..." else "Approfondisci albero",
                                icon = Icons.Default.AccountTree,
                                enabled = !generatingExtra,
                                modifier = Modifier.weight(1.35f),
                                onClick = onDeepenMap
                            )
                            val expandableIds = nodes.filter { childrenByParent[it.id]?.isNotEmpty() == true && it.id != rootNode?.id }
                                .map { it.id }
                            val allExpanded = expandableIds.all { expandedNodes[it] ?: true }
                            OutlinedButton(
                                onClick = {
                                    val next = !allExpanded
                                    expandableIds.forEach { expandedNodes[it] = next }
                                },
                                modifier = Modifier.weight(0.85f)
                            ) {
                                Text(
                                    text = if (allExpanded) "Comprimi" else "Espandi",
                                    color = ElectricBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = { animatingTree = true },
                                enabled = !animatingTree && tier1Nodes.isNotEmpty()
                            ) {
                                Text(
                                    text = if (animatingTree) "▶ ..." else "▶ Anima",
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (generatingExtra) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MysticViolet.copy(alpha = 0.14f))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MysticViolet)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Sto generando l'albero approfondito a 4 livelli su tutti i paragrafi...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StarlightWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // ROOT NODE (Tier 0) with downward trunk stem
                    rootNode?.let { root ->
                        item(key = "root_${root.id}") {
                            val isSelected = selectedNode?.id == root.id
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(ElectricBlue.copy(alpha = if (isSelected) 0.24f else 0.14f))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.5.dp,
                                            color = ElectricBlue,
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .clickable {
                                            selectedNode = root
                                            onNodeFocused(root)
                                        }
                                        .padding(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(ElectricBlue),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(root.emoji.ifBlank { "🌳" }, fontSize = 22.sp)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "RADICE DELL'ALBERO · ${tier1Nodes.size} RAMI",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ElectricBlue,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = root.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = StarlightWhite,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                                // Short trunk connector descending from root into Tier 1 spine
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .drawBehind {
                                            val trunkX = 14.dp.toPx()
                                            drawLine(
                                                color = ElectricBlue.copy(alpha = 0.7f),
                                                start = Offset(trunkX, 0f),
                                                end = Offset(trunkX, size.height),
                                                strokeWidth = 3.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                        }
                                )
                            }
                        }
                    }

                    // TIER 1 BRANCHES -> TIER 2 SUB-BRANCHES -> TIER 3 LEAVES (True Tree Connectors!)
                    itemsIndexed(visibleTier1Nodes, key = { _, branch -> branch.id }) { branchIdx, branch ->
                        val branchColor = branchPalette[branchIdx % branchPalette.size]
                        val isLastTier1 = branchIdx == visibleTier1Nodes.lastIndex
                        val tier2Children = childrenByParent[branch.id].orEmpty()
                        val isTier1Expanded = expandedNodes[branch.id] ?: true
                        val isBranchSelected = selectedNode?.id == branch.id
                        val relFromRoot = rootNode?.let { relationLookup(it.id, branch.id) } ?: "comprende"

                        // Tier 1 row connected to the root vertical trunk line
                        TreeConnectorRow(
                            lineColor = ElectricBlue.copy(alpha = 0.65f),
                            dotColor = branchColor,
                            isLastSibling = isLastTier1,
                            indentDp = 28,
                            strokeWidthDp = 2.8f,
                            bottomSpacingDp = 12
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(RoyalIndigoSurface)
                                    .border(
                                        width = if (isBranchSelected) 2.2.dp else 1.4.dp,
                                        color = if (isBranchSelected) branchColor else branchColor.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                // Tier 1 Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedNode = branch
                                            onNodeFocused(branch)
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(branchColor.copy(alpha = 0.16f))
                                            .border(1.5.dp, branchColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(branch.emoji.ifBlank { "🌿" }, fontSize = 17.sp)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "↳ $relFromRoot",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = branchColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (tier2Children.isNotEmpty()) {
                                                Spacer(Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(branchColor.copy(alpha = 0.14f))
                                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = "${tier2Children.size} rami",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = branchColor,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = branch.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = StarlightWhite,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    if (tier2Children.isNotEmpty()) {
                                        IconButton(
                                            onClick = { expandedNodes[branch.id] = !isTier1Expanded },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isTier1Expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = "Espandi ramo",
                                                tint = branchColor
                                            )
                                        }
                                    }
                                }

                                if (branch.explanation.isNotBlank()) {
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = branch.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MistBlueText,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // TIER 2 SUB-TREE (connected with colored tree branches!)
                                AnimatedVisibility(visible = isTier1Expanded && tier2Children.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                    ) {
                                        tier2Children.forEachIndexed { t2Idx, t2Node ->
                                            val isLastT2 = t2Idx == tier2Children.lastIndex
                                            val tier3Leaves = childrenByParent[t2Node.id].orEmpty()
                                            val isT2Expanded = expandedNodes[t2Node.id] ?: true
                                            val isT2Selected = selectedNode?.id == t2Node.id
                                            val relT2 = relationLookup(branch.id, t2Node.id)

                                            TreeConnectorRow(
                                                lineColor = branchColor.copy(alpha = 0.65f),
                                                dotColor = branchColor,
                                                isLastSibling = isLastT2,
                                                indentDp = 22,
                                                strokeWidthDp = 2.2f,
                                                bottomSpacingDp = 8
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(
                                                            if (isT2Selected) branchColor.copy(alpha = 0.14f)
                                                            else MidnightVoid.copy(alpha = 0.78f)
                                                        )
                                                        .border(
                                                            width = if (isT2Selected) 1.8.dp else 1.dp,
                                                            color = if (isT2Selected) branchColor else SubtleOutline,
                                                            shape = RoundedCornerShape(14.dp)
                                                        )
                                                        .padding(10.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                selectedNode = t2Node
                                                                onNodeFocused(t2Node)
                                                            },
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(t2Node.emoji.ifBlank { "🔹" }, fontSize = 16.sp)
                                                        Spacer(Modifier.width(7.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = relT2.uppercase(),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = branchColor,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 10.sp
                                                            )
                                                            Text(
                                                                text = t2Node.label,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = StarlightWhite,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        if (tier3Leaves.isNotEmpty()) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .background(branchColor.copy(alpha = 0.14f))
                                                                    .clickable { expandedNodes[t2Node.id] = !isT2Expanded }
                                                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = "${tier3Leaves.size}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = branchColor,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                Icon(
                                                                    imageVector = if (isT2Expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                                    contentDescription = "Dettagli",
                                                                    tint = branchColor,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    if (t2Node.explanation.isNotBlank()) {
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = t2Node.explanation,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MistBlueText,
                                                            maxLines = 4,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    if (t2Node.example.isNotBlank() && tier3Leaves.isEmpty()) {
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = "💡 ${t2Node.example}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = GoldReward,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }

                                                    // TIER 3 LEAF DETAILS (Level 4 of the tree!)
                                                    AnimatedVisibility(visible = isT2Expanded && tier3Leaves.isNotEmpty()) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(top = 7.dp)
                                                        ) {
                                                            tier3Leaves.forEachIndexed { t3Idx, leaf ->
                                                                val isLastLeaf = t3Idx == tier3Leaves.lastIndex
                                                                val isLeafSelected = selectedNode?.id == leaf.id
                                                                val relLeaf = relationLookup(t2Node.id, leaf.id)

                                                                TreeConnectorRow(
                                                                    lineColor = GoldReward.copy(alpha = 0.72f),
                                                                    dotColor = GoldReward,
                                                                    isLastSibling = isLastLeaf,
                                                                    indentDp = 18,
                                                                    strokeWidthDp = 1.8f,
                                                                    bottomSpacingDp = 6
                                                                ) {
                                                                    Column(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .clip(RoundedCornerShape(11.dp))
                                                                            .background(
                                                                                if (isLeafSelected) GoldReward.copy(alpha = 0.18f)
                                                                                else RoyalIndigoSurface.copy(alpha = 0.95f)
                                                                            )
                                                                            .border(
                                                                                width = if (isLeafSelected) 1.6.dp else 1.dp,
                                                                                color = if (isLeafSelected) GoldReward else GoldReward.copy(alpha = 0.35f),
                                                                                shape = RoundedCornerShape(11.dp)
                                                                            )
                                                                            .clickable {
                                                                                selectedNode = leaf
                                                                                onNodeFocused(leaf)
                                                                            }
                                                                            .padding(8.dp)
                                                                    ) {
                                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                                            Text(leaf.emoji.ifBlank { "🍃" }, fontSize = 14.sp)
                                                                            Spacer(Modifier.width(5.dp))
                                                                            Text(
                                                                                text = leaf.label,
                                                                                style = MaterialTheme.typography.labelMedium,
                                                                                color = StarlightWhite,
                                                                                fontWeight = FontWeight.Bold,
                                                                                modifier = Modifier.weight(1f)
                                                                            )
                                                                            Text(
                                                                                text = relLeaf,
                                                                                style = MaterialTheme.typography.labelSmall,
                                                                                color = GoldReward,
                                                                                fontSize = 10.sp
                                                                            )
                                                                        }
                                                                        if (leaf.explanation.isNotBlank()) {
                                                                            Spacer(Modifier.height(3.dp))
                                                                            Text(
                                                                                text = leaf.explanation,
                                                                                style = MaterialTheme.typography.bodySmall,
                                                                                color = MistBlueText,
                                                                                fontSize = 12.sp,
                                                                                maxLines = 4,
                                                                                overflow = TextOverflow.Ellipsis
                                                                            )
                                                                        }
                                                                        if (leaf.example.isNotBlank()) {
                                                                            Spacer(Modifier.height(3.dp))
                                                                            Text(
                                                                                text = "💡 ${leaf.example}",
                                                                                style = MaterialTheme.typography.labelSmall,
                                                                                color = GoldReward,
                                                                                fontWeight = FontWeight.SemiBold,
                                                                                maxLines = 2,
                                                                                overflow = TextOverflow.Ellipsis
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Draws a clean graphical tree branch connector (vertical trunk + horizontal arm + joint dot)
 * to the left of each child node, creating a genuine visual tree hierarchy!
 */
@Composable
private fun TreeConnectorRow(
    lineColor: Color,
    dotColor: Color,
    isLastSibling: Boolean,
    indentDp: Int,
    strokeWidthDp: Float,
    bottomSpacingDp: Int,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val spineX = (indentDp * 0.5f).dp.toPx()
                val armEndX = indentDp.dp.toPx() - 2.dp.toPx()
                val jointY = 22.dp.toPx().coerceAtMost(size.height * 0.5f)
                val strokePx = strokeWidthDp.dp.toPx()

                // Vertical spine line (stops at jointY if this is the last sibling, continues down otherwise)
                drawLine(
                    color = lineColor,
                    start = Offset(spineX, 0f),
                    end = Offset(spineX, if (isLastSibling) jointY else size.height),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                // Horizontal branch arm connecting spine to node card
                drawLine(
                    color = lineColor,
                    start = Offset(spineX, jointY),
                    end = Offset(armEndX, jointY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                // Bright joint dot at the branch connection
                drawCircle(
                    color = dotColor,
                    radius = (strokeWidthDp + 1.5f).dp.toPx(),
                    center = Offset(spineX, jointY)
                )
            }
            .padding(start = indentDp.dp, bottom = bottomSpacingDp.dp)
    ) {
        content()
    }
}
