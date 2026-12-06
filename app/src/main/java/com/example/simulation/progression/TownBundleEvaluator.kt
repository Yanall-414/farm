package com.example.simulation.progression

import com.example.domain.GameStateSnapshot
import com.example.domain.Step5Catalog

data class TownBundleProgress(
    val artifactsFound: Int,
    val artifactsRequired: Int,
    val closeFriends: Int,
    val closeFriendsRequired: Int,
    val kitchenBuilt: Boolean,
) {
    val isComplete: Boolean
        get() = artifactsFound >= artifactsRequired &&
            closeFriends >= closeFriendsRequired &&
            kitchenBuilt

    fun summaryText(): String =
        "Town Bundle: Museum $artifactsFound/$artifactsRequired • Friends (4♥+) $closeFriends/$closeFriendsRequired • Kitchen ${if (kitchenBuilt) "✓" else "✗"}"
}

/**
 * Evaluates Willow Town Community Bundle completion for alternative free Greenhouse Restoration
 * (alongside Year 2+ 35,000 G restoration at Maya's Carpentry per Master Plan Step 6.1).
 */
object TownBundleEvaluator {
    private const val REQUIRED_FRIENDS = 5
    private const val REQUIRED_HEARTS = 4

    fun evaluate(snap: GameStateSnapshot): TownBundleProgress {
        val artifactsCount = snap.museumArtifacts.size.coerceAtMost(Step5Catalog.artifactIds.size)
        val friendsCount = snap.npcSocials.values.count { it.hearts >= REQUIRED_HEARTS }
        return TownBundleProgress(
            artifactsFound = artifactsCount,
            artifactsRequired = Step5Catalog.artifactIds.size,
            closeFriends = friendsCount.coerceAtMost(REQUIRED_FRIENDS),
            closeFriendsRequired = REQUIRED_FRIENDS,
            kitchenBuilt = snap.houseKitchenUnlocked,
        )
    }

    fun canRestoreGreenhouse(snap: GameStateSnapshot): Boolean {
        if (snap.greenhouseRestored) return false
        val bundleDone = evaluate(snap).isComplete
        val goldPathReady = snap.time.year >= 2 && snap.gold >= Step5Catalog.GREENHOUSE_RESTORE_GOLD
        return bundleDone || goldPathReady
    }
}
