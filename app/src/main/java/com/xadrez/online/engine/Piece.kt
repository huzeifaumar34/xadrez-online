package com.xadrez.online.engine

enum class Side {
    WHITE, BLACK;

    val opposite: Side get() = if (this == WHITE) BLACK else WHITE
}

enum class PieceType { KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN }

data class Piece(val type: PieceType, val side: Side) {

    /** Letra usada na notação FEN (maiúscula = brancas). */
    fun fenChar(): Char {
        val c = when (type) {
            PieceType.KING -> 'k'
            PieceType.QUEEN -> 'q'
            PieceType.ROOK -> 'r'
            PieceType.BISHOP -> 'b'
            PieceType.KNIGHT -> 'n'
            PieceType.PAWN -> 'p'
        }
        return if (side == Side.WHITE) c.uppercaseChar() else c
    }

    companion object {
        fun fromFenChar(ch: Char): Piece {
            val side = if (ch.isUpperCase()) Side.WHITE else Side.BLACK
            val type = when (ch.lowercaseChar()) {
                'k' -> PieceType.KING
                'q' -> PieceType.QUEEN
                'r' -> PieceType.ROOK
                'b' -> PieceType.BISHOP
                'n' -> PieceType.KNIGHT
                'p' -> PieceType.PAWN
                else -> throw IllegalArgumentException("Peça inválida: $ch")
            }
            return Piece(type, side)
        }
    }
}

/** Lance em coordenadas de casas (0..63). [promotion] só é usado em promoção de peão. */
data class Move(val from: Int, val to: Int, val promotion: PieceType? = null) {
    override fun toString(): String =
        Sq.name(from) + Sq.name(to) + (promotion?.let { Piece(it, Side.BLACK).fenChar().toString() } ?: "")
}

/**
 * Casas numeradas de 0 a 63: a1 = 0, b1 = 1, ... h1 = 7, a2 = 8, ... h8 = 63.
 * coluna (file) 0..7 = a..h; linha (rank) 0..7 = 1..8.
 */
object Sq {
    fun file(sq: Int): Int = sq and 7
    fun rank(sq: Int): Int = sq shr 3
    fun of(file: Int, rank: Int): Int = rank * 8 + file
    fun inBoard(file: Int, rank: Int): Boolean = file in 0..7 && rank in 0..7
    fun name(sq: Int): String = "${'a' + file(sq)}${rank(sq) + 1}"
    fun parse(name: String): Int = of(name[0] - 'a', name[1] - '1')
}

data class Castling(
    val whiteKing: Boolean,
    val whiteQueen: Boolean,
    val blackKing: Boolean,
    val blackQueen: Boolean,
) {
    fun withoutKing(side: Side): Castling =
        if (side == Side.WHITE) copy(whiteKing = false, whiteQueen = false)
        else copy(blackKing = false, blackQueen = false)

    /** Remove o direito de roque ligado a uma torre que saiu (ou foi capturada) do canto [sq]. */
    fun withoutRookSquare(sq: Int): Castling = when (sq) {
        0 -> copy(whiteQueen = false)
        7 -> copy(whiteKing = false)
        56 -> copy(blackQueen = false)
        63 -> copy(blackKing = false)
        else -> this
    }

    fun toFen(): String {
        val s = buildString {
            if (whiteKing) append('K')
            if (whiteQueen) append('Q')
            if (blackKing) append('k')
            if (blackQueen) append('q')
        }
        return s.ifEmpty { "-" }
    }
}
