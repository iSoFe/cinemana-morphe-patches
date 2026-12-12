package app.template.patches.cinemana

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA

private const val EXTENSION_CLASS = "Lapp/template/extension/OrientationUnlocker;"

private object HomeOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/ui/home_activity/HomeActivity;",
    name = "onCreate",
)

private object SplashOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/ui/splash/SplashActivity;",
    name = "onCreate",
)

private object StatusOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/ui/status/StatusActivity;",
    name = "onCreate",
)

private object DownloadsOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/ui/downloads/DownloadsActivity;",
    name = "onCreate",
)

private object SettingsOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/ui/settings/SettingsActivity;",
    name = "onCreate",
)

private object QrLoginOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/ui/qr_login/QrLoginActivity;",
    name = "onCreate",
)

@Suppress("unused")
val runtimeOrientationPatch = patch(
    name = "Unlock screen orientation (runtime)",
    description = "Makes the app request sensor-based rotation when each screen opens. " +
        "Works with root mount installs, where manifest changes are not applied by the system.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)

    extendWith("extensions/extension.mpe")

    execute {
        listOf(
            HomeOnCreateFingerprint,
            SplashOnCreateFingerprint,
            StatusOnCreateFingerprint,
            DownloadsOnCreateFingerprint,
            SettingsOnCreateFingerprint,
            QrLoginOnCreateFingerprint,
        ).forEach { fingerprint ->
            fingerprint.method.addInstructions(
                0,
                "invoke-static {p0}, $EXTENSION_CLASS->unlock(Landroid/app/Activity;)V"
            )
        }
    }
}
