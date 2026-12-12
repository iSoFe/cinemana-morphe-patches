package app.template.patches.cinemana

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA

private const val EXTENSION_CLASS = "Lapp/template/extension/SwipeGestures;"

/** onScroll(MotionEvent, MotionEvent, float, float) of the player view, which the app leaves empty. */
private object PlayerViewOnScrollFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/player/CinemanaPlayerView;",
    name = "onScroll",
)

@Suppress("unused")
val swipeGesturesPatch = patch(
    name = "Swipe gestures",
    description = "Swipe up and down on the right side of the player to change the volume " +
        "(up to 150%) and on the left side to change the brightness (automatic at the bottom).",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)

    extendWith("extensions/extension.mpe")

    execute {
        PlayerViewOnScrollFingerprint.method.addInstructions(
            0,
            """
                invoke-static {p0, p1, p2, p3, p4}, $EXTENSION_CLASS->onScroll(Landroid/view/View;Landroid/view/MotionEvent;Landroid/view/MotionEvent;FF)Z
                move-result v0
                return v0
            """
        )
    }
}
