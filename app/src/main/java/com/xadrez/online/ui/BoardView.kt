package com.xadrez.online.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.xadrez.online.engine.Move
import com.xadrez.online.engine.Piece
import com.xadrez.online.engine.PieceType
import com.xadrez.online.engine.Position
import com.xadrez.online.engine.Side
import com.xadrez.online.engine.Sq

/** Uma peça na tela: [id] fixo (para animar), qual peça é e em que casa está. */
data class SpriteUi(val id: Int, val piece: Piece, val square: Int)

// Madeira clara e escura, com pequenas variações de tom entre as casas.
private val LightTones = listOf(Color(0xFFEBD2A0), Color(0xFFF1DCB1), Color(0xFFE6CB98))
private val DarkTones = listOf(Color(0xFF8B5B3A), Color(0xFF7D4F31), Color(0xFF94633F))

private val SelectedOverlay = Color(0x99FFEB3B)
private val LastMoveOverlay = Color(0x66FFEB3B)
private val CheckOverlay = Color(0xCCE53935)
private val HintColor = Color(0x66000000)

private fun squareBrush(light: Boolean, sq: Int): Brush {
    val tones = if (light) LightTones else DarkTones
    return Brush.linearGradient(listOf(tones[sq % 3], tones[(sq / 3 + 1) % 3]))
}

/** Símbolo Unicode preenchido. */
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
    sprites: List<SpriteUi>,
    movedId: Int?,
    selected: Int?,
    targets: List<Move>,
    lastMove: Move?,
    checkSquare: Int?,
    flipped: Boolean,
    onSquareClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetSquares = targets.map { it.to }.toSet()

    BoxWithConstraints(modifier.aspectRatio(1f)) {
        val cell = maxWidth / 8

        // Camada 1: casas (cor, destaques, dicas e toques)
        Column(Modifier.fillMaxSize()) {
            for (row in 0..7) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0..7) {
                        val file = if (flipped) 7 - col else col
                        val rank = if (flipped) row else 7 - row
                        val sq = Sq.of(file, rank)
                        SquareCell(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            sq = sq,
                            light = (file + rank) % 2 == 1,
                            hasPiece = position.pieceAt(sq) != null,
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

        // Camada 2: peças (deslizam entre as casas). Não captura toques.
        Box(Modifier.fillMaxSize()) {
            for (s in sprites) {
                key(s.id) {
                    PieceSprite(s, cell, flipped, isMoving = s.id == movedId)
                }
            }
        }
    }
}

@Composable
private fun SquareCell(
    modifier: Modifier,
    sq: Int,
    light: Boolean,
    hasPiece: Boolean,
    isSelected: Boolean,
    isLastMove: Boolean,
    isCheck: Boolean,
    isTarget: Boolean,
    rankLabel: String?,
    fileLabel: String?,
    onClick: () -> Unit,
) {
    val overlay = when {
        isCheck -> CheckOverlay
        isSelected -> SelectedOverlay
        isLastMove -> LastMoveOverlay
        else -> null
    }
    var bg = modifier.background(squareBrush(light, sq))
    if (overlay != null) bg = bg.background(overlay)
    val labelColor = if (light) DarkTones[0] else LightTones[0]

    BoxWithConstraints(bg.clickable(onClick = onClick)) {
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

        if (isTarget) {
            if (hasPiece) {
                Box(Modifier.fillMaxSize().border(cell * 0.08f, HintColor, CircleShape))
            } else {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(cell * 0.3f)
                        .background(HintColor, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun PieceSprite(sprite: SpriteUi, cell: Dp, flipped: Boolean, isMoving: Boolean) {
    val file = Sq.file(sprite.square)
    val rank = Sq.rank(sprite.square)
    val col = if (flipped) 7 - file else file
    val row = if (flipped) rank else 7 - rank

    val spec = tween<Dp>(durationMillis = 260, easing = FastOutSlowInEasing)
    val x by animateDpAsState(cell * col, spec, label = "x")
    val y by animateDpAsState(cell * row, spec, label = "y")

    val isWhite = sprite.piece.side == Side.WHITE
    val brush = if (isWhite) {
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEFE3C6), Color(0xFFBFAE86)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF5A5A5A), Color(0xFF1E1E1E), Color(0xFF000000)))
    }
    val shadow = if (isWhite) {
        Shadow(Color(0xFF2B1A0D), Offset(0f, 0f), 7f)
    } else {
        Shadow(Color(0xAAFFFFFF), Offset(0f, 0f), 5f)
    }
    val fontSize = with(LocalDensity.current) { (cell * 0.78f).toSp() }

    Box(
        Modifier
            .offset(x, y)
            .size(cell)
            .zIndex(if (isMoving) 1f else 0f),
    ) {
        // sombra no "chão" do tabuleiro
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = cell * 0.07f)
                .size(cell * 0.62f, cell * 0.12f)
                .background(Color(0x55000000), CircleShape),
        )
        Text(
            text = pieceGlyph(sprite.piece),
            fontSize = fontSize,
            style = TextStyle(brush = brush, shadow = shadow),
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
