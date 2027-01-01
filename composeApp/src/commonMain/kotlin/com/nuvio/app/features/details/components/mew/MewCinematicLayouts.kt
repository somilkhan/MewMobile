package com.nuvio.app.features.details.components

import com.nuvio.app.core.ui.mewPreviewImageModel
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvio.app.features.details.LocalMewDetailsRender
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.settings.MewBottomFade
import com.nuvio.app.features.settings.MewCinematicLayout
import com.nuvio.app.features.details.MewDetailsLook
import com.nuvio.app.features.details.MewDetailsRender
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.detail_logo_content_description
import nuvio.composeapp.generated.resources.mew_details_directed_by
import nuvio.composeapp.generated.resources.mew_details_starring
import nuvio.composeapp.generated.resources.mew_details_written_by
import org.jetbrains.compose.resources.stringResource
import com.nuvio.app.features.details.factor

/*
 * CH-01…05 Cinematic header layouts. Only active while the legacy Cinematic header flag is on
 * (resolver), so the upstream header keeps owning trailer controls; Mew adds band sizing, overlays
 * and the credits block through three one-line hooks in CinematicDetailHeader.
 */

/** CH-04 needs at least one credit line, otherwise it renders like Classic. */
internal fun MetaDetails.mewHasCredits(): Boolean = director.isNotEmpty() || writer.isNotEmpty() || cast.isNotEmpty()

/** Effective layout after data fallbacks (MewCinematicKnobsTest). */
internal fun mewEffectiveCinematicLayout(render: MewDetailsRender, meta: MetaDetails): MewCinematicLayout =
    when (val layout = render.cinematicLayout) {
        MewCinematicLayout.Credits -> if (meta.mewHasCredits()) layout else MewCinematicLayout.Classic
        MewCinematicLayout.LogoSpotlight -> if (meta.logo.isNullOrBlank()) MewCinematicLayout.Classic else layout
        MewCinematicLayout.PosterInset -> if (meta.poster.isNullOrBlank()) MewCinematicLayout.Classic else layout
        else -> layout
    }

/** CK-02 / layout band height. [classic] is the upstream height for the current width. */
internal fun mewCinematicBandHeight(classic: Dp, width: Dp, layout: MewCinematicLayout, look: MewDetailsLook): Dp {
    val base = when (layout) {
        MewCinematicLayout.Letterbox -> width / 2.39f
        MewCinematicLayout.Theatre -> (width * 1.1f).coerceIn(classic, 760.dp)
        else -> classic
    }
    return if (layout == MewCinematicLayout.Classic && look.cinematicHeight.factor == 1f) {
        classic
    } else {
        (base * look.cinematicHeight.factor).coerceIn(120.dp, 900.dp)
    }
}

/** CH-03 marquee sweep runs only when motion is allowed. */
internal fun mewMarqueeAnimated(look: MewDetailsLook): Boolean = !look.reducedMotion && !look.liteEffects

/** Hook: band height. Classic render returns [classic] unchanged. */
@Composable
internal fun mewCinematicBandHeight(classic: Dp, width: Dp, meta: MetaDetails): Dp {
    val render = LocalMewDetailsRender.current
    if (render.isClassic && render.look.cinematicHeight.factor == 1f) return classic
    return mewCinematicBandHeight(classic, width, mewEffectiveCinematicLayout(render, meta), render.look)
}

/** Hook: true when the layout prints the title as artwork, so the text title is hidden. */
@Composable
internal fun mewCinematicHidesTitle(meta: MetaDetails): Boolean =
    mewEffectiveCinematicLayout(LocalMewDetailsRender.current, meta) == MewCinematicLayout.LogoSpotlight

/** Hook: overlays drawn inside the band (after the upstream gradient, before trailer controls). */
@Composable
internal fun BoxScope.MewCinematicBandOverlay(meta: MetaDetails, isTablet: Boolean, containerColor: Color) {
    val render = LocalMewDetailsRender.current
    val look = render.look
    if (render.isClassic && look.cinematicFade == MewBottomFade.Default) return
    val layout = mewEffectiveCinematicLayout(render, meta)

    when (look.cinematicFade) {
        MewBottomFade.Default -> Unit
        MewBottomFade.Soft -> Box(
            Modifier.fillMaxWidth().fillMaxHeight(0.45f).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, containerColor.copy(alpha = 0.55f)))),
        )
        MewBottomFade.Hard -> Box(
            Modifier.fillMaxWidth().fillMaxHeight(0.32f).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(0f to Color.Transparent, 0.7f to containerColor.copy(alpha = 0.9f), 1f to containerColor)),
        )
    }

    when (layout) {
        MewCinematicLayout.Letterbox -> {
            // Thin matte lines: the band itself is 2.39:1, these mark the frame edges like a scope print.
            Box(Modifier.fillMaxWidth().height(3.dp).align(Alignment.TopCenter).background(Color.Black))
            Box(Modifier.fillMaxWidth().height(3.dp).align(Alignment.BottomCenter).background(Color.Black))
        }
        MewCinematicLayout.Theatre -> Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.35f), 0.25f to Color.Transparent, 0.75f to Color.Transparent, 1f to containerColor),
            ),
        )
        MewCinematicLayout.LogoSpotlight -> MewSpotlightLogo(meta, isTablet, look)
        MewCinematicLayout.PosterInset -> AsyncImage(
            model = mewPreviewImageModel(meta.poster),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = if (isTablet) 32.dp else 18.dp, bottom = 14.dp)
                .width(if (isTablet) 120.dp else 84.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.4f)),
        )
        else -> Unit
    }
}

@Composable
private fun BoxScope.MewSpotlightLogo(meta: MetaDetails, isTablet: Boolean, look: MewDetailsLook) {
    val large = look.cinematicLargeLogo
    val animated = mewMarqueeAnimated(look)
    val sweep = if (animated) {
        val transition = rememberInfiniteTransition(label = "mew_marquee")
        val value by transition.animateFloat(
            initialValue = -0.3f,
            targetValue = 1.3f,
            animationSpec = infiniteRepeatable(tween(3_600, easing = LinearEasing), RepeatMode.Restart),
            label = "mew_marquee_sweep",
        )
        value
    } else {
        null
    }
    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent)),
        ),
    )
    AsyncImage(
        model = mewPreviewImageModel(meta.logo),
        contentDescription = stringResource(Res.string.detail_logo_content_description, meta.name),
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .align(Alignment.Center)
            .fillMaxWidth(if (large) 0.78f else 0.6f)
            .fillMaxHeight(if (large) 0.5f else 0.38f)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // Read in the draw phase only: the sweep never recomposes or relayouts.
                val s = sweep ?: return@drawWithContent
                val x = size.width * s
                drawRect(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                        start = Offset(x - size.width * 0.18f, 0f),
                        end = Offset(x + size.width * 0.18f, size.height),
                    ),
                    blendMode = BlendMode.SrcAtop,
                )
            },
    )
}

/** Hook: CH-04 credit lines under the metadata row. */
@Composable
internal fun MewCinematicCredits(meta: MetaDetails, contentColor: Color) {
    val render = LocalMewDetailsRender.current
    if (mewEffectiveCinematicLayout(render, meta) != MewCinematicLayout.Credits) return
    val lines = mewCreditLines(
        meta,
        directedBy = stringResource(Res.string.mew_details_directed_by),
        writtenBy = stringResource(Res.string.mew_details_written_by),
        starring = stringResource(Res.string.mew_details_starring),
    )
    Column {
        lines.forEach { (label, names) ->
            Text(
                text = "$label  $names",
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.78f),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Pure credit block: director, writer, top three cast. Empty groups are skipped. */
internal fun mewCreditLines(meta: MetaDetails, directedBy: String, writtenBy: String, starring: String): List<Pair<String, String>> =
    buildList {
        meta.director.filter { it.isNotBlank() }.take(2).takeIf { it.isNotEmpty() }?.let { add(directedBy to it.joinToString(", ")) }
        meta.writer.filter { it.isNotBlank() }.take(2).takeIf { it.isNotEmpty() }?.let { add(writtenBy to it.joinToString(", ")) }
        meta.cast.map { it.name }.filter { it.isNotBlank() }.take(3).takeIf { it.isNotEmpty() }?.let { add(starring to it.joinToString(", ")) }
    }
