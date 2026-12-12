package com.xadrez.online.engine

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * "Perft" conta quantas posições existem a N lances de profundidade.
 * Os valores abaixo são os de referência conhecidos (chessprogramming.org),
 * então servem para provar que o gerador de lances está correto.
 */
class PerftTest {

    private fun perft(p: Position, depth: Int): Long {
        if (depth == 0) return 1L
        val moves = p.legalMoves()
        if (depth == 1) return moves.size.toLong()
        var total = 0L
        for (m in moves) total += perft(p.apply(m), depth - 1)
        return total
    }

    private fun check(fen: String, expected: List<Long>) {
        val pos = Position.fromFen(fen)
        expected.forEachIndexed { i, value ->
            assertEquals("perft(${i + 1}) de $fen", value, perft(pos, i + 1))
        }
    }

    @Test
    fun posicaoInicial() = check(Position.START_FEN, listOf(20, 400, 8902, 197281))

    @Test
    fun kiwipete() = check(
        "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
        listOf(48, 2039, 97862),
    )

    @Test
    fun posicao3_enPassantEFinais() = check(
        "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1",
        listOf(14, 191, 2812, 43238),
    )

    @Test
    fun posicao4_promocoesERoque() = check(
        "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1",
        listOf(6, 264, 9467),
    )
}
