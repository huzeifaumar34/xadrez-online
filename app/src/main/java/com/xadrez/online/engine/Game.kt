package com.xadrez.online.engine

enum class GameStatus {
    ONGOING,
    CHECKMATE,
    STALEMATE,
    DRAW_INSUFFICIENT_MATERIAL,
    DRAW_FIFTY_MOVES,
    DRAW_REPETITION,
}

/** Uma partida: guarda o histórico de posições e lances (permite desfazer). */
class Game(start: Position = Position.initial()) {
    private val positions = ArrayList<Position>().apply { add(start) }
    private val moves = ArrayList<Move>()

    val position: Position get() = positions.last()
    val lastMove: Move? get() = moves.lastOrNull()
    val canUndo: Boolean get() = moves.isNotEmpty()

    fun legalMoves(): List<Move> = position.legalMoves()

    /** Joga o lance se for legal. Devolve false se for ilegal. */
    fun play(m: Move): Boolean {
        if (m !in legalMoves()) return false
        positions.add(position.apply(m))
        moves.add(m)
        return true
    }

    fun undo(): Boolean {
        if (moves.isEmpty()) return false
        moves.removeAt(moves.lastIndex)
        positions.removeAt(positions.lastIndex)
        return true
    }

    fun status(): GameStatus {
        val p = position
        if (p.legalMoves().isEmpty()) {
            return if (p.isInCheck(p.turn)) GameStatus.CHECKMATE else GameStatus.STALEMATE
        }
        if (p.hasInsufficientMaterial()) return GameStatus.DRAW_INSUFFICIENT_MATERIAL
        if (p.halfmoveClock >= 100) return GameStatus.DRAW_FIFTY_MOVES
        val key = p.repetitionKey()
        if (positions.count { it.repetitionKey() == key } >= 3) return GameStatus.DRAW_REPETITION
        return GameStatus.ONGOING
    }
}
