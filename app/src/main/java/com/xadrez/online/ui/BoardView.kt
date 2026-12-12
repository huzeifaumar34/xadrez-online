package com.xadrez.online.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xadrez.online.engine.Move
import com.xadrez.online.engine.Piece
import com.xadrez.online.engine.PieceType
import com.xadrez.online.engine.Position
import com.xadrez.online.engine.Side
import com.xadrez.online.engine.Sq

private val LightSquare = Color(0xFFEEEED2)
private val DarkSquare = Color(0xFF769656)
private val LastMoveLight = Color(0xFFF5F682)
private val LastMoveDark = Color(0xFFBACA2B)
private val SelectedColor = Color(0xFFF6F669)
private val CheckColor = Color(0xFFE57373)
private val HintColor = Color(0x66000000)

/** Símbolo Unicode preenchido (as brancas ganham cor branca + contorno). */
fun pieceGlyph(p: Piece): String {
    val base = when (p.type) {
        PieceType.KING -> "\u265A"
        PieceType.QUEEN -> "\u265B"
        PieceType.ROOK -> "\u265C"
        PieceType.BISHOP -> "\u265D"
        PieceType.KNIGHT -> "\u265E"
        PieceType.PAWN -> "\u265F"
    }
    return base + "\uFE0E" // força aparência de texto (evita o emoji do peão)
}

@Composable
fun BoardView(
    position: Position,
    selected: Int?,
    targets: List<Move>,
    lastMove: Move?,
    checkSquare: Int?,
    flipped: Boolean,
    onSquareClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetSquares = targets.map { it.to }.toSet()

    Column(modifier.aspectRatio(1f)) {
        for (row in 0..7) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                for (col in 0..7) {
                    val file = if (flipped) 7 - col else col
                    val rank = if (flipped) row else 7 - row
                    val sq = Sq.of(file, rank)
                    SquareCell(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        light = (file + rank) % 2 == 1,
                        piece = position.pieceAt(sq),
                        isSelected = sq == selected,
                        isLastMove = lastMove != null && (sq == lastMove.from || sq == lastMove.to),
                        isCheck = sq == checkSquare,
                        isTarget = sq in targetSquares,
                        rankLabel = if (col == 0) "${rank + 1}" else null,
                        fileLabel = if (row == 7) "${'a' + file}" else null,
                        onClick = { onSquareClick(sq) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SquareCell(
    modifier: Modifier,
    light: Boolean,
    piece: Piece?,
    isSelected: Boolean,
    isLastMove: Boolean,
    isCheck: Boolean,
    isTarget: Boolean,
    rankLabel: String?,
    fileLabel: String?,
    onClick: () -> Unit,
) {
    val background = when {
        isCheck -> CheckColor
        isSelected -> SelectedColor
        isLastMove -> if (light) LastMoveLight else LastMoveDark
        else -> if (light) LightSquare else DarkSquare
    }
    val labelColor = if (light) DarkSquare else LightSquare

    BoxWithConstraints(modifier.background(background).clickable(onClick = onClick)) {
        val cell = maxWidth

        if (rankLabel != null) {
            Text(
                text = rankLabel,
                color = labelColor,
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(2.dp),
            )
        }
        if (fileLabel != null) {
            Text(
                text = fileLabel,
                color = labelColor,
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
            )
        }

        if (piece != null) {
            val fontSize = with(LocalDensity.current) { (cell * 0.78f).toSp() }
            val isWhite = piece.side == Side.WHITE
            Text(
                text = pieceGlyph(piece),
                color = if (isWhite) Color.White else Color(0xFF1B1B1B),
                fontSize = fontSize,
                style = TextStyle(
                    shadow = if (isWhite) Shadow(Color.Black, Offset(0f, 0f), 8f) else null,
                ),
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (isTarget) {
            if (piece == null) {
                androidx.compose.foundation.layout.Box(
                    Modifier.align(Alignment.Center).size(cell * 0.3f).background(HintColor, CircleShape),
                )
            } else {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize().border(cell * 0.08f, HintColor, CircleShape),
                )
            }
        }
    }
}
