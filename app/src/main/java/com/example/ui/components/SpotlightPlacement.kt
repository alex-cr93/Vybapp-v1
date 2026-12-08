package com.example.ui.components

import kotlin.math.max
import kotlin.math.min

/**
 * Pure geometric placement result for the chat message spotlight overlay.
 *
 * Ensures that both the spotlighted bubble preview and the quick-actions menu card
 * remain 100% inside the safe viewport [safeTopPx, safeBottomPx] (respecting status bar
 * and navigation bar insets), flipping the menu ABOVE the bubble whenever space below
 * is insufficient, and enabling vertical scroll fallback if the combined group exceeds
 * available height.
 */
data class SpotlightVerticalPlacement(
    val placeMenuAboveBubble: Boolean,
    val groupTopPx: Int,
    val bubbleTopPx: Int,
    val requiresScroll: Boolean
)

fun computeSpotlightVerticalPlacement(
    anchorTopPx: Int,
    bubbleHeightPx: Int,
    menuHeightPx: Int,
    gapPx: Int,
    safeTopPx: Int,
    safeBottomPx: Int,
    showMenu: Boolean
): SpotlightVerticalPlacement {
    val safeHeight = (safeBottomPx - safeTopPx).coerceAtLeast(1)
    val safeBubbleH = bubbleHeightPx.coerceAtLeast(1)
    val safeMenuH = if (showMenu) menuHeightPx.coerceAtLeast(0) else 0
    val safeGap = if (showMenu) gapPx.coerceAtLeast(0) else 0

    if (!showMenu) {
        val maxBubbleTop = (safeBottomPx - safeBubbleH).coerceAtLeast(safeTopPx)
        val clampedBubbleTop = anchorTopPx.coerceIn(safeTopPx, maxBubbleTop)
        return SpotlightVerticalPlacement(
            placeMenuAboveBubble = false,
            groupTopPx = clampedBubbleTop,
            bubbleTopPx = clampedBubbleTop,
            requiresScroll = safeBubbleH > safeHeight
        )
    }

    val totalHeight = safeBubbleH + safeGap + safeMenuH
    if (totalHeight >= safeHeight) {
        // Group is taller than safe viewport: anchor at safeTop and allow vertical scroll
        // Place menu above only if the bubble was near the very bottom so the user sees actions right away
        val midpoint = safeTopPx + safeHeight / 2
        val placeAbove = anchorTopPx > midpoint
        return SpotlightVerticalPlacement(
            placeMenuAboveBubble = placeAbove,
            groupTopPx = safeTopPx,
            bubbleTopPx = if (placeAbove) safeTopPx + safeMenuH + safeGap else safeTopPx,
            requiresScroll = true
        )
    }

    val anchorBottomPx = anchorTopPx + safeBubbleH
    val spaceBelow = safeBottomPx - (anchorBottomPx + safeGap)
    val spaceAbove = (anchorTopPx - safeGap) - safeTopPx

    val placeAbove = when {
        spaceBelow >= safeMenuH -> false
        spaceAbove >= safeMenuH -> true
        else -> spaceAbove > spaceBelow
    }

    val desiredGroupTop = if (placeAbove) {
        anchorTopPx - safeGap - safeMenuH
    } else {
        anchorTopPx
    }

    val maxGroupTop = max(safeTopPx, safeBottomPx - totalHeight)
    val clampedGroupTop = min(max(desiredGroupTop, safeTopPx), maxGroupTop)
    val resolvedBubbleTop = if (placeAbove) {
        clampedGroupTop + safeMenuH + safeGap
    } else {
        clampedGroupTop
    }

    return SpotlightVerticalPlacement(
        placeMenuAboveBubble = placeAbove,
        groupTopPx = clampedGroupTop,
        bubbleTopPx = resolvedBubbleTop,
        requiresScroll = false
    )
}
