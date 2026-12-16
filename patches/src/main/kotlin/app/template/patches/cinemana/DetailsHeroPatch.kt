package app.template.patches.cinemana

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA

private const val EXTENSION_CLASS = "Lapp/template/extension/DetailsHero;"

/** Data binding of the video details page (fragment_video_info); i() = executeBindings, p0 = this (v71). */
private object DetailsHeroBindFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/kl1;",
    name = "i",
)

/** Season binding l15.i() has 22 registers, so p0 requires invoke-static/range. */
private object SeasonSelectorBindFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/l15;",
    name = "i",
)

@Suppress("unused")
val detailsHeroPatch = patch(
    name = "Details page hero image",
    description = "On tablets in landscape, makes the top of the video details page taller and shows a " +
        "cinematic TMDb image there (falls back to the normal poster).",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)

    extendWith("extensions/extension.mpe")

    execute {
        SeasonSelectorBindFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, Lapp/template/extension/SeasonSelector;->onBind(Ljava/lang/Object;)V"
        )
        // the method has 72 registers, so p0 is v71: it needs the range form of invoke
        DetailsHeroBindFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, $EXTENSION_CLASS->onBind(Ljava/lang/Object;)V"
        )
    }
}
