package com.example.chess.ui.screens

import com.example.chess.data.GameKind
import com.example.chess.go.GO_PASS
import com.example.chess.go.GoGame
import com.example.chess.go.GoMode
import com.example.chess.go.GoPosition
import com.example.chess.go.GoSetup
import com.example.chess.net.Nearby
import com.example.chess.net.NearbySession
import com.example.chess.net.TcpListener
import com.example.chess.net.tcpConnect
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Two Go games kept in step over a real connection, through the same glue the match screen uses. */
class GoNearbyTest {
    private val t0 = System.nanoTime()
    private fun now() = (System.nanoTime() - t0) / 1_000_000

    private val code = listOf(2, 3, 5, 8)
    private val listener = TcpListener(0)
    private val sessions = ArrayList<NearbySession>()

    @After
    fun tearDown() {
        sessions.forEach { it.leave() }
        listener.stop()
    }

    private fun at(name: String) = GoPosition.pointIndex(5, name)

    /** A stand-in for the Go match controller: a real Go game, and the same move names as the real thing ("p" is a pass). */
    private class Side(setup: GoSetup) : NearbyGame {
        val setup = setup
        var game = GoGame.start(setup)
        var newGames = 0
        lateinit var match: NearbyMatch

        private fun wireOf(m: Int) = if (m == GO_PASS) "p" else m.toString()
        private fun parse(g: GoGame, wire: String): GoGame? = if (wire == "p") g.pass() else wire.toIntOrNull()?.let { g.play(it) }

        override fun wires() = game.moves.map(::wireOf)
        override val isOver: Boolean get() = game.outcome != null

        override fun playRemote(wire: String, animate: Boolean): Boolean {
            game = parse(game, wire) ?: return false
            return true
        }

        override fun rebuild(wires: List<String>): Boolean {
            var g = GoGame.start(setup)
            for (w in wires) g = parse(g, w) ?: return false
            game = g
            return true
        }

        override fun afterRemoteMoves() {}
        override fun onConnection(live: Boolean) {}
        override fun onRematchDeclined() {}
        override fun onNewGame(iAmFirst: Boolean) { game = GoGame.start(setup); newGames++ }
        override fun onFriendLeft() {}

        fun play(point: Int) {
            game = game.play(point) ?: throw AssertionError("point $point should be legal")
            match.sendMove(wireOf(point))
        }

        fun pass() {
            game = game.pass() ?: throw AssertionError("a pass should be allowed")
            match.sendMove("p")
        }
    }

    private class Pair2(val host: NearbySession, val guest: NearbySession, val h: Side, val g: Side)

    private fun pump(vararg s: NearbySession, timeoutMs: Long = 8000, until: () -> Boolean) {
        val end = System.nanoTime() + timeoutMs * 1_000_000
        while (!until()) {
            val n = now()
            for (x in s) x.update(n)
            if (System.nanoTime() > end) fail("timed out waiting")
            Thread.sleep(2)
        }
    }

    private fun connected(setup: GoSetup): Pair2 {
        val host = NearbySession.host(setup.toKind(), true, code, listener).also { sessions += it }
        val guest = NearbySession.guest(code) { cb -> tcpConnect("127.0.0.1", listener.port) { cb(it) } }.also { sessions += it }
        var hostIn = false
        var guestIn = false
        host.attach { if (it is NearbySession.Event.Joined) { host.attach(null); hostIn = true } }
        guest.attach { if (it is NearbySession.Event.Joined) { guest.attach(null); guestIn = true } }
        pump(host, guest) { hostIn && guestIn }
        // The guest learns the board and rules from the host, so builds its game from what it was told.
        val learned = GoSetup.parse(guest.kind) ?: throw AssertionError("the guest should have been told a Go game: ${guest.kind}")
        val hs = Side(setup)
        val gs = Side(learned)
        hs.match = NearbyMatch(host, hs)
        gs.match = NearbyMatch(guest, gs)
        return Pair2(host, guest, hs, gs)
    }

    @Test
    fun theGuestLearnsTheBoardAndRulesFromTheHost() {
        val p = connected(GoSetup(5, GoMode.CAPTURE, 2))
        assertEquals("go:5:capture:2", p.guest.kind)
        assertEquals(GoSetup(5, GoMode.CAPTURE, 2), p.g.setup)
        assertEquals(GameKind.GO, GameKind.byId(p.guest.kind))
        assertTrue("the host has Black and moves first", p.host.iAmFirst)
        assertTrue(!p.guest.iAmFirst)
    }

    @Test
    fun aCaptureGameStaysInStepAndEndsTheSameOnBothTablets() {
        val p = connected(GoSetup(5, GoMode.CAPTURE, 1))
        val script = listOf("c2" to true, "c3" to false, "b3" to true, "a1" to false, "d3" to true, "e1" to false, "c4" to true)
        for ((name, byHost) in script) {
            val mover = if (byHost) p.h else p.g
            val other = if (byHost) p.g else p.h
            mover.play(at(name))
            pump(p.host, p.guest) { other.game.moves.size == mover.game.moves.size }
            assertEquals(mover.wires(), other.wires())
        }
        assertEquals(true, p.h.game.outcome!!.blackWins)
        assertEquals(true, p.g.game.outcome!!.blackWins)
        assertEquals(1, p.g.game.capturedByBlack)
        assertNull("nothing can be played after the end", p.g.game.play(at("e5")))
    }

    @Test
    fun aFullGameEndsWhenBothPassAndBothTabletsCountTheSame() {
        val p = connected(GoSetup(5, GoMode.FULL))
        val script = listOf("c2" to true, "c4" to false, "b3" to true, "d4" to false, "d3" to true, "b4" to false)
        for ((name, byHost) in script) {
            val mover = if (byHost) p.h else p.g
            val other = if (byHost) p.g else p.h
            mover.play(at(name))
            pump(p.host, p.guest) { other.game.moves.size == mover.game.moves.size }
        }
        p.h.pass()
        pump(p.host, p.guest) { p.g.game.moves.size == 7 }
        assertEquals("p", p.g.wires().last())
        assertNull(p.g.game.outcome)
        p.g.pass()
        pump(p.host, p.guest) { p.h.game.moves.size == 8 }
        val a = p.h.game.outcome
        val b = p.g.game.outcome
        assertNotNull(a)
        assertNotNull(b)
        assertEquals(a!!.blackWins, b!!.blackWins)
        assertEquals(a.black, b.black)
        assertEquals(a.white, b.white)
        assertArrayEquals(a.owner, b.owner)
        assertEquals(a.dead, b.dead)
    }

    @Test
    fun versionTwoIsWhatGoNeeds() {
        assertTrue("older apps are told they have a different version", Nearby.VERSION >= 2)
        assertEquals(GameKind.CHESS, GameKind.byId("chess"))
        assertEquals(GameKind.CHECKERS, GameKind.byId("checkers"))
        assertEquals(GameKind.GO, GameKind.byId("go:9:full"))
    }
}
