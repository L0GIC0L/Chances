package com.l0gic0l.chances.tools

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.PlayingCard
import com.l0gic0l.chances.data.ResultInfo
import com.l0gic0l.chances.data.odds
import com.l0gic0l.chances.ui.components.ChanceButton
import com.l0gic0l.chances.ui.components.Polygons
import com.l0gic0l.chances.ui.components.QuietButton
import com.l0gic0l.chances.ui.components.ResultCard
import com.l0gic0l.chances.ui.components.StatPill
import com.l0gic0l.chances.ui.components.ToolScreen
import com.l0gic0l.chances.ui.components.pathIn
import com.l0gic0l.chances.ui.components.rememberCelebration
import com.l0gic0l.chances.ui.components.rememberHaptics
import com.l0gic0l.chances.ui.theme.Accent
import com.l0gic0l.chances.ui.theme.LocalJewels
import kotlinx.coroutines.launch
import kotlin.math.sin

private val Suits = listOf("\u2660\uFE0E", "\u2665\uFE0E", "\u2666\uFE0E", "\u2663\uFE0E")
private val SuitNames = listOf("Spades", "Hearts", "Diamonds", "Clubs")
private val RankNames = listOf("", "Ace", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Jack", "Queen", "King")
private fun rankLabel(r: Int) = when (r) { 1 -> "A"; 11 -> "J"; 12 -> "Q"; 13 -> "K"; else -> "$r" }
private val CardRed = Color(0xFFB0283F)
private val CardInk = Color(0xFF1E2230)
private val Ivory = Color(0xFFFDF9F0)
private val Gilt = Color(0xFFE2C27A)

@Composable
fun CardsScreen(vm: ChancesViewModel, onBack: (() -> Unit)?) {
    val tool = Tool.Cards
    val accent = tool.accent
    val m = vm.cards
    val scope = rememberCoroutineScope()
    val celebration = rememberCelebration()
    val haptics = rememberHaptics()
    val tm = rememberTextMeasurer()
    val flight = remember { Animatable(1f) }
    val riffle = remember { Animatable(0f) }
    var busy by remember { mutableStateOf(false) }

    fun draw() {
        if (busy || m.deck.isEmpty()) return
        busy = true
        scope.launch {
            val before = m.deck.size
            val card = m.deck.removeAt(m.deck.lastIndex)
            m.drawn.add(card)
            haptics.press()
            flight.snapTo(0f)
            flight.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
            val name = "${RankNames[card.rank]} of ${SuitNames[card.suit]}"
            m.result = ResultInfo(name, "${odds(1, before.toLong())} · ${m.deck.size} left in the deck")
            vm.record(tool, name, "Card ${52 - m.deck.size} of 52")
            haptics.success()
            val festive = if (card.suit == 1 || card.suit == 2) listOf(CardRed, Color(0xFFF4B2C2), Gilt, Ivory) else listOf(CardInk, Gilt, Ivory, Color(0xFF9DB8FF))
            celebration.fire(festive, Offset(0.7f, 0.42f), big = card.rank == 1 || card.rank >= 11)
            busy = false
        }
    }

    fun shuffle() {
        if (busy) return
        busy = true
        scope.launch {
            haptics.heavy()
            m.reset()
            repeat(2) {
                riffle.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
                haptics.tick()
                riffle.animateTo(0f, spring(0.55f, 500f))
            }
            busy = false
        }
    }

    ToolScreen(
        tool = tool,
        onBack = onBack,
        celebration = celebration,
        stage = {
            BoxWithConstraints(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { draw() }) {
                val cardW = minOf(maxWidth * 0.38f, maxHeight * 0.56f / 1.4f)
                val cardH = cardW * 1.4f
                val apart = minOf(maxWidth * 0.22f, cardW * 0.62f)
                // A full deck lies in the middle and makes room for the first card.
                val aside by animateFloatAsState(if (m.drawn.isEmpty()) 0f else 1f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "aside")
                val deckX = maxWidth / 2 - apart * aside - cardW / 2
                val centerX = maxWidth / 2 + apart - cardW / 2
                val cardY = maxHeight * 0.42f - cardH / 2
                val fanH = maxHeight * 0.17f
                val fanW = fanH / 1.4f

                // Fan of earlier draws along the bottom
                val earlier = m.drawn.dropLast(1).takeLast(7)
                earlier.forEachIndexed { i, c ->
                    key(c) {
                        val appear = remember { Animatable(0f) }
                        LaunchedEffect(Unit) { appear.animateTo(1f, spring(0.6f, 300f)) }
                        val mid = (earlier.size - 1) / 2f
                        PlayingCardView(
                            c, faceUp = true, tm = tm, width = fanW,
                            modifier = Modifier
                                .offset(x = maxWidth / 2 - fanW / 2 + fanW * 0.62f * (i - mid), y = maxHeight - fanH - 14.dp)
                                .graphicsLayer {
                                    rotationZ = (i - mid) * 5f
                                    alpha = appear.value.coerceIn(0f, 1f)
                                    translationY = (1f - appear.value) * -120f
                                },
                        )
                    }
                }

                // Deck
                val layers = minOf(8, (m.deck.size + 6) / 7)
                for (k in 0 until layers) {
                    val side = if (k % 2 == 0) -1f else 1f
                    PlayingCardView(
                        null, faceUp = false, tm = tm, width = cardW,
                        modifier = Modifier
                            .offset(x = deckX - (k * 1.5).dp, y = cardY - (k * 2).dp)
                            .graphicsLayer {
                                translationX = side * riffle.value * cardW.toPx() * 0.55f
                                rotationZ = side * riffle.value * 14f + (k - layers / 2f) * 0.6f
                            },
                    )
                }
                if (m.deck.isEmpty()) {
                    Text("Empty", Modifier.offset(x = deckX + cardW * 0.25f, y = cardY + cardH * 0.45f), style = MaterialTheme.typography.titleMedium)
                }

                // The card in flight / face up
                m.drawn.lastOrNull()?.let { card ->
                    val f = flight.value
                    val x = deckX + (centerX - deckX) * f
                    val arc = sin(f * Math.PI.toFloat()) * cardH.value * 0.25f
                    PlayingCardView(
                        card, faceUp = f > 0.5f, tm = tm, width = cardW,
                        modifier = Modifier
                            .offset(x = x, y = cardY - arc.dp)
                            .graphicsLayer {
                                rotationY = 180f * (1f - f)
                                rotationZ = -10f * (1f - f) + 3f * sin(f * Math.PI.toFloat())
                                scaleX = 1f + 0.15f * sin(f * Math.PI.toFloat()); scaleY = scaleX
                                cameraDistance = 18f * density
                            },
                    )
                }
            }
        },
        controls = {
            ResultCard(m.result, accent, "Tap the table to draw a card")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatPill("In deck", "${m.deck.size}", accent, Modifier.weight(1f))
                StatPill("Drawn", "${m.drawn.size}", accent, Modifier.weight(1f))
                val reds = m.drawn.count { it.suit == 1 || it.suit == 2 }
                StatPill("Red / Black", "$reds / ${m.drawn.size - reds}", accent, Modifier.weight(1.3f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChanceButton("Draw", Icons.Rounded.Style, accent, Modifier.weight(1f), enabled = !busy && m.deck.isNotEmpty()) { draw() }
                QuietButton("New deck", Icons.Rounded.Shuffle, Modifier.weight(1f), enabled = !busy) { shuffle() }
            }
        },
    )
}

/** A playing card; the caller shows the back while the card is turned more than 90° in a 3D flip. */
@Composable
private fun PlayingCardView(card: PlayingCard?, faceUp: Boolean, tm: TextMeasurer, width: Dp, modifier: Modifier = Modifier) {
    val accent = Tool.Cards.accent
    val trim = LocalJewels.current.trim
    Box(modifier.size(width, width * 1.4f)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCardShadow()
        }
        Canvas(Modifier.fillMaxSize()) {
            if (card != null && faceUp) drawCardFace(card, tm) else drawCardBack(accent, trim)
        }
    }
}

private fun DrawScope.drawCardShadow() {
    drawRoundRect(Color.Black.copy(alpha = 0.18f), Offset(size.width * 0.03f, size.height * 0.03f), size, CornerRadius(size.width * 0.09f))
}

private fun DrawScope.drawCardBack(accent: Accent, trim: Accent) {
    val cr = CornerRadius(size.width * 0.09f)
    drawRoundRect(Brush.linearGradient(listOf(accent.deep, lerp(accent.deep, Color.Black, 0.35f)), Offset.Zero, Offset(size.width, size.height)), cornerRadius = cr)
    val inset = size.width * 0.08f
    drawRoundRect(trim.light.copy(alpha = 0.8f), Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), CornerRadius(size.width * 0.05f), style = Stroke(size.width * 0.012f))
    clipRect(inset, inset, size.width - inset, size.height - inset) {
        val step = size.width * 0.12f
        var x = -size.height
        while (x < size.width + size.height) {
            drawLine(trim.light.copy(alpha = 0.22f), Offset(x, 0f), Offset(x + size.height, size.height), size.width * 0.008f)
            drawLine(trim.light.copy(alpha = 0.22f), Offset(x + size.height, 0f), Offset(x, size.height), size.width * 0.008f)
            x += step
        }
    }
    val es = size.width * 0.42f
    translate(size.width / 2 - es / 2, size.height / 2 - es / 2) {
        drawPath(Polygons.sunny.pathIn(Size(es, es)), Brush.linearGradient(listOf(trim.light, trim.main), Offset.Zero, Offset(es, es)))
    }
}

private fun DrawScope.drawCardFace(card: PlayingCard, tm: TextMeasurer) {
    val w = size.width; val h = size.height
    val color = if (card.suit == 1 || card.suit == 2) CardRed else CardInk
    drawRoundRect(Ivory, cornerRadius = CornerRadius(w * 0.09f))
    drawRoundRect(Color(0xFFE5DCC8), cornerRadius = CornerRadius(w * 0.09f), style = Stroke(w * 0.012f))
    val corner = tm.measure(
        "${rankLabel(card.rank)}\n${Suits[card.suit]}",
        TextStyle(fontSize = (w * 0.15f).toSp(), lineHeight = (w * 0.16f).toSp(), fontWeight = FontWeight.Bold, color = color, fontFamily = FontFamily.Serif),
    )
    drawText(corner, topLeft = Offset(w * 0.07f, h * 0.04f))
    rotate(180f) { drawText(corner, topLeft = Offset(w * 0.07f, h * 0.04f)) }

    if (card.rank >= 11) {
        val inset = w * 0.22f
        drawRoundRect(Gilt, Offset(inset, h * 0.2f), Size(w - inset * 2, h * 0.6f), CornerRadius(w * 0.05f), style = Stroke(w * 0.015f))
        val big = tm.measure(rankLabel(card.rank), TextStyle(fontSize = (w * 0.42f).toSp(), fontWeight = FontWeight.Bold, color = color, fontFamily = FontFamily.Serif))
        drawText(big, topLeft = Offset((w - big.size.width) / 2f, h * 0.5f - big.size.height * 0.62f))
        val small = tm.measure(Suits[card.suit], TextStyle(fontSize = (w * 0.18f).toSp(), color = color))
        drawText(small, topLeft = Offset((w - small.size.width) / 2f, h * 0.58f))
    } else {
        val big = tm.measure(Suits[card.suit], TextStyle(fontSize = (w * if (card.rank == 1) 0.62f else 0.44f).toSp(), color = color))
        drawText(big, topLeft = Offset((w - big.size.width) / 2f, (h - big.size.height) / 2f))
    }
}

