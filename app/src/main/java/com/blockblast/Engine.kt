package com.blockblast

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

const val N = 8

class Shape(val cells: List<Pair<Int, Int>>) {
    val h = cells.maxOf { it.first } + 1
    val w = cells.maxOf { it.second } + 1
}

val SHAPES: List<Shape> = listOf(
    "1", "11", "111", "1111", "11111",
    "1/1", "1/1/1", "1/1/1/1", "1/1/1/1/1",
    "11/11", "111/111/111",
    "10/11", "01/11", "11/10", "11/01",
    "100/100/111", "001/001/111", "111/100/100", "111/001/001",
    "010/111", "111/010", "10/11/10", "01/11/01",
    "110/011", "011/110", "01/11/10", "10/11/01",
    "11/11/11", "111/111"
).map { m ->
    Shape(m.split("/").flatMapIndexed { i, r ->
        r.mapIndexedNotNull { j, ch -> if (ch == '1') i to j else null }
    })
}

class Move(
    val gain: Int,
    val lines: Int,
    val combo: Int,
    val mult: Double,
    val tier: Int, // 0: bình thường, 1: Khá đấy, 2: Rất tốt, 3: Xuất sắc, 4: Bá khí, 5: Điên rồ / Thiên tài
    val perfect: Boolean,
    val cleared: List<Triple<Int, Int, Int>>,
    val clearedRows: List<Int>,
    val clearedCols: List<Int>
)

class Engine {
    val g = Array(N) { IntArray(N) }
    val tray = arrayOfNulls<Shape>(3)
    val col = IntArray(3)
    var score = 0
    var combo = 0
    var since = 0
    var over = false
    var dealId = 0

    fun reset() {
        g.forEach { it.fill(0) }
        score = 0
        combo = 0
        since = 0
        over = false
        lastDeal = emptySet()
        deal()
    }

    fun cp(b: Array<IntArray>) = Array(N) { b[it].clone() }

    fun put(b: Array<IntArray>, s: Shape, r: Int, c: Int, v: Int) {
        s.cells.forEach { (i, j) -> b[r + i][c + j] = v }
    }

    fun fits(b: Array<IntArray>, s: Shape, r: Int, c: Int) =
        s.cells.all { (i, j) -> r + i in 0 until N && c + j in 0 until N && b[r + i][c + j] == 0 }

    fun anyFit(s: Shape, b: Array<IntArray> = g): Boolean {
        for (r in 0..N - s.h) {
            for (c in 0..N - s.w) {
                if (fits(b, s, r, c)) return true
            }
        }
        return false
    }

    fun fullLines(b: Array<IntArray>): Pair<List<Int>, List<Int>> =
        (0 until N).filter { r -> b[r].all { it != 0 } } to (0 until N).filter { c -> b.all { it[c] != 0 } }

    fun clear(b: Array<IntArray>): Int {
        val (rows, cols) = fullLines(b)
        rows.forEach { b[it].fill(0) }
        cols.forEach { c -> b.forEach { it[c] = 0 } }
        return rows.size + cols.size
    }

    // Đếm số ô trống bị cô lập (4 phía bị chặn)
    fun holes(b: Array<IntArray>): Int {
        var n = 0
        for (r in 0 until N) {
            for (c in 0 until N) {
                if (b[r][c] == 0 &&
                    (r == 0 || b[r - 1][c] != 0) &&
                    (r == N - 1 || b[r + 1][c] != 0) &&
                    (c == 0 || b[r][c - 1] != 0) &&
                    (c == N - 1 || b[r][c + 1] != 0)
                ) n++
            }
        }
        return n
    }

    // Đếm số hàng/cột gần đầy (6 hoặc 7 ô đã lấp) để đánh giá nước đi kiến tạo
    private fun nearFull(b: Array<IntArray>): Int {
        var n = 0
        for (r in 0 until N) {
            val cnt = b[r].count { it != 0 }
            if (cnt >= 6) n += cnt - 5
        }
        for (c in 0 until N) {
            var cnt = 0
            for (r in 0 until N) if (b[r][c] != 0) cnt++
            if (cnt >= 6) n += cnt - 5
        }
        return n
    }

    // Đánh giá giá trị tốt nhất của một khối trên bảng hiện tại
    fun value(b: Array<IntArray>, s: Shape): Int {
        var best = -999
        for (r in 0..N - s.h) {
            for (c in 0..N - s.w) {
                if (!fits(b, s, r, c)) continue
                val t = cp(b)
                put(t, s, r, c, 1)
                val l = clear(t)
                val allClear = if (t.all { row -> row.all { it == 0 } }) 50 else 0
                best = max(best, l * 14 - holes(t) * 4 + nearFull(t) + allClear)
            }
        }
        return best
    }

    // DFS chính xác: kiểm tra xem có tồn tại ít nhất một thứ tự + vị trí đặt được tất cả khối còn lại hay không.
    fun solvable(b: Array<IntArray>, l: List<Shape>, bud: IntArray): Boolean {
        if (l.isEmpty()) return true
        if (--bud[0] < 0) return false
        for (k in l.indices) {
            val s = l[k]
            val rest = l.filterIndexed { i, _ -> i != k }
            val clearingMoves = ArrayList<Pair<Int, Int>>()
            val normalMoves = ArrayList<Pair<Int, Int>>()
            for (r in 0..N - s.h) {
                for (c in 0..N - s.w) {
                    if (fits(b, s, r, c)) {
                        val t = cp(b)
                        put(t, s, r, c, 1)
                        val lines = clear(t)
                        if (lines > 0) clearingMoves.add(r to c) else normalMoves.add(r to c)
                    }
                }
            }
            for ((r, c) in clearingMoves) {
                val t = cp(b)
                put(t, s, r, c, 1)
                clear(t)
                if (solvable(t, rest, bud)) return true
            }
            for ((r, c) in normalMoves) {
                val t = cp(b)
                put(t, s, r, c, 1)
                if (solvable(t, rest, bud)) return true
            }
        }
        return false
    }

    private fun pick(fill: Double, level: Double): Shape {
        val w = SHAPES.map { s ->
            val n = s.cells.size
            val base = when {
                fill < 0.30 -> 0.85 + (n - 2) * 0.16 + level * 0.25
                fill > 0.60 -> 1.50 - n * 0.14 + level * 0.1
                else -> 1.0 + (n - 3) * 0.05 * level
            }
            max(0.15, base)
        }
        var x = Random.nextDouble() * w.sum()
        for (i in SHAPES.indices) {
            x -= w[i]
            if (x <= 0.0) return SHAPES[i]
        }
        return SHAPES[0]
    }

    private var lastDeal: Set<Shape> = emptySet()

    fun mobility(s: Shape): Int {
        var n = 0
        for (r in 0..N - s.h) {
            for (c in 0..N - s.w) {
                if (fits(g, s, r, c)) n++
            }
        }
        return n
    }

    fun deal() {
        val fill = g.sumOf { r -> r.count { it != 0 } } / 64.0
        val level = min(1.0, score / 4500.0)
        val vc = HashMap<Shape, Int>()
        val mc = HashMap<Shape, Int>()
        var best: List<Shape>? = null
        var bestScore = Double.NEGATIVE_INFINITY

        repeat(140) { attempt ->
            val t = List(3) { pick(fill, level) }
            if (t.toSet().size == 1 || t.toSet() == lastDeal) return@repeat
            if (!solvable(g, t, intArrayOf(10000))) return@repeat

            val v = t.map { vc.getOrPut(it) { value(g, it) } }
            val maxVal = v.maxOrNull() ?: 0
            if (fill > 0.52 && attempt < 75 && maxVal < 8) return@repeat

            val sumVal = v.sum().toDouble()
            val totalCells = t.sumOf { it.cells.size }.toDouble()
            val mob = t.sumOf { mc.getOrPut(it) { mobility(it) } } / 30.0
            val shapeDiversity = t.map { it.cells.size }.distinct().size * 1.25
            val mobilityBonus = mob * if (fill > 0.48) 0.85 else 0.55
            val sc = when {
                fill > 0.55 -> sumVal * 0.90 + totalCells * 0.55 + mobilityBonus + shapeDiversity + Random.nextDouble() * 4.0
                fill < 0.28 -> totalCells * (1.8 + level * 1.4) + sumVal * 0.40 + mobilityBonus + shapeDiversity + Random.nextDouble() * 5.0
                else -> sumVal * 0.62 + totalCells * 1.0 + mobilityBonus + shapeDiversity + Random.nextDouble() * 5.0
            }
            if (sc > bestScore) {
                bestScore = sc
                best = t
            }
        }

        val res = best ?: run {
            val fitting = SHAPES.filter { anyFit(it) }
            if (fitting.isNotEmpty()) List(3) { fitting.random() } else List(3) { SHAPES.random() }
        }
        lastDeal = res.toSet()
        for (i in 0..2) {
            tray[i] = res[i]
            col[i] = Random.nextInt(7)
        }
        dealId++
    }

    fun place(i: Int, r: Int, c: Int): Move {
        val s = tray[i]!!
        val fillBefore = g.sumOf { row -> row.count { it != 0 } } / 64.0
        val holesBefore = holes(g)
        val nearBefore = nearFull(g)
        val bestPossible = value(g, s)
        val others = (0..2).filter { it != i && tray[it] != null }.map { tray[it]!! }
        val fitBefore = others.count { anyFit(it, g) }

        put(g, s, r, c, col[i] + 1)
        val (rows, cols) = fullLines(g)
        val lines = rows.size + cols.size
        val cl = ArrayList<Triple<Int, Int, Int>>()
        val seen = HashSet<Int>()
        rows.forEach { a ->
            for (b in 0 until N) if (seen.add(a * N + b)) cl.add(Triple(a, b, g[a][b]))
        }
        cols.forEach { b ->
            for (a in 0 until N) if (seen.add(a * N + b)) cl.add(Triple(a, b, g[a][b]))
        }
        cl.forEach { g[it.first][it.second] = 0 }

        val holesAfter = holes(g)
        val nearAfter = nearFull(g)
        val fitAfter = others.count { anyFit(it, g) }
        val trayStillSolvable = others.isEmpty() || solvable(g, others, intArrayOf(3500))
        val moveVal = lines * 14 - holesAfter * 4 + nearAfter + if (g.all { row -> row.all { it == 0 } }) 50 else 0

        if (lines > 0) {
            combo++
            since = 0
        } else if (++since >= 3) {
            combo = 0
        }

        val perfect = g.all { row -> row.all { it == 0 } }
        val mult = if (combo > 0) 1.0 + combo * 0.1 else 1.0
        val lineBonus = when (lines) {
            0 -> 0
            1 -> 10
            2 -> 30
            3 -> 60
            4 -> 100
            else -> lines * lines * 10
        }
        var gain = ((s.cells.size + lineBonus) * mult).roundToInt()
        if (perfect) gain += 300
        score += gain

        // Đánh giá chất lượng nước đi như cờ vua
        val tier = when {
            perfect || lines >= 3 || (lines >= 2 && (fitAfter > fitBefore || fillBefore > 0.60)) -> 5 // Điên rồ / Thiên tài!
            lines == 2 || (lines == 1 && fitAfter > fitBefore) || (lines == 1 && combo >= 4) -> 4 // Bá khí!
            (lines == 1 && holesAfter <= holesBefore && moveVal >= bestPossible - 2) || (lines == 1 && combo >= 2) -> 3 // Xuất sắc!
            lines == 1 || (holesAfter <= holesBefore && nearAfter > nearBefore && trayStillSolvable) -> 2 // Rất tốt!
            holesAfter <= holesBefore && moveVal >= bestPossible - 3 && trayStillSolvable && fillBefore > 0.15 -> 1 // Khá đấy!
            else -> 0
        }

        tray[i] = null
        if (tray.all { it == null }) deal()
        if (tray.none { t -> t != null && anyFit(t) }) over = true

        return Move(gain, lines, combo, mult, tier, perfect, cl, rows, cols)
    }
}
