package com.sggg5.wereadvr.content

import android.text.Html
import org.w3c.dom.Element
import java.io.*
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

interface TextSource { fun read(): String }
class TxtSource(private val input: InputStream) : TextSource {
    override fun read() = input.use { limited(it, 10000000).toString(Charsets.UTF_8).removePrefix("\uFEFF") }
}
class EpubSource(private val input: InputStream) : TextSource {
    override fun read(): String {
        val entries = mutableMapOf<String, ByteArray>(); var total = 0
        ZipInputStream(input).use { zip ->
            var count = 0
            while (true) {
                val e = zip.nextEntry ?: break
                require(++count <= 4096) { "EPUB 包含过多文件" }
                if (!e.isDirectory) {
                    val data = limited(zip, 10000000); total += data.size
                    require(total <= 30000000) { "EPUB 超过大小限制" }
                    require(entries.put(normalize(e.name), data) == null) { "EPUB 包含重复路径" }
                }
                zip.closeEntry()
            }
        }
        require(!entries.containsKey("META-INF/encryption.xml")) { "不支持加密或受保护的 EPUB" }
        val root = xml(entries["META-INF/container.xml"] ?: error("缺少 EPUB 容器文件"))
        val nodes = root.getElementsByTagNameNS("*", "rootfile")
        require(nodes.length > 0) { "缺少 EPUB 内容清单" }
        val opfPath = normalize((nodes.item(0) as Element).getAttribute("full-path"))
        val opf = xml(entries[opfPath] ?: error("EPUB 清单不存在"))
        val prefix = opfPath.substringBeforeLast('/', ""); val manifest = mutableMapOf<String, String>()
        val items = opf.getElementsByTagNameNS("*", "item")
        for (i in 0 until items.length) {
            val e = items.item(i) as Element
            if (e.getAttribute("media-type") in listOf("application/xhtml+xml", "text/html")) {
                val href = android.net.Uri.decode(e.getAttribute("href").substringBefore('#'))
                manifest[e.getAttribute("id")] = normalize(if (prefix.isEmpty()) href else "$prefix/$href")
            }
        }
        val refs = opf.getElementsByTagNameNS("*", "itemref"); val out = StringBuilder()
        for (i in 0 until refs.length) {
            val ref = refs.item(i) as Element
            if (ref.getAttribute("linear") == "no") continue
            val path = manifest[ref.getAttribute("idref")] ?: continue
            val bytes = entries[path] ?: error("EPUB 章节缺失")
            out.append(Html.fromHtml(bytes.toString(Charsets.UTF_8), Html.FROM_HTML_MODE_LEGACY)).append("\n\n")
        }
        require(out.isNotBlank()) { "EPUB 没有可读取的正文" }
        return out.toString()
    }
}
private fun normalize(path: String): String {
    require(!path.startsWith('/') && !path.contains('\\') && !path.contains(':')) { "无效 EPUB 路径" }
    val parts = mutableListOf<String>()
    for (part in path.split('/')) when (part) {
        "", "." -> Unit
        ".." -> { require(parts.isNotEmpty()) { "无效 EPUB 路径" }; parts.removeAt(parts.lastIndex) }
        else -> parts.add(part)
    }
    return parts.joinToString("/")
}
private fun xml(data: ByteArray) = DocumentBuilderFactory.newInstance().apply {
    isNamespaceAware = true
    setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    setFeature("http://xml.org/sax/features/external-general-entities", false)
    setFeature("http://xml.org/sax/features/external-parameter-entities", false)
}.newDocumentBuilder().parse(ByteArrayInputStream(data))
private fun limited(input: InputStream, limit: Int): ByteArray {
    val out = ByteArrayOutputStream(); val buf = ByteArray(8192); var total = 0
    while (true) { val n = input.read(buf); if (n < 0) break; total += n; require(total <= limit) { "文件过大" }; out.write(buf, 0, n) }
    return out.toByteArray()
}
class TextPaginator(text: String, pageCodePoints: Int = 350) {
    val pages: List<String>
    init {
        require(pageCodePoints > 0)
        val result = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            var end = start
            var characters = 0
            var lineBreaks = 0
            while (end < text.length && characters < pageCodePoints && lineBreaks < 10) {
                val codePoint = text.codePointAt(end)
                end += Character.charCount(codePoint)
                characters++
                if (codePoint == 10) lineBreaks++
            }
            result.add(text.substring(start, end))
            start = end
        }
        pages = result.ifEmpty { listOf("") }
    }
}
