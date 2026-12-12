package com.xadrez.online.engine

import com.xadrez.online.engine.PieceType.BISHOP
import com.xadrez.online.engine.PieceType.KING
import com.xadrez.online.engine.PieceType.KNIGHT
import com.xadrez.online.engine.PieceType.PAWN
import com.xadrez.online.engine.PieceType.QUEEN
import com.xadrez.online.engine.PieceType.ROOK
import kotlin.math.abs

private val KNIGHT_DELTAS = arrayOf(1 to 2, 2 to 1, 2 to -1, 1 to -2, -1 to -2, -2 to -1, -2 to 1, -1 to 2)
private val KING_DELTAS = arrayOf(1 to 0, 1 to 1, 0 to 1, -1 to 1, -1 to 0, -1 to -1, 0 to -1, 1 to -1)
private val DIAGONALS = arrayOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
private val STRAIGHTS = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

/**
 * Uma posição de xadrez (tabuleiro + vez + direitos de roque + en passant + contadores).
 * Tratada como imutável: [apply] devolve uma nova posição.
 */
class Position(
    val board: Array<Piece?>,
    val turn: Side,
    val castling: Castling,
    val enPassant: Int?,
    val halfmoveClock: Int,
    val fullmoveNumber: Int,
) {

    fun pieceAt(sq: Int): Piece? = board[sq]

    fun kingSquare(side: Side): Int =
        board.indexOfFirst { it != null && it.type == KING && it.side == side }

    fun isInCheck(side: Side): Boolean {
        val k = kingSquare(side)
        return k >= 0 && isAttacked(k, side.opposite)
    }

    /** A casa [sq] é atacada por alguma peça de [by]? */
    fun isAttacked(sq: Int, by: Side): Boolean {
        val f = Sq.file(sq)
        val r = Sq.rank(sq)

        // Peões: um peão branco em (pf, r-1) ataca (f, r); um preto em (pf, r+1) também.
        val pawnRank = if (by == Side.WHITE) r - 1 else r + 1
        for (df in intArrayOf(-1, 1)) {
            val pf = f + df
            if (Sq.inBoard(pf, pawnRank)) {
                val p = board[Sq.of(pf, pawnRank)]
                if (p != null && p.side == by && p.type == PAWN) return true
            }
        }
        for ((df, dr) in KNIGHT_DELTAS) {
            val nf = f + df
            val nr = r + dr
            if (Sq.inBoard(nf, nr)) {
                val p = board[Sq.of(nf, nr)]
                if (p != null && p.side == by && p.type == KNIGHT) return true
            }
        }
        for ((df, dr) in KING_DELTAS) {
            val nf = f + df
            val nr = r + dr
            if (Sq.inBoard(nf, nr)) {
                val p = board[Sq.of(nf, nr)]
                if (p != null && p.side == by && p.type == KING) return true
            }
        }
        return slideAttack(f, r, DIAGONALS, by, BISHOP) || slideAttack(f, r, STRAIGHTS, by, ROOK)
    }

    private fun slideAttack(f: Int, r: Int, dirs: Array<Pair<Int, Int>>, by: Side, slider: PieceType): Boolean {
        for ((df, dr) in dirs) {
            var cf = f + df
            var cr = r + dr
            while (Sq.inBoard(cf, cr)) {
                val p = board[Sq.of(cf, cr)]
                if (p != null) {
                    if (p.side == by && (p.type == slider || p.type == QUEEN)) return true
                    break
                }
                cf += df
                cr += dr
            }
        }
        return false
    }

    // ---------------------------------------------------------------- geração de lances

    /** Todos os lances legais para quem está na vez. */
    fun legalMoves(): List<Move> {
        val result = ArrayList<Move>(40)
        for (m in pseudoLegalMoves()) {
            if (!apply(m).isInCheck(turn)) result.add(m)
        }
        return result
    }

    private fun pseudoLegalMoves(): List<Move> {
        val moves = ArrayList<Move>(64)
        for (from in 0..63) {
            val p = board[from] ?: continue
            if (p.side != turn) continue
            when (p.type) {
                PAWN -> genPawn(from, moves)
                KNIGHT -> genSteps(from, KNIGHT_DELTAS, moves)
                KING -> {
                    genSteps(from, KING_DELTAS, moves)
                    genCastling(from, moves)
                }
                BISHOP -> genSlides(from, DIAGONALS, moves)
                ROOK -> genSlides(from, STRAIGHTS, moves)
                QUEEN -> {
                    genSlides(from, DIAGONALS, moves)
                    genSlides(from, STRAIGHTS, moves)
                }
            }
        }
        return moves
    }

    private fun genSteps(from: Int, deltas: Array<Pair<Int, Int>>, out: MutableList<Move>) {
        val f = Sq.file(from)
        val r = Sq.rank(from)
        for ((df, dr) in deltas) {
            val nf = f + df
            val nr = r + dr
            if (!Sq.inBoard(nf, nr)) continue
            val to = Sq.of(nf, nr)
            val target = board[to]
            if (target == null || target.side != turn) out.add(Move(from, to))
        }
    }

    private fun genSlides(from: Int, dirs: Array<Pair<Int, Int>>, out: MutableList<Move>) {
        val f = Sq.file(from)
        val r = Sq.rank(from)
        for ((df, dr) in dirs) {
            var cf = f + df
            var cr = r + dr
            while (Sq.inBoard(cf, cr)) {
                val to = Sq.of(cf, cr)
                val target = board[to]
                if (target == null) {
                    out.add(Move(from, to))
                } else {
                    if (target.side != turn) out.add(Move(from, to))
                    break
                }
                cf += df
                cr += dr
            }
        }
    }

    private fun genPawn(from: Int, out: MutableList<Move>) {
        val f = Sq.file(from)
        val r = Sq.rank(from)
        val dir = if (turn == Side.WHITE) 1 else -1
        val startRank = if (turn == Side.WHITE) 1 else 6
        val promoRank = if (turn == Side.WHITE) 7 else 0
        val nr = r + dir
        if (nr !in 0..7) return

        val one = Sq.of(f, nr)
        if (board[one] == null) {
            addPawnMove(from, one, promoRank, out)
            if (r == startRank) {
                val two = Sq.of(f, r + 2 * dir)
                if (board[two] == null) out.add(Move(from, two))
            }
        }
        for (df in intArrayOf(-1, 1)) {
            val cf = f + df
            if (cf !in 0..7) continue
            val to = Sq.of(cf, nr)
            val target = board[to]
            if (target != null && target.side != turn) {
                addPawnMove(from, to, promoRank, out)
            } else if (target == null && to == enPassant) {
                out.add(Move(from, to))
            }
        }
    }

    private fun addPawnMove(from: Int, to: Int, promoRank: Int, out: MutableList<Move>) {
        if (Sq.rank(to) == promoRank) {
            out.add(Move(from, to, QUEEN))
            out.add(Move(from, to, ROOK))
            out.add(Move(from, to, BISHOP))
            out.add(Move(from, to, KNIGHT))
        } else {
            out.add(Move(from, to))
        }
    }

    private fun genCastling(from: Int, out: MutableList<Move>) {
        val home = if (turn == Side.WHITE) 4 else 60
        if (from != home) return
        val opp = turn.opposite
        if (isAttacked(home, opp)) return

        val canKingSide = if (turn == Side.WHITE) castling.whiteKing else castling.blackKing
        val canQueenSide = if (turn == Side.WHITE) castling.whiteQueen else castling.blackQueen

        if (canKingSide && isRook(home + 3) &&
            board[home + 1] == null && board[home + 2] == null &&
            !isAttacked(home + 1, opp) && !isAttacked(home + 2, opp)
        ) {
            out.add(Move(home, home + 2))
        }
        if (canQueenSide && isRook(home - 4) &&
            board[home - 1] == null && board[home - 2] == null && board[home - 3] == null &&
            !isAttacked(home - 1, opp) && !isAttacked(home - 2, opp)
        ) {
            out.add(Move(home, home - 2))
        }
    }

    private fun isRook(sq: Int): Boolean {
        val p = board[sq]
        return p != null && p.type == ROOK && p.side == turn
    }

    // ---------------------------------------------------------------- aplicar lance

    /** Devolve a posição resultante de jogar [m] (assume que o lance é pseudo-legal). */
    fun apply(m: Move): Position {
        val nb = board.copyOf()
        val piece = nb[m.from] ?: throw IllegalArgumentException("Casa de origem vazia: ${Sq.name(m.from)}")
        val captured = nb[m.to]
        var captureHappened = captured != null

        nb[m.from] = null

        // En passant: peão anda na diagonal para uma casa vazia -> captura o peão "ao lado".
        if (piece.type == PAWN && captured == null && Sq.file(m.from) != Sq.file(m.to)) {
            nb[Sq.of(Sq.file(m.to), Sq.rank(m.from))] = null
            captureHappened = true
        }

        nb[m.to] = if (m.promotion != null) Piece(m.promotion, piece.side) else piece

        // Roque: move também a torre.
        if (piece.type == KING && abs(m.to - m.from) == 2) {
            if (m.to > m.from) {
                nb[m.from + 1] = nb[m.from + 3]
                nb[m.from + 3] = null
            } else {
                nb[m.from - 1] = nb[m.from - 4]
                nb[m.from - 4] = null
            }
        }

        var rights = castling
        if (piece.type == KING) rights = rights.withoutKing(piece.side)
        rights = rights.withoutRookSquare(m.from).withoutRookSquare(m.to)

        val newEnPassant = if (piece.type == PAWN && abs(m.to - m.from) == 16) (m.from + m.to) / 2 else null

        return Position(
            board = nb,
            turn = turn.opposite,
            castling = rights,
            enPassant = newEnPassant,
            halfmoveClock = if (piece.type == PAWN || captureHappened) 0 else halfmoveClock + 1,
            fullmoveNumber = if (turn == Side.BLACK) fullmoveNumber + 1 else fullmoveNumber,
        )
    }

    // ---------------------------------------------------------------- fim de jogo

    fun hasInsufficientMaterial(): Boolean {
        val others = ArrayList<Pair<Int, Piece>>()
        for (sq in 0..63) {
            val p = board[sq] ?: continue
            if (p.type != KING) others.add(sq to p)
        }
        if (others.isEmpty()) return true
        if (others.size == 1) {
            val t = others[0].second.type
            return t == BISHOP || t == KNIGHT
        }
        if (others.all { it.second.type == BISHOP }) {
            // só bispos, todos em casas da mesma cor
            val colors = others.map { (Sq.file(it.first) + Sq.rank(it.first)) % 2 }.toSet()
            return colors.size == 1
        }
        return false
    }

    // ---------------------------------------------------------------- FEN

    fun toFen(): String {
        val sb = StringBuilder()
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = board[Sq.of(file, rank)]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.fenChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(' ').append(if (turn == Side.WHITE) 'w' else 'b')
        sb.append(' ').append(castling.toFen())
        sb.append(' ').append(if (enPassant != null) Sq.name(enPassant) else "-")
        sb.append(' ').append(halfmoveClock)
        sb.append(' ').append(fullmoveNumber)
        return sb.toString()
    }

    /** Chave para detectar repetição de posição (FEN sem os contadores). */
    fun repetitionKey(): String = toFen().split(" ").take(4).joinToString(" ")

    companion object {
        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun initial(): Position = fromFen(START_FEN)

        fun fromFen(fen: String): Position {
            val parts = fen.trim().split(" ")
            val board = arrayOfNulls<Piece>(64)
            var rank = 7
            var file = 0
            for (ch in parts[0]) {
                when {
                    ch == '/' -> {
                        rank--
                        file = 0
                    }
                    ch.isDigit() -> file += ch - '0'
                    else -> {
                        board[Sq.of(file, rank)] = Piece.fromFenChar(ch)
                        file++
                    }
                }
            }
            val turn = if (parts.getOrElse(1) { "w" } == "w") Side.WHITE else Side.BLACK
            val c = parts.getOrElse(2) { "-" }
            val ep = parts.getOrElse(3) { "-" }
            return Position(
                board = board,
                turn = turn,
                castling = Castling('K' in c, 'Q' in c, 'k' in c, 'q' in c),
                enPassant = if (ep == "-") null else Sq.parse(ep),
                halfmoveClock = parts.getOrElse(4) { "0" }.toInt(),
                fullmoveNumber = parts.getOrElse(5) { "1" }.toInt(),
            )
        }
    }
}
