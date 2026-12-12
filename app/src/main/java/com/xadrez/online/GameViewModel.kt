package com.xadrez.online

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.xadrez.online.engine.Game
import com.xadrez.online.engine.GameStatus
import com.xadrez.online.engine.Move
import com.xadrez.online.engine.PieceType
import com.xadrez.online.engine.Position
import com.xadrez.online.engine.Sq
import com.xadrez.online.ui.SpriteUi
import kotlin.math.abs

/**
 * Estado da tela. Fase 1: partida local, os dois jogadores usam o mesmo aparelho.
 *
 * Cada peça no tabuleiro tem um "id" fixo. É isso que permite animar: quando uma peça
 * muda de casa, o id continua o mesmo e a interface desliza a peça até a nova casa.
 */
class GameViewModel : ViewModel() {

    private val game = Game()
    private var legal: List<Move> = game.legalMoves()

    private var nextId = 0
    private var ids: Array<Int?> = Array<Int?>(64) { sq ->
        if (game.position.pieceAt(sq) != null) nextId++ else null
    }
    private val idHistory = ArrayList<Array<Int?>>()
    private val movedHistory = ArrayList<Int?>()

    var position: Position by mutableStateOf(game.position)
        private set
    var sprites: List<SpriteUi> by mutableStateOf(emptyList())
        private set
    var movedId: Int? by mutableStateOf(null)
        private set
    var status: GameStatus by mutableStateOf(GameStatus.ONGOING)
        private set
    var selected: Int? by mutableStateOf(null)
        private set
    var targets: List<Move> by mutableStateOf(emptyList())
        private set
    var lastMove: Move? by mutableStateOf(null)
        private set
    var checkSquare: Int? by mutableStateOf(null)
        private set
    var pendingPromotion: List<Move>? by mutableStateOf(null)
        private set
    var flipped: Boolean by mutableStateOf(false)
        private set
    var canUndo: Boolean by mutableStateOf(false)
        private set

    init {
        sync()
    }

    fun onSquareClick(sq: Int) {
        if (status != GameStatus.ONGOING || pendingPromotion != null) return

        if (selected != null) {
            val candidates = targets.filter { it.to == sq }
            if (candidates.size == 1) {
                play(candidates[0])
                return
            }
            if (candidates.size > 1) { // promoção: 4 lances para a mesma casa
                pendingPromotion = candidates
                return
            }
        }

        val piece = position.pieceAt(sq)
        if (piece != null && piece.side == position.turn && selected != sq) {
            selected = sq
            targets = legal.filter { it.from == sq }
        } else {
            clearSelection()
        }
    }

    fun choosePromotion(type: PieceType) {
        val move = pendingPromotion?.firstOrNull { it.promotion == type } ?: return
        play(move)
    }

    fun cancelPromotion() {
        pendingPromotion = null
    }

    fun newGame() {
        while (game.undo()) { /* volta ao início */ }
        // Restaura os ids iniciais: as peças "voltam para casa" deslizando.
        if (idHistory.isNotEmpty()) ids = idHistory[0]
        idHistory.clear()
        movedHistory.clear()
        movedId = null
        sync()
    }

    fun undo() {
        if (!game.undo()) return
        ids = idHistory.removeAt(idHistory.lastIndex)
        movedId = movedHistory.removeAt(movedHistory.lastIndex)
        sync()
    }

    fun flip() {
        flipped = !flipped
    }

    private fun play(move: Move) {
        val before = game.position
        if (!game.play(move)) return

        val piece = before.pieceAt(move.from)
        val next = ids.copyOf()
        val movingId = next[move.from]
        next[move.from] = null

        // En passant: o peão capturado está ao lado, não na casa de destino.
        if (piece != null && piece.type == PieceType.PAWN &&
            before.pieceAt(move.to) == null && Sq.file(move.from) != Sq.file(move.to)
        ) {
            next[Sq.of(Sq.file(move.to), Sq.rank(move.from))] = null
        }

        next[move.to] = movingId // sobrescreve o id da peça capturada, se houver

        // Roque: a torre também desliza.
        if (piece != null && piece.type == PieceType.KING && abs(move.to - move.from) == 2) {
            if (move.to > move.from) {
                next[move.from + 1] = next[move.from + 3]
                next[move.from + 3] = null
            } else {
                next[move.from - 1] = next[move.from - 4]
                next[move.from - 4] = null
            }
        }

        idHistory.add(ids)
        movedHistory.add(movedId)
        ids = next
        movedId = movingId
        sync()
    }

    private fun clearSelection() {
        selected = null
        targets = emptyList()
    }

    private fun sync() {
        position = game.position
        legal = game.legalMoves()
        status = game.status()
        lastMove = game.lastMove
        canUndo = game.canUndo
        checkSquare =
            if (position.isInCheck(position.turn)) position.kingSquare(position.turn) else null
        sprites = (0..63).mapNotNull { sq ->
            val id = ids[sq]
            val piece = position.pieceAt(sq)
            if (id != null && piece != null) SpriteUi(id, piece, sq) else null
        }
        selected = null
        targets = emptyList()
        pendingPromotion = null
    }
}
