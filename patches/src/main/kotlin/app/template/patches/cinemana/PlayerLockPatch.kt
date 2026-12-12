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

/**
 * Reorganizes the bottom of the player controls into two rows:
 * the progress row (current time, full width seek bar, total time) and below it a row of buttons.
 */
private val playerLockResourcePatch = patch {
    execute {
        resourceXml(CONTROLS_LAYOUT).use { layout ->
            fun find(name: String) = layout.elements().firstOrNull {
                it.attribute("android:id")?.endsWith("/$name") == true
            } ?: throw PatchException("Could not find $name in the player controls layout")

            val seekRowGuideline = find("guideline4")
            val timeCurrent = find("time_current")
            val time = find("time")
            val toggleOrientation = find("toggle_orientation")

            // The progress row moves up to make room for the buttons row below it.
            seekRowGuideline.setAttribute("app:layout_constraintGuide_end", "64dp")

            // Time labels: wrap their content on one line, so long times never move to a second line.
            timeCurrent.setAttribute("android:layout_width", "wrap_content")
            timeCurrent.setAttribute("android:minWidth", "46dp")
            timeCurrent.setAttribute("android:maxLines", "1")
            timeCurrent.setAttribute("android:layout_marginStart", "16dp")
            timeCurrent.setAttribute("android:gravity", "start")

            time.setAttribute("android:layout_width", "wrap_content")
            time.setAttribute("android:minWidth", "46dp")
            time.setAttribute("android:maxLines", "1")
            time.setAttribute("android:gravity", "end")
            time.setAttribute("app:layout_constraintEnd_toStartOf", "@id/player_seek_end_guideline")

            // Orientation button moves to the buttons row, at the same side as before.
            toggleOrientation.setAttribute("app:layout_constraintTop_toTopOf", "@id/player_buttons_guideline")
            toggleOrientation.setAttribute("app:layout_constraintBottom_toTopOf", "@id/player_buttons_guideline")
            toggleOrientation.setAttribute("android:layout_marginEnd", "16dp")

            layout.root.appendChild("androidx.constraintlayout.widget.Guideline") {
                setAttribute("android:id", "@+id/player_buttons_guideline")
                setAttribute("android:layout_width", "wrap_content")
                setAttribute("android:layout_height", "wrap_content")
                setAttribute("android:orientation", "horizontal")
                setAttribute("app:layout_constraintGuide_end", "28dp")
            }

            layout.root.appendChild("androidx.constraintlayout.widget.Guideline") {
                setAttribute("android:id", "@+id/player_seek_end_guideline")
                setAttribute("android:layout_width", "wrap_content")
                setAttribute("android:layout_height", "wrap_content")
                setAttribute("android:orientation", "vertical")
                setAttribute("app:layout_constraintGuide_end", "16dp")
            }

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
                setAttribute("app:layout_constraintTop_toTopOf", "@id/player_buttons_guideline")
                setAttribute("app:layout_constraintBottom_toTopOf", "@id/player_buttons_guideline")
            }
        }
    }
}

@Suppress("unused")
val playerLockPatch = patch(
    name = "Player lock button",
    description = "Adds a lock button to the player that blocks touches until unlocked, " +
        "and moves the bottom buttons below a full width seek bar.",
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
