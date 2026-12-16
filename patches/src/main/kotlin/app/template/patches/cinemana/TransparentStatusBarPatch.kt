package app.template.patches.cinemana

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA

private object CinemanaApplicationStatusFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/CinemanaApplication;",
    name = "onCreate",
)

@Suppress("unused")
val transparentStatusBarPatch = patch(
    name = "Transparent status bar",
    description = "Makes the status bar transparent throughout the app and draws the redesigned artwork behind it, keeping system icons and the original immersive behavior.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)
    extendWith("extensions/extension.mpe")

    execute {
        // onCreate has 24 registers. Register lifecycle callbacks before the first activity.
        CinemanaApplicationStatusFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, Lapp/template/extension/TransparentStatusBar;->install(Landroid/app/Application;)V"
        )
    }
}
