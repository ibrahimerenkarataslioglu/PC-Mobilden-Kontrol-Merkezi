package com.kontrol.panel.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kontrol.panel.core.Block
import com.kontrol.panel.core.BlockType
import com.kontrol.panel.core.Page
import com.kontrol.panel.core.WorkspaceRepo
import com.kontrol.panel.ui.components.GlassCard
import com.kontrol.panel.ui.theme.Accent
import com.kontrol.panel.ui.theme.Accent2
import com.kontrol.panel.ui.theme.Good
import com.kontrol.panel.ui.theme.Pink
import com.kontrol.panel.ui.theme.Stroke
import com.kontrol.panel.ui.theme.Surface1
import com.kontrol.panel.ui.theme.Surface2
import com.kontrol.panel.ui.theme.TextPrimary
import com.kontrol.panel.ui.theme.TextSecondary

private val EMOJIS = listOf("📄", "📝", "✅", "🎯", "💡", "📚", "💼", "🚀", "🧠", "🛒", "🏋️", "🌍", "💰", "🎧", "🏠")

@Composable
fun WorkspaceScreen(repo: WorkspaceRepo) {
    val pages by repo.pages.collectAsState()
    val activeId by repo.activeId.collectAsState()
    val rev by repo.rev.collectAsState()
    // içerik (metin/checkbox) değiştiğinde ekranı yeniden çizer
    LaunchedEffect(rev) { }
    val page = pages.find { it.id == activeId } ?: pages.firstOrNull()
    var showIcons = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        // --------------------------------------------------- sayfa sekmeleri
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(pages, key = { it.id }) { p ->
                val active = p.id == page?.id
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) Accent.copy(alpha = 0.16f) else Surface1)
                        .border(
                            1.dp,
                            if (active) Accent.copy(alpha = 0.6f) else Stroke,
                            RoundedCornerShape(50)
                        )
                        .clickable { repo.setActive(p.id) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(p.icon, fontSize = 14.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        p.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Accent else TextSecondary,
                        maxLines = 1
                    )
                }
            }
            item {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Surface2)
                        .border(1.dp, Stroke, RoundedCornerShape(50))
                        .clickable { repo.addPage() }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, null, tint = Accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Yeni sayfa", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                }
            }
        }

        if (page == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Sağ üstteki + ile ilk sayfayı oluştur", color = TextSecondary)
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // --------------------------------------------------- sayfa başlığı
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        page.icon,
                        fontSize = 34.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showIcons.value = !showIcons.value }
                            .padding(4.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    TextField(
                        value = page.title,
                        onValueChange = { repo.updateTitle(page.id, it) },
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            color = TextPrimary, fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = transparentColors()
                    )
                    IconButton(onClick = { repo.deletePage(page.id) }) {
                        Icon(Icons.Rounded.Delete, "Sayfayı sil", tint = TextSecondary)
                    }
                }
                if (showIcons.value) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(EMOJIS) { e ->
                            Text(
                                e, fontSize = 22.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        repo.updateIcon(page.id, e)
                                        showIcons.value = false
                                    }
                                    .padding(6.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            if (page.blocks.isEmpty()) {
                item {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text(
                            "Bu sayfa boş. Aşağıdaki tuşlarla blok ekle:\n" +
                                "• Metin — serbest not\n• Görev — yapılacaklar\n• Başlık — bölüm ayırıcı",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            itemsIndexed(page.blocks, key = { _, b -> b.id }) { index, block ->
                BlockRow(page.id, block, repo, index)
            }

            // ------------------------------------------------------ ekleme çubuğu
            item {
                Spacer(Modifier.height(10.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Blok ekle:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Spacer(Modifier.width(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(androidx.compose.foundation.rememberScrollState())
                        ) {
                            BlockType.entries.forEach { t ->
                                AddChip(t) { repo.addBlock(page.id, t) }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${page.blocks.size} blok",
                        style = MaterialTheme.typography.labelSmall, color = TextSecondary
                    )
                    Text(
                        "otomatik kaydedilir ✓",
                        style = MaterialTheme.typography.labelSmall, color = Good
                    )
                }
            }
        }
    }
}

@Composable
private fun AddChip(type: BlockType, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Surface2)
            .border(1.dp, Stroke, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(type.icon, fontSize = 12.sp, color = Accent2)
        Spacer(Modifier.width(5.dp))
        Text(type.label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
    }
}

@Composable
private fun BlockRow(pageId: String, block: Block, repo: WorkspaceRepo, index: Int) {
    val done = block.done
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            when (block.type) {
                BlockType.TODO -> {
                    Checkbox(
                        checked = done,
                        onCheckedChange = { repo.toggleBlock(pageId, block.id) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Accent, uncheckedColor = Stroke,
                            checkmarkColor = Color.Black
                        )
                    )
                    TextField(
                        value = block.text,
                        onValueChange = { repo.updateBlock(pageId, block.id, it) },
                        placeholder = { Text("Yapılacak…", color = TextSecondary) },
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = if (done) TextSecondary else TextPrimary,
                            textDecoration = if (done) TextDecoration.LineThrough else null
                        ),
                        colors = transparentColors()
                    )
                }
                BlockType.HEADING -> TextField(
                    value = block.text,
                    onValueChange = { repo.updateBlock(pageId, block.id, it) },
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        color = TextPrimary, fontWeight = FontWeight.Bold
                    ),
                    colors = transparentColors()
                )
                BlockType.QUOTE -> Row(Modifier.weight(1f)) {
                    Box(
                        Modifier
                            .width(3.dp)
                            .height(46.dp)
                            .background(Pink, RoundedCornerShape(4.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                    TextField(
                        value = block.text,
                        onValueChange = { repo.updateBlock(pageId, block.id, it) },
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = TextSecondary, fontStyle = FontStyle.Italic
                        ),
                        colors = transparentColors()
                    )
                }
                BlockType.BULLET -> Row(Modifier.weight(1f)) {
                    Text("•", color = Accent, fontSize = 20.sp, modifier = Modifier.padding(top = 12.dp))
                    Spacer(Modifier.width(6.dp))
                    TextField(
                        value = block.text,
                        onValueChange = { repo.updateBlock(pageId, block.id, it) },
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                        colors = transparentColors()
                    )
                }
                BlockType.DIVIDER -> Box(Modifier.weight(1f).padding(top = 20.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(Stroke, RoundedCornerShape(2.dp))
                    )
                }
                else -> TextField(
                    value = block.text,
                    onValueChange = { repo.updateBlock(pageId, block.id, it) },
                    placeholder = { Text("Not yaz…", color = TextSecondary) },
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                    colors = transparentColors()
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Row {
                    IconButton(onClick = { repo.moveBlock(pageId, block.id, true) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.KeyboardArrowUp, "Yukarı", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { repo.moveBlock(pageId, block.id, false) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Aşağı", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                Row {
                    IconButton(onClick = { repo.duplicateBlock(pageId, block.id) }, modifier = Modifier.size(28.dp)) {
                        Text("⧉", color = TextSecondary, fontSize = 13.sp)
                    }
                    IconButton(onClick = { repo.deleteBlock(pageId, block.id) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Delete, "Sil", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun transparentColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    cursorColor = Accent,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
