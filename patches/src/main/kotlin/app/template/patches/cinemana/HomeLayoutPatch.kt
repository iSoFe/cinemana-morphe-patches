package app.template.patches.cinemana

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA

private const val EXTENSION_CLASS = "Lapp/template/extension/HomeLayout;"

private object HomeSliderFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/ui/home_fragment/SliderView;",
    name = "setSliderItem",
)

/** The home list calls this method of a row every time it fills the row, so this is where the row is resized. */
private object HomeRowFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/ui/home_fragment/HorizontalScrollVideosView;",
    name = "u",
)

@Suppress("unused")
val homeLayoutPatch = patch(
    name = "Home page layout for tablets",
    description = "On tablets, makes the home banner taller, hides the top bar and makes the poster cards bigger, " +
        "in both portrait and landscape.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)

    extendWith("extensions/extension.mpe")

    execute {
        HomeSliderFingerprint.method.addInstruction(
            0,
            "invoke-static {p0}, $EXTENSION_CLASS->onSlider(Landroid/view/View;)V"
        )
        HomeRowFingerprint.method.addInstruction(
            0,
            "invoke-static {p0}, $EXTENSION_CLASS->onRow(Landroid/view/View;)V"
        )
    }
}
