package com.xadrez.online.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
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

private val Cream = Color(0xFFF3E6CC)
private val Wood = Color(0xFF8B5A2B)
private val WoodDark = Color(0xFF3E2815)

@Composable
fun GameScreen(vm: GameViewModel = viewModel()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2E2014), Color(0xFF150E08))))
            .systemBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Xadrez Online", color = Cream, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .background(Color(0x33FFFFFF), RoundedCornerShape(50))
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(statusText(vm), color = Cream, fontSize = 17.sp)
        }

        Spacer(Modifier.height(20.dp))

        // Moldura de madeira
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(Color(0xFF6B4423), WoodDark, Color(0xFF5A3A22))),
                    RoundedCornerShape(10.dp),
                )
                .padding(10.dp),
        ) {
            BoardView(
                position = vm.position,
                sprites = vm.sprites,
                movedId = vm.movedId,
                selected = vm.selected,
                targets = vm.targets,
                lastMove = vm.lastMove,
                checkSquare = vm.checkSquare,
                flipped = vm.flipped,
                onSquareClick = vm::onSquareClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, Color(0xFF2B1A0D)),
            )
        }

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = vm::newGame,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Wood, contentColor = Cream),
            ) { Text("Nova") }
            OutlinedButton(
                onClick = vm::undo,
                enabled = vm.canUndo,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Cream),
            ) { Text("Desfazer") }
            OutlinedButton(
                onClick = vm::flip,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Cream),
            ) { Text("Virar") }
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
