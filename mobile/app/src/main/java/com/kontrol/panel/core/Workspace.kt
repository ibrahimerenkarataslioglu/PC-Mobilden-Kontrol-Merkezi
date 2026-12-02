package com.kontrol.panel.core

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class BlockType(val label: String, val icon: String) {
    TEXT("Metin", "•"),
    HEADING("Başlık", "H"),
    TODO("Görev", "✓"),
    BULLET("Madde", "◦"),
    QUOTE("Alıntı", "❝"),
    DIVIDER("Ayırıcı", "—")
}

data class Block(
    val id: String = UUID.randomUUID().toString(),
    val type: BlockType = BlockType.TEXT,
    var text: String = "",
    var done: Boolean = false
)

data class Page(
    val id: String = UUID.randomUUID().toString(),
    var title: String = "Başlıksız",
    var icon: String = "📄",
    val blocks: MutableList<Block> = mutableListOf()
)

/**
 * Notion benzeri çalışma alanı: sayfalar + bloklar (başlık, metin, görev, liste...).
 * Tüm veri telefonun içinde kalır, dosyaya (workspace.json) otomatik yazılır.
 */
class WorkspaceRepo(context: Context) {

    private val file = File(context.filesDir, "workspace.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var saveJob: kotlinx.coroutines.Job? = null

    val pages = MutableStateFlow<List<Page>>(emptyList())
    val activeId = MutableStateFlow<String?>(null)

    /**
     * İçerik (varlık) değişiklikleri aynı nesne üzerinden yapıldığı için
     * MutableStateFlow eşitlik kontrolünde görmeyebilir; bu sayaç her
     * değişiklikte artar ve Compose ekranı yeniden çizer.
     */
    val rev = MutableStateFlow(0)
    private fun touch() { rev.value++ }

    init {
        load()
        if (pages.value.isEmpty()) seed()
        activeId.value = pages.value.firstOrNull()?.id
    }

    private fun seed() {
        val page = Page(title = "Günlük", icon = "📝").apply {
            blocks.add(Block(type = BlockType.HEADING, text = "Bugün"))
            blocks.add(Block(type = BlockType.TODO, text = "PC sunucusunu başlat"))
            blocks.add(Block(type = BlockType.TODO, text = "Telefonu kabloyla bağla", done = true))
            blocks.add(Block(type = BlockType.TEXT, text = "Yeni fikirlerini buraya yaz…"))
        }
        val tasks = Page(title = "Görevler", icon = "✅").apply {
            blocks.add(Block(type = BlockType.TODO, text = "Proje teslimi"))
            blocks.add(Block(type = BlockType.TODO, text = "Alışveriş: kahve"))
        }
        pages.value = listOf(page, tasks)
        save()
    }

    // ---------------------------------------------------------------- I/O
    private fun load() {
        runCatching {
            if (!file.exists()) return
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val arr = root.optJSONArray("pages") ?: return
            val list = ArrayList<Page>()
            for (i in 0 until arr.length()) {
                val p = arr.getJSONObject(i)
                val page = Page(
                    id = p.optString("id"),
                    title = p.optString("title"),
                    icon = p.optString("icon", "📄")
                )
                val bl = p.optJSONArray("blocks")
                if (bl != null) {
                    for (j in 0 until bl.length()) {
                        val b = bl.getJSONObject(j)
                        val type = runCatching { BlockType.valueOf(b.optString("type")) }
                            .getOrDefault(BlockType.TEXT)
                        page.blocks.add(
                            Block(
                                id = b.optString("id"),
                                type = type,
                                text = b.optString("text"),
                                done = b.optBoolean("done", false)
                            )
                        )
                    }
                }
                list.add(page)
            }
            pages.value = list
        }
    }

    fun save() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(300)
            runCatching {
                val root = JSONObject()
                val arr = JSONArray()
                pages.value.forEach { p ->
                    val po = JSONObject().put("id", p.id).put("title", p.title).put("icon", p.icon)
                    val ba = JSONArray()
                    p.blocks.forEach { b ->
                        ba.put(
                            JSONObject()
                                .put("id", b.id).put("type", b.type.name)
                                .put("text", b.text).put("done", b.done)
                        )
                    }
                    po.put("blocks", ba)
                    arr.put(po)
                }
                root.put("pages", arr)
                file.writeText(root.toString(), Charsets.UTF_8)
            }
        }
    }

    private fun mutate(fn: (MutableList<Page>) -> Unit) {
        val cur = ArrayList(pages.value)
        fn(cur)
        pages.value = cur
        touch()
        save()
    }

    // ------------------------------------------------------------ eylemler
    fun addPage(icon: String = "📄", title: String = "Yeni sayfa"): String {
        val p = Page(title = title, icon = icon)
        mutate { it.add(p) }
        activeId.value = p.id
        return p.id
    }

    fun deletePage(id: String) = mutate { list ->
        list.removeAll { it.id == id }
        if (activeId.value == id) activeId.value = list.firstOrNull()?.id
    }

    fun setActive(id: String) { activeId.value = id }

    fun updateTitle(id: String, title: String) {
        mutate { list ->
            list.find { it.id == id }?.title = title.ifEmpty { "Başlıksız" }
        }
    }

    fun updateIcon(id: String, icon: String) {
        mutate { list -> list.find { it.id == id }?.icon = icon }
    }

    fun addBlock(pageId: String, type: BlockType, index: Int? = null) {
        mutate { list ->
            val page = list.find { it.id == pageId } ?: return@mutate
            val b = Block(type = type, text = if (type == BlockType.HEADING) "Başlık" else "")
            if (index == null || index < 0 || index > page.blocks.size) page.blocks.add(b)
            else page.blocks.add(index, b)
        }
    }

    fun updateBlock(pageId: String, blockId: String, text: String) {
        pages.value.find { it.id == pageId }?.blocks?.find { it.id == blockId }?.text = text
        touch()
        save()
    }

    fun toggleBlock(pageId: String, blockId: String) {
        pages.value.find { it.id == pageId }?.blocks?.find { it.id == blockId }?.let {
            it.done = !it.done
        }
        touch()
        save()
    }

    fun deleteBlock(pageId: String, blockId: String) {
        mutate { list ->
            list.find { it.id == pageId }?.blocks?.removeAll { it.id == blockId }
        }
    }

    fun duplicateBlock(pageId: String, blockId: String) {
        mutate { list ->
            val page = list.find { it.id == pageId } ?: return@mutate
            val i = page.blocks.indexOfFirst { it.id == blockId }
            if (i >= 0) {
                val src = page.blocks[i]
                page.blocks.add(i + 1, src.copy(id = UUID.randomUUID().toString()))
            }
        }
    }

    fun moveBlock(pageId: String, blockId: String, up: Boolean) {
        mutate { list ->
            val page = list.find { it.id == pageId } ?: return@mutate
            val i = page.blocks.indexOfFirst { it.id == blockId }
            val j = if (up) i - 1 else i + 1
            if (i >= 0 && j in page.blocks.indices) {
                val tmp = page.blocks[i]
                page.blocks[i] = page.blocks[j]
                page.blocks[j] = tmp
            }
        }
    }

    fun activePage(): Page? = pages.value.find { it.id == activeId.value }
}
