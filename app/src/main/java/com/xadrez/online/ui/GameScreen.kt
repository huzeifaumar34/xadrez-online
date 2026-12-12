package com.xadrez.online.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xadrez.online.GameViewModel
import com.xadrez.online.engine.GameStatus
import com.xadrez.online.engine.Piece
import com.xadrez.online.engine.PieceType
import com.xadrez.online.engine.Side

private val ScreenBackground = Color(0xFF312E2B)

@Composable
fun GameScreen(vm: GameViewModel = viewModel()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .systemBarsPadding()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Xadrez Online", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(statusText(vm), color = Color.White, fontSize = 18.sp)
        Spacer(Modifier.height(16.dp))

        BoardView(
            position = vm.position,
            selected = vm.selected,
            targets = vm.targets,
            lastMove = vm.lastMove,
            checkSquare = vm.checkSquare,
            flipped = vm.flipped,
            onSquareClick = vm::onSquareClick,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = vm::newGame, modifier = Modifier.weight(1f)) { Text("Nova") }
            OutlinedButton(
                onClick = vm::undo,
                enabled = vm.canUndo,
                modifier = Modifier.weight(1f),
            ) { Text("Desfazer") }
            OutlinedButton(onClick = vm::flip, modifier = Modifier.weight(1f)) { Text("Virar") }
        }
    }

    val promotion = vm.pendingPromotion
    if (promotion != null) {
        PromotionDialog(
            side = vm.position.turn,
            onPick = vm::choosePromotion,
            onDismiss = vm::cancelPromotion,
        )
    }
}

private fun statusText(vm: GameViewModel): String {
    val turn = vm.position.turn
    val turnName = if (turn == Side.WHITE) "brancas" else "pretas"
    return when (vm.status) {
        GameStatus.ONGOING ->
            if (vm.checkSquare != null) "Vez das $turnName — Xeque!" else "Vez das $turnName"
        GameStatus.CHECKMATE ->
            "Xeque-mate! " + (if (turn == Side.WHITE) "Pretas" else "Brancas") + " vencem"
        GameStatus.STALEMATE -> "Empate por afogamento"
        GameStatus.DRAW_INSUFFICIENT_MATERIAL -> "Empate: material insuficiente"
        GameStatus.DRAW_FIFTY_MOVES -> "Empate: regra dos 50 lances"
        GameStatus.DRAW_REPETITION -> "Empate: tripla repetição"
    }
}

@Composable
private fun PromotionDialog(side: Side, onPick: (PieceType) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        title = { Text("Promover peão para:") },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (type in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                    OutlinedButton(
                        onClick = { onPick(type) },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(56.dp),
                    ) {
                        Text(
                            text = pieceGlyph(Piece(type, side)),
                            fontSize = 32.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
    )
}
