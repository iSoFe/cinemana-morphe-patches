package app.template.patches.cinemana

import app.morphe.patcher.patch.resourcePatch
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA
import org.w3c.dom.Element

@Suppress("unused")
val unlockScreenOrientationPatch = resourcePatch(
    name = "Unlock screen orientation",
    description = "Removes fixed portrait/landscape locks from all activities so the app " +
        "follows the device sensor. Useful for tablets.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)

    execute {
        var patched = 0

        document("AndroidManifest.xml").use { doc ->
            val activities = doc.getElementsByTagName("activity")

            for (i in 0 until activities.length) {
                val activity = activities.item(i) as? Element ?: continue

                val current = activity.getAttribute("android:screenOrientation")
                if (current.isEmpty() || current == "fullSensor") continue

                activity.setAttribute("android:screenOrientation", "fullSensor")
                patched++
            }
        }

        println("[Unlock screen orientation] Successfully unlocked $patched activities.")
    }
}
