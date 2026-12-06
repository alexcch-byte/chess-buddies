package com.example.chess.go

/** Who is on a point: nobody, Black or White. */
object Stone {
    const val EMPTY = 0
    const val BLACK = 1
    const val WHITE = 2

    fun other(color: Int): Int = if (color == BLACK) WHITE else BLACK
}

/** Why a stone can't be placed. */
enum class GoError { OCCUPIED, SUICIDE, KO }

/** The stones connected to each other, and the empty points next to them. Both lists are sorted. */
data class GoGroup(val color: Int, val stones: List<Int>, val liberties: List<Int>)

/** What placing a stone did. [position] is the board afterwards, or null when the move wasn't allowed ([error] says why). */
class GoResult(val position: GoPosition?, val captured: List<Int>, val error: GoError?) {
    val ok: Boolean get() = error == null
}

data class GoTerritory(val black: List<Int>, val white: List<Int>, val neutral: List<Int>)

/**
 * The rules of Go, small enough for teaching: stones, groups, liberties, captures, the no-suicide rule and the ko rule.
 * A direct port of go/go.js, so the app and the web page agree. Points are numbered row by row from the top left:
 * index = y * size + x, so the top left point is 0.
 *
 * [ko] is the point nobody may play now, or -1.
 */
class GoPosition(val size: Int, private val board: IntArray, val toPlay: Int = Stone.BLACK, val ko: Int = -1) {

    operator fun get(i: Int): Int = board[i]
    val pointCount: Int get() = board.size
    fun index(x: Int, y: Int): Int = y * size + x
    fun x(i: Int): Int = i % size
    fun y(i: Int): Int = i / size

    /** The points straight up, down, left and right. Diagonals never count in Go. */
    fun neighbors(i: Int): List<Int> {
        val x = x(i)
        val y = y(i)
        val out = ArrayList<Int>(4)
        if (y > 0) out.add(i - size)
        if (x > 0) out.add(i - 1)
        if (x < size - 1) out.add(i + 1)
        if (y < size - 1) out.add(i + size)
        return out
    }

    /** The stones connected to the one on point [i], and the empty points next to them. Null for an empty point. */
    fun group(i: Int): GoGroup? {
        val color = board[i]
        if (color == Stone.EMPTY) return null
        val stones = ArrayList<Int>()
        val liberties = HashSet<Int>()
        val seen = HashSet<Int>().apply { add(i) }
        val stack = ArrayDeque<Int>().apply { add(i) }
        while (stack.isNotEmpty()) {
            val p = stack.removeLast()
            stones.add(p)
            for (n in neighbors(p)) {
                val c = board[n]
                if (c == Stone.EMPTY) liberties.add(n)
                else if (c == color && seen.add(n)) stack.add(n)
            }
        }
        return GoGroup(color, stones.sorted(), liberties.sorted())
    }

    /** Every group of the given colour. */
    fun groups(color: Int): List<GoGroup> {
        val seen = HashSet<Int>()
        val out = ArrayList<GoGroup>()
        for (i in board.indices) {
            if (board[i] != color || i in seen) continue
            val g = group(i)!!
            seen.addAll(g.stones)
            out.add(g)
        }
        return out
    }

    /** Every stone of the given colour whose group has exactly one liberty left. */
    fun stonesInAtari(color: Int): List<Int> = groups(color).filter { it.liberties.size == 1 }.flatMap { it.stones }

    fun count(color: Int): Int = board.count { it == color }

    /**
     * Places a stone for the side to play. Taking the last liberty of enemy stones captures them. A stone with no
     * liberties left is not allowed (suicide), unless it captured something. The ko rule forbids retaking a single
     * stone at once.
     */
    fun play(i: Int): GoResult {
        if (i < 0 || i >= board.size || board[i] != Stone.EMPTY) return GoResult(null, emptyList(), GoError.OCCUPIED)
        if (i == ko) return GoResult(null, emptyList(), GoError.KO)
        val me = toPlay
        val next = board.copyOf()
        next[i] = me
        val placed = GoPosition(size, next, me)
        val captured = ArrayList<Int>()
        for (n in neighbors(i)) {
            if (next[n] != Stone.other(me)) continue
            val g = placed.group(n)!!
            if (g.liberties.isEmpty()) {
                for (s in g.stones) if (next[s] != Stone.EMPTY) {
                    next[s] = Stone.EMPTY
                    captured.add(s)
                }
            }
        }
        val mine = placed.group(i)!!
        if (mine.liberties.isEmpty()) return GoResult(null, emptyList(), GoError.SUICIDE)
        // A single stone that took a single stone and could be taken straight back: that's a ko.
        val newKo = if (captured.size == 1 && mine.stones.size == 1 && mine.liberties.size == 1) captured[0] else -1
        return GoResult(GoPosition(size, next, Stone.other(me), newKo), captured.sorted(), null)
    }

    /** Every point the side to play may place a stone on. */
    fun legalMoves(): List<Int> = board.indices.filter { play(it).ok }

    /** Hands the turn to the other side (a pass). The ko rule only lasts for one turn, so it ends. */
    fun passTurn(): GoPosition = GoPosition(size, board, Stone.other(toPlay), -1)

    /** The same stones with the other side to play, keeping a ko if there is one. */
    fun withToPlay(color: Int): GoPosition = GoPosition(size, board, color, ko)

    /**
     * Who owns the empty points. A region of empty points belongs to a colour when only that colour's stones touch it.
     */
    fun territory(): GoTerritory {
        val seen = HashSet<Int>()
        val black = ArrayList<Int>()
        val white = ArrayList<Int>()
        val neutral = ArrayList<Int>()
        for (i in board.indices) {
            if (board[i] != Stone.EMPTY || i in seen) continue
            val region = ArrayList<Int>()
            val touching = HashSet<Int>()
            val stack = ArrayDeque<Int>().apply { add(i) }
            seen.add(i)
            while (stack.isNotEmpty()) {
                val p = stack.removeLast()
                region.add(p)
                for (n in neighbors(p)) {
                    val c = board[n]
                    if (c == Stone.EMPTY) {
                        if (seen.add(n)) stack.add(n)
                    } else {
                        touching.add(c)
                    }
                }
            }
            when {
                touching.size == 1 && Stone.BLACK in touching -> black.addAll(region)
                touching.size == 1 -> white.addAll(region)
                else -> neutral.addAll(region)
            }
        }
        return GoTerritory(black.sorted(), white.sorted(), neutral.sorted())
    }

    /**
     * How many eyes the group on point [i] has: separate empty regions next to the group that only stones of its colour
     * (and the edge of the board) surround. A stone of its own colour inside the eye space is fine, even if it isn't
     * joined to the group: that's how the key point of a "bent three" makes two eyes. A group with two eyes can never
     * be captured, because the opponent can't fill both (suicide).
     */
    fun eyes(i: Int): Int {
        val g = group(i) ?: return 0
        val seen = HashSet<Int>()
        var eyes = 0
        for (lib in g.liberties) {
            if (lib in seen) continue
            var enclosed = true
            val stack = ArrayDeque<Int>().apply { add(lib) }
            seen.add(lib)
            while (stack.isNotEmpty()) {
                val p = stack.removeLast()
                for (n in neighbors(p)) {
                    if (board[n] == Stone.EMPTY) {
                        if (seen.add(n)) stack.add(n)
                    } else if (board[n] != g.color) {
                        enclosed = false
                    }
                }
            }
            if (enclosed) eyes++
        }
        return eyes
    }

    /** The picture again (the opposite of [parse]). */
    fun toText(): String = (0 until size).joinToString("\n") { y ->
        (0 until size).joinToString("") { x ->
            val i = index(x, y)
            when {
                board[i] == Stone.BLACK -> "X"
                board[i] == Stone.WHITE -> "O"
                i == ko -> "k"
                else -> "."
            }
        }
    }

    companion object {
        /**
         * Builds a position from a picture: one string per row, X for Black, O for White, . for empty and k for an empty
         * point that the ko rule forbids. Spaces are ignored.
         */
        fun parse(rows: List<String>, toPlay: Int = Stone.BLACK): GoPosition {
            val list = rows.map { r -> r.filter { !it.isWhitespace() } }
            val size = list.size
            val board = IntArray(size * size)
            var ko = -1
            list.forEachIndexed { y, row ->
                require(row.length == size) { "Row $y has ${row.length} points, but the board is $size wide: $row" }
                row.forEachIndexed { x, c ->
                    when (c) {
                        'X' -> board[y * size + x] = Stone.BLACK
                        'O' -> board[y * size + x] = Stone.WHITE
                        'k' -> ko = y * size + x
                        '.' -> {}
                        else -> throw IllegalArgumentException("Unknown point '$c' in $row")
                    }
                }
            }
            return GoPosition(size, board, toPlay, ko)
        }

        fun empty(size: Int): GoPosition = GoPosition(size, IntArray(size * size))

        /** "c3"-style names for the points of small boards: columns a, b, c... from the left and rows 1, 2, 3... from the top. */
        fun pointName(size: Int, i: Int): String = "${'a' + i % size}${i / size + 1}"

        /** The point number for a name like "c3" on a board of this size. */
        fun pointIndex(size: Int, name: String): Int = (name[0] - 'a') + (name.substring(1).toInt() - 1) * size
    }
}
