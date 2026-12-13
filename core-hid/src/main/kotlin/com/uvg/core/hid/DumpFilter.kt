package com.uvg.core.hid

/** Lọc đầu ra rất dài của dumpsys/getevent: chỉ giữ các đoạn quanh dòng có [needle]. */
object DumpFilter {
    /** Trả về chuỗi rỗng nếu không có dòng nào chứa [needle]. */
    fun extractBlocks(text: String, needle: String, linesAfter: Int, maxLines: Int): String {
        val lines = text.lines()
        val picked = java.util.TreeSet<Int>()
        for ((i, l) in lines.withIndex()) {
            if (needle in l) for (j in i..minOf(lines.lastIndex, i + linesAfter)) picked.add(j)
        }
        if (picked.isEmpty()) return ""
        val out = StringBuilder()
        var prev = -2
        var count = 0
        for (i in picked) {
            if (count >= maxLines) { out.appendLine("... (đã cắt bớt)"); break }
            if (prev >= 0 && i != prev + 1) out.appendLine("   ...")
            out.appendLine(lines[i].trimEnd())
            prev = i
            count++
        }
        return out.toString()
    }
}
