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

/** Estado da tela. Fase 1: partida local, os dois jogadores usam o mesmo aparelho. */
class GameViewModel : ViewModel() {

    private val game = Game()
    private var legal: List<Move> = game.legalMoves()

    var position: Position by mutableStateOf(game.position)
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
        sync()
    }

    fun undo() {
        if (game.undo()) sync()
    }

    fun flip() {
        flipped = !flipped
    }

    private fun play(move: Move) {
        if (game.play(move)) sync()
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
        selected = null
        targets = emptyList()
        pendingPromotion = null
    }
}
