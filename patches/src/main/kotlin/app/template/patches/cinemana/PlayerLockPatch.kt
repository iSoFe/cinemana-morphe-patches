package app.template.patches.cinemana

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA

private const val EXTENSION_CLASS = "Lapp/template/extension/PlayerLock;"

private const val CONTROLS_LAYOUT = "res/layout/cinemana_playback_control_view.xml"

private object PlayerOnResumeFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/player/VideoPlayerActivity;",
    name = "onResume",
)

/** Adds the lock button to the bottom row of the player controls, next to the orientation button. */
private val playerLockResourcePatch = patch {
    execute {
        resourceXml(CONTROLS_LAYOUT).use { layout ->
            val time = layout.elements().firstOrNull {
                it.attribute("android:id")?.endsWith("/time") == true
            } ?: throw PatchException("Could not find the time label in the player controls layout")

            // Make room: the time label now ends at the lock button instead of the orientation button.
            time.setAttribute("app:layout_constraintEnd_toStartOf", "@id/player_lock")

            layout.root.appendChild("ImageView") {
                setAttribute("android:id", "@+id/player_lock")
                setAttribute("android:layout_width", "38dp")
                setAttribute("android:layout_height", "38dp")
                setAttribute("android:layout_marginEnd", "4dp")
                setAttribute("android:padding", "8dp")
                setAttribute("android:background", "@drawable/ripple")
                setAttribute("android:scaleType", "fitCenter")
                setAttribute("android:contentDescription", "Lock")
                setAttribute("app:layout_constraintEnd_toStartOf", "@id/toggle_orientation")
                setAttribute("app:layout_constraintTop_toTopOf", "@id/guideline4")
                setAttribute("app:layout_constraintBottom_toTopOf", "@id/guideline4")
            }
        }
    }
}

@Suppress("unused")
val playerLockPatch = patch(
    name = "Player lock button",
    description = "Adds a lock button to the player that blocks touches until unlocked.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)

    dependsOn(playerLockResourcePatch)

    extendWith("extensions/extension.mpe")

    execute {
        PlayerOnResumeFingerprint.method.addInstruction(
            0,
            "invoke-static {p0}, $EXTENSION_CLASS->attach(Landroid/app/Activity;)V"
        )
    }
}
