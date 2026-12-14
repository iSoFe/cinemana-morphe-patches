package app.template.patches.cinemana

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA

private const val EXTENSION_CLASS = "Lapp/template/extension/HomeLayout;"

private const val SLIDER_LAYOUT = "res/layout/item_slider.xml"

private object HomeSliderFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/ui/home_fragment/SliderView;",
    name = "setSliderItem",
)

private object HomeRowFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/ui/home_fragment/HorizontalScrollVideosView;",
    name = "setAdapter",
)

/** The banner image is stretched to fit in the app's layout. Crop it to fill instead, so it never distorts. */
private val homeSliderScaleResourcePatch = patch {
    execute {
        resourceXml(SLIDER_LAYOUT).use { layout ->
            val thumb = layout.elements().firstOrNull {
                it.attribute("android:id")?.endsWith("/videoThumb") == true
            }
            if (thumb != null && thumb.attribute("fresco:actualImageScaleType") != null) {
                thumb.setAttribute("fresco:actualImageScaleType", "centerCrop")
            }
        }
    }
}

@Suppress("unused")
val homeLayoutPatch = patch(
    name = "Home page layout for tablets",
    description = "On tablets, makes the home banner taller, hides the top bar and makes the poster cards bigger, " +
        "in both portrait and landscape.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)

    dependsOn(homeSliderScaleResourcePatch)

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
