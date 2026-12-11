package app.morphe.patches.all.misc.orientation

import app.morphe.patcher.patch.resourcePatch
import org.w3c.dom.Element

/**
 * Universal resource patch: replaces any fixed android:screenOrientation
 * (portrait, landscape, sensorPortrait, ...) on every <activity> with
 * "fullSensor", so the app follows the device sensor in all four directions.
 *
 * Made for tablets where portrait-locked apps are shown letterboxed in the
 * middle of a landscape screen. Select this patch manually when patching
 * (default = false so it is never applied to other apps by accident).
 *
 * Only the manifest is touched. Orientation changes made from code
 * (setRequestedOrientation) are not affected.
 */
@Suppress("unused")
val unlockScreenOrientationPatch = resourcePatch(
    name = "Unlock screen orientation",
    description = "Removes fixed portrait/landscape locks from all activities so the app " +
        "follows the device sensor. Useful for tablets.",
    default = false,
) {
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
