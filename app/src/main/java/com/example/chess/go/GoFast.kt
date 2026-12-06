package com.example.chess.go

/**
 * Small seedable random numbers (mulberry32), so a test can replay a game exactly. The same numbers as makeRng() in
 * go-fast.js, so the app and the web page agree.
 */
class GoRng(seed: Int = 1) {
    private var a = seed

    /** A number from 0 up to (not including) 1. */
    fun next(): Double {
        a += 0x6D2B79F5
        var t = (a xor (a ushr 15)) * (1 or a)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0
    }

    /** A whole number from 0 up to (not including) [n]. */
    fun nextInt(n: Int): Int = (next() * n).toInt()
}

/** Each side's area: its stones plus the empty regions only that colour touches. */
class GoArea(val black: Int, val white: Int)

/** The score of a finished game. [owner] says who owns each point (Stone.BLACK, Stone.WHITE, or Stone.EMPTY for nobody). */
class GoScoring(val black: Int, val white: Int, val dead: List<Int>, val owner: IntArray)

/**
 * A fast, mutable Go board for random playouts, plus area scoring and a dead-stone guess. [GoPosition] is the reference
 * for the rules; this one does the same moves with no allocation, so the bots can play thousands of games in their
 * heads. A port of FastBoard in go-fast.js.
 */
class FastBoard(val size: Int) {
    val n = size * size
    val b = IntArray(n)
    var ko = -1
    var koFor = 0
    private val nbr: Array<IntArray> = Array(n) { i ->
        val x = i % size
        val y = i / size
        val list = ArrayList<Int>(4)
        if (y > 0) list.add(i - size)
        if (x > 0) list.add(i - 1)
        if (x < size - 1) list.add(i + 1)
        if (y < size - 1) list.add(i + size)
        list.toIntArray()
    }
    private val mark = IntArray(n)
    private val lmark = IntArray(n)
    private var gen = 0
    private val stones = IntArray(n)
    private var stoneCount = 0
    private var libs = 0
    /** Moves that answer an atari, found during a playout. */
    private val found = IntArray(40)

    fun load(pos: GoPosition): FastBoard {
        for (i in 0 until n) b[i] = pos[i]
        ko = pos.ko
        koFor = if (pos.ko >= 0) pos.toPlay else 0
        return this
    }

    fun copyFrom(other: FastBoard): FastBoard {
        System.arraycopy(other.b, 0, b, 0, n)
        ko = other.ko
        koFor = other.koFor
        return this
    }

    /** Flood-fills the group on point [p]: fills [stones] / [stoneCount] and [libs]. */
    private fun flood(p: Int) {
        val color = b[p]
        val g = ++gen
        var count = 0
        var liberties = 0
        stones[count++] = p
        mark[p] = g
        var k = 0
        while (k < count) {
            val q = stones[k++]
            val around = nbr[q]
            for (j in around.indices) {
                val r = around[j]
                val c = b[r]
                if (c == Stone.EMPTY) {
                    if (lmark[r] != g) { lmark[r] = g; liberties++ }
                } else if (c == color && mark[r] != g) {
                    mark[r] = g
                    stones[count++] = r
                }
            }
        }
        stoneCount = count
        libs = liberties
    }

    /** Places a stone. Returns the number of stones captured, or -1 if the move isn't allowed (occupied, ko or suicide). */
    fun play(i: Int, color: Int): Int {
        if (b[i] != Stone.EMPTY) return -1
        if (i == ko && color == koFor) return -1
        val opp = 3 - color
        b[i] = color
        var captured = 0
        var lastCaptured = -1
        val around = nbr[i]
        for (j in around.indices) {
            val q = around[j]
            if (b[q] != opp) continue
            flood(q)
            if (libs == 0) {
                val count = stoneCount
                for (k in 0 until count) { b[stones[k]] = Stone.EMPTY; lastCaptured = stones[k] }
                captured += count
            }
        }
        flood(i)
        if (libs == 0) { b[i] = Stone.EMPTY; return -1 } // suicide
        if (captured == 1 && stoneCount == 1 && libs == 1) { ko = lastCaptured; koFor = opp } else ko = -1
        return captured
    }

    /** Liberties of the group on [p] (0 for an empty point). */
    fun liberties(p: Int): Int {
        if (b[p] == Stone.EMPTY) return 0
        flood(p)
        return libs
    }

    /** True for a point that only the given colour surrounds, so filling it would be a silly thing for a bot to do. */
    fun isOwnEye(p: Int, color: Int): Boolean {
        val around = nbr[p]
        for (j in around.indices) if (b[around[j]] != color) return false
        val x = p % size
        val y = p / size
        var bad = 0
        var edge = 0
        for (d in DIAGONALS) {
            val cx = x + d[0]
            val cy = y + d[1]
            if (cx < 0 || cy < 0 || cx >= size || cy >= size) { edge = 1; continue }
            if (b[cy * size + cx] != color) bad++
        }
        return bad + edge < 2 // a stone of the other colour on a diagonal, or the edge plus one, makes it a false eye
    }

    /** A random legal move for [color] that doesn't fill its own eye, or -1 if there is none (so it should pass). */
    fun randomMove(color: Int, rng: GoRng): Int {
        val start = rng.nextInt(n)
        for (k in 0 until n) {
            val p = (start + k) % n
            if (b[p] != Stone.EMPTY || isOwnEye(p, color)) continue
            if (play(p, color) >= 0) return p
        }
        return -1
    }

    /**
     * The playouts' one bit of sense: if the stone just played, or one next to it, has a group in atari, the side to move
     * either takes it or runs with it (when that doesn't fill its own eye). Returns the move played, or -1.
     */
    private fun answer(color: Int, last: Int, rng: GoRng): Int {
        var count = 0
        fun look(r: Int) {
            if (b[r] == Stone.EMPTY) return
            flood(r)
            if (libs != 1) return
            for (k in 0 until stoneCount) {
                val around = nbr[stones[k]]
                for (j in around.indices) {
                    val q = around[j]
                    if (b[q] == Stone.EMPTY) {
                        if (count < found.size) found[count++] = q
                        return
                    }
                }
            }
        }
        look(last)
        val around = nbr[last]
        for (j in around.indices) look(around[j])
        if (count == 0) return -1
        val start = rng.nextInt(count)
        for (k in 0 until count) {
            val q = found[(start + k) % count]
            if (b[q] != Stone.EMPTY || isOwnEye(q, color)) continue
            if (play(q, color) >= 0) return q
        }
        return -1
    }

    /**
     * Each side's area: its stones plus the empty regions only that colour touches. If [owners] is given it is filled with
     * who owns each point (Stone.BLACK, Stone.WHITE, or Stone.EMPTY for points nobody owns).
     */
    fun areaSplit(owners: IntArray? = null): GoArea {
        var black = 0
        var white = 0
        val g = ++gen
        owners?.fill(Stone.EMPTY)
        for (i in 0 until n) {
            val c = b[i]
            if (c == Stone.BLACK) { black++; owners?.set(i, Stone.BLACK) }
            else if (c == Stone.WHITE) { white++; owners?.set(i, Stone.WHITE) }
            else if (mark[i] != g) {
                var count = 0
                var touchB = false
                var touchW = false
                stones[count++] = i
                mark[i] = g
                var k = 0
                while (k < count) {
                    val q = stones[k++]
                    val around = nbr[q]
                    for (j in around.indices) {
                        val r = around[j]
                        val cc = b[r]
                        if (cc == Stone.EMPTY) {
                            if (mark[r] != g) { mark[r] = g; stones[count++] = r }
                        } else if (cc == Stone.BLACK) touchB = true
                        else touchW = true
                    }
                }
                val side = if (touchB && !touchW) Stone.BLACK else if (touchW && !touchB) Stone.WHITE else Stone.EMPTY
                if (side == Stone.BLACK) black += count else if (side == Stone.WHITE) white += count
                if (owners != null && side != Stone.EMPTY) for (m in 0 until count) owners[stones[m]] = side
            }
        }
        return GoArea(black, white)
    }

    /** Black's area minus White's. */
    fun areaScore(): Int {
        val a = areaSplit()
        return a.black - a.white
    }

    /** Plays random moves for both sides until neither can do anything useful. Returns Black's area minus White's. */
    fun playout(toPlay: Int, rng: GoRng): Int {
        var color = toPlay
        var passes = 0
        var last = -1
        val cap = n * 3
        var moves = 0
        while (moves < cap && passes < 2) {
            var m = if (last >= 0) answer(color, last, rng) else -1
            if (m < 0) m = randomMove(color, rng)
            if (m < 0) { passes++; ko = -1; last = -1 } else { passes = 0; last = m }
            color = 3 - color
            moves++
        }
        return areaScore()
    }

    private companion object {
        val DIAGONALS = arrayOf(intArrayOf(-1, -1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(1, 1))
    }
}

/** Komi: points White gets for moving second. Small boards need a small one. */
fun komiFor(size: Int): Double = if (size <= 5) 0.5 else if (size <= 7) 4.5 else 5.5

/**
 * The score of a finished game, after taking away the stones that couldn't have lived. Dead stones are guessed by playing
 * the position out at random many times: a stone is dead if the other side owned its point in about two thirds of the
 * playouts. [GoScoring.black] and [GoScoring.white] are the areas (stones plus territory) after the dead stones are
 * taken off, before komi.
 */
fun scoreGame(pos: GoPosition, rng: GoRng = GoRng(7), playouts: Int = 200): GoScoring {
    val size = pos.size
    val n = size * size
    val owned = IntArray(n) // times each point ended as Black's (+1) or White's (-1)
    val work = FastBoard(size)
    val start = FastBoard(size).load(pos)
    for (k in 0 until playouts) {
        work.copyFrom(start)
        work.playout(pos.toPlay, rng)
        for (i in 0 until n) {
            val c = work.b[i]
            if (c == Stone.BLACK) owned[i]++
            else if (c == Stone.WHITE) owned[i]--
            else {
                // an empty point goes to whichever colour borders it
                var touchB = false
                var touchW = false
                for (q in pos.neighbors(i)) {
                    if (work.b[q] == Stone.BLACK) touchB = true else if (work.b[q] == Stone.WHITE) touchW = true
                }
                if (touchB && !touchW) owned[i]++ else if (touchW && !touchB) owned[i]--
            }
        }
    }
    val dead = ArrayList<Int>()
    val cleaned = FastBoard(size).load(pos)
    for (i in 0 until n) {
        val c = pos[i]
        if (c == Stone.EMPTY) continue
        val mine = if (c == Stone.BLACK) owned[i] else -owned[i] // net times the stone's own colour owned the point
        if (mine.toDouble() < playouts * -0.3) { dead.add(i); cleaned.b[i] = Stone.EMPTY }
    }
    val owner = IntArray(n)
    val area = cleaned.areaSplit(owner)
    return GoScoring(area.black, area.white, dead, owner)
}
