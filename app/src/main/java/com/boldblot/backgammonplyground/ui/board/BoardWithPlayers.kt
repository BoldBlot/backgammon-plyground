package com.boldblot.backgammonplyground.ui.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boldblot.backgammonplyground.ui.review.BoardCapture

/** Dark band colour joined to the board's frame. */
val STRIP_BG = Color(0xFF2C2C2E)
private val STRIP_TEXT = Color(0xFFF2F2F7)
private val STRIP_DETAIL = Color(0xFFAEAEB2)
private val STRIP_TAG_BG = Color(0xFF48484A)
private val STRIP_RING = Color(0xFFF2F2F7)

val SLIM_STRIP_HEIGHT = 22.dp
val FULL_STRIP_HEIGHT = 32.dp
private const val BOARD_ASPECT_RATIO = 1.38f

/** Content of one player band above or below a board. */
data class PlayerStripInfo(
    val name: String,
    val detail: String = "",
    val score: String = "",
    val away: String = "",
    val tag: String? = null,
    val checker: Color,
    val rim: Color,
    val onRoll: Boolean = false,
)

/** Formats a player's score for the strip: net points in unlimited games, "2-away" or "3/5" in matches. */
fun stripScoreParts(
    score: Int,
    oppScore: Int,
    matchLength: Int,
    scoreAway: Boolean,
): Pair<String, String> = when {
    matchLength <= 0 -> {
        val net = score - oppScore
        (if (net > 0) "+$net" else "$net") to ""
    }
    scoreAway -> "" to "${(matchLength - score).coerceAtLeast(0)}-away"
    else -> "$score/$matchLength" to "${(matchLength - score).coerceAtLeast(0)}-away"
}

/** Returns "Crawford" or "Post-Crawford" when applicable to a match score. */
fun stripMatchTag(matchLength: Int, score: Int, oppScore: Int, crawford: Boolean): String? {
    if (matchLength <= 0) return null
    val oneAway = minOf(matchLength - score, matchLength - oppScore) == 1
    return when {
        crawford -> "Crawford"
        oneAway -> "Post-Crawford"
        else -> null
    }
}

/** Cuts [name] to at most [max] characters for compact chart axis labels. */
fun shortPlayerName(name: String, max: Int = 10): String {
    val clean = name.trim().ifEmpty { "Player" }
    return if (clean.length <= max) clean else clean.take(max - 1) + "…"
}

/** Helper to build a [PlayerStripInfo] from match score values. */
fun playerStripInfo(
    name: String,
    score: Int,
    oppScore: Int,
    matchLength: Int,
    scoreAway: Boolean,
    crawford: Boolean,
    checker: Color,
    rim: Color,
    onRoll: Boolean,
    detail: String = "",
): PlayerStripInfo {
    val (sc, away) = stripScoreParts(score, oppScore, matchLength, scoreAway)
    return PlayerStripInfo(
        name = name.ifBlank { "Player" },
        detail = detail,
        score = sc,
        away = away,
        tag = stripMatchTag(matchLength, score, oppScore, crawford),
        checker = checker,
        rim = rim,
        onRoll = onRoll,
    )
}

/**
 * Draws a board framed by slim player strips ([showStrips] = true) and optionally records full-size
 * strips into [capture] for shared images without changing the on-screen layout.
 */
@Composable
fun BoardWithPlayers(
    top: PlayerStripInfo,
    bottom: PlayerStripInfo,
    modifier: Modifier = Modifier,
    capture: BoardCapture? = null,
    showStrips: Boolean = true,
    extraHeight: Dp = 0.dp,
    bottomExtra: (@Composable () -> Unit)? = null,
    board: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val stripOverhead = if (showStrips) SLIM_STRIP_HEIGHT * 2 else 0.dp
        val overhead = stripOverhead + extraHeight
        val width = if (maxHeight != Dp.Infinity) {
            minOf(maxWidth, (maxHeight - overhead).coerceAtLeast(0.dp) * BOARD_ASPECT_RATIO)
        } else {
            maxWidth
        }
        Column(Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally) {
            if (showStrips) PlayerBand(top, isTop = true, full = false, Modifier.fillMaxWidth())
            board(Modifier.fillMaxWidth().aspectRatio(BOARD_ASPECT_RATIO).then(capture?.modifier ?: Modifier))
            if (showStrips) PlayerBand(bottom, isTop = false, full = false, Modifier.fillMaxWidth())
            bottomExtra?.invoke()
            // Hidden full strips recorded only for shared images (take zero height and no taps).
            if (capture != null) {
                Box(Modifier.fillMaxWidth().height(0.dp).clipToBounds()) {
                    Column(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true)) {
                        PlayerBand(top, isTop = true, full = true, Modifier.fillMaxWidth().then(capture.topModifier))
                        PlayerBand(bottom, isTop = false, full = true, Modifier.fillMaxWidth().then(capture.bottomModifier))
                    }
                }
            }
        }
    }
}

/**
 * Records full-size top and bottom strips into [capture] when the screen itself shows cards or no strips.
 */
@Composable
fun HiddenFullStrips(
    top: PlayerStripInfo,
    bottom: PlayerStripInfo,
    capture: BoardCapture,
    width: Dp,
) {
    Box(Modifier.width(width).height(0.dp).clipToBounds()) {
        Column(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true)) {
            PlayerBand(top, isTop = true, full = true, Modifier.fillMaxWidth().then(capture.topModifier))
            PlayerBand(bottom, isTop = false, full = true, Modifier.fillMaxWidth().then(capture.bottomModifier))
        }
    }
}

@Composable
fun PlayerBand(
    info: PlayerStripInfo,
    isTop: Boolean,
    full: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = if (isTop) RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp) else RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
    val height = if (full) FULL_STRIP_HEIGHT else SLIM_STRIP_HEIGHT
    Row(
        modifier
            .height(height)
            .clip(shape)
            .background(STRIP_BG)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val dotSize = if (full) 13.dp else 11.dp
        val ringPad = if (info.onRoll) 2.dp else 0.dp
        Box(
            Modifier
                .size(dotSize + ringPad * 2)
                .then(if (info.onRoll) Modifier.border(1.5.dp, STRIP_RING, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(info.checker)
                    .border(1.dp, info.rim, CircleShape),
            )
        }
        if (full && info.detail.isNotBlank()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    info.name,
                    color = STRIP_TEXT,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (info.onRoll) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    info.detail,
                    color = STRIP_DETAIL,
                    fontSize = 9.5.sp,
                    lineHeight = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Text(
                info.name,
                modifier = Modifier.weight(1f),
                color = STRIP_TEXT,
                fontSize = if (full) 12.sp else 11.sp,
                lineHeight = 13.sp,
                fontWeight = if (info.onRoll) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        info.tag?.let { tag ->
            Text(
                tag,
                color = STRIP_TEXT,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(STRIP_TAG_BG)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
        if (info.away.isNotEmpty() && info.score.isNotEmpty()) {
            Text(
                info.away,
                color = STRIP_DETAIL,
                fontSize = if (full) 10.5.sp else 10.sp,
                lineHeight = 12.sp,
                maxLines = 1,
                softWrap = false,
            )
        }
        val right = info.score.ifEmpty { info.away }
        if (right.isNotEmpty()) {
            Spacer(Modifier.width(2.dp))
            Text(
                right,
                color = STRIP_TEXT,
                fontSize = if (full) 12.sp else 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
