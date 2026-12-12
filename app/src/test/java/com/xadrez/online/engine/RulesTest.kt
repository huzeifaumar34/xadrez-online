package com.xadrez.online.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {

    private fun mv(a: String, b: String, promo: PieceType? = null) =
        Move(Sq.parse(a), Sq.parse(b), promo)

    private fun Game.playAll(vararg moves: Move) {
        for (m in moves) assertTrue("lance ilegal: $m", play(m))
    }

    @Test
    fun matedoDoTolo() {
        val g = Game()
        g.playAll(mv("f2", "f3"), mv("e7", "e5"), mv("g2", "g4"), mv("d8", "h4"))
        assertEquals(GameStatus.CHECKMATE, g.status())
    }

    @Test
    fun afogamento() {
        val g = Game(Position.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1"))
        assertEquals(GameStatus.STALEMATE, g.status())
    }

    @Test
    fun materialInsuficiente() {
        val g = Game(Position.fromFen("8/8/4k3/8/8/4K3/8/8 w - - 0 1"))
        assertEquals(GameStatus.DRAW_INSUFFICIENT_MATERIAL, g.status())
    }

    @Test
    fun enPassant() {
        val g = Game()
        g.playAll(mv("e2", "e4"), mv("a7", "a6"), mv("e4", "e5"), mv("d7", "d5"))
        assertTrue(g.play(mv("e5", "d6")))
        assertNull(g.position.pieceAt(Sq.parse("d5")))
        assertEquals(PieceType.PAWN, g.position.pieceAt(Sq.parse("d6"))?.type)
    }

    @Test
    fun roqueCurto() {
        val g = Game(Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"))
        assertTrue(g.play(mv("e1", "g1")))
        assertEquals(PieceType.ROOK, g.position.pieceAt(Sq.parse("f1"))?.type)
        assertEquals(PieceType.KING, g.position.pieceAt(Sq.parse("g1"))?.type)
    }

    @Test
    fun roqueNaoPassaPorCasaAtacada() {
        // Torre preta em f8 ataca f1: roque curto branco é ilegal, o longo continua legal.
        val g = Game(Position.fromFen("4kr2/8/8/8/8/8/8/R3K2R w KQ - 0 1"))
        assertFalse(g.play(mv("e1", "g1")))
        assertTrue(g.play(mv("e1", "c1")))
    }

    @Test
    fun promocaoGeraQuatroOpcoes() {
        val p = Position.fromFen("8/P6k/8/8/8/8/8/K7 w - - 0 1")
        assertEquals(4, p.legalMoves().count { it.from == Sq.parse("a7") })
    }

    @Test
    fun naoPodeDeixarReiEmXeque() {
        // Torre branca em e2 está cravada pela torre preta em e8.
        val p = Position.fromFen("4r2k/8/8/8/8/8/4R3/4K3 w - - 0 1")
        assertTrue(p.legalMoves().none { it.from == Sq.parse("e2") && Sq.file(it.to) != 4 })
    }

    @Test
    fun desfazerRestauraPosicao() {
        val g = Game()
        g.playAll(mv("e2", "e4"))
        assertTrue(g.undo())
        assertEquals(Position.START_FEN, g.position.toFen())
        assertFalse(g.undo())
    }

    @Test
    fun fenIdaEVolta() {
        assertEquals(Position.START_FEN, Position.initial().toFen())
    }

    @Test
    fun repeticaoTripla() {
        val g = Game()
        val ciclo = arrayOf(mv("g1", "f3"), mv("g8", "f6"), mv("f3", "g1"), mv("f6", "g8"))
        g.playAll(*ciclo)
        assertEquals(GameStatus.ONGOING, g.status())
        g.playAll(*ciclo)
        assertEquals(GameStatus.DRAW_REPETITION, g.status())
    }
}
