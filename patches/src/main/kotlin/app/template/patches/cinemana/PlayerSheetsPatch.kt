package app.template.patches.cinemana

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val EXTENSION_CLASS = "Lapp/template/extension/PlayerSheets;"

private const val CONTROLS_LAYOUT = "res/layout/cinemana_playback_control_view.xml"

private object PlayerSheetsOnResumeFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/cinemana/player/VideoPlayerActivity;",
    name = "onResume",
)

private const val PLAYER92 = "Lcom/shabakaty/cinemana/player/CinemanaPlayerView;"
private const val CONTROLLER92 = "Lcom/shabakaty/cinemana/player/CinemanaPlayerControllerView;"
private const val VISUAL92 = "Lapp/template/extension/PlayerVisuals92;"
private object SeekVisual92 : Fingerprint(definingClass = PLAYER92, name = "A", parameters = listOf("I"))
private object EpisodeOpen92 : Fingerprint(definingClass = CONTROLLER92, name = "B", parameters = emptyList())
private object EpisodeToggle92 : Fingerprint(definingClass = CONTROLLER92, name = "j", parameters = emptyList())

/** Subtitles: first slot of the left group. Quality: last slot of the right group. */
private val sheetButtonsResourcePatch = patch {
    dependsOn(speedPanelPatch)

    execute {
        resourceXml(CONTROLS_LAYOUT).use { layout ->
            layout.root.appendChild("ImageView") {
                setAttribute("android:id", "@+id/player_quality")
                setAttribute("android:layout_width", "38dp")
                setAttribute("android:layout_height", "38dp")
                setAttribute("android:layout_marginEnd", "8dp")
                setAttribute("android:padding", "8dp")
                setAttribute("android:background", "@drawable/ripple")
                setAttribute("android:scaleType", "fitCenter")
                setAttribute("android:contentDescription", "Quality")
                setAttribute("app:layout_constraintEnd_toEndOf", "parent")
                setAttribute("app:layout_constraintTop_toTopOf", "@id/player_buttons_guideline")
                setAttribute("app:layout_constraintBottom_toTopOf", "@id/player_buttons_guideline")
            }

            layout.root.appendChild("ImageView") {
                setAttribute("android:id", "@+id/player_subtitles")
                setAttribute("android:layout_width", "38dp")
                setAttribute("android:layout_height", "38dp")
                setAttribute("android:layout_marginStart", "8dp")
                setAttribute("android:padding", "8dp")
                setAttribute("android:background", "@drawable/ripple")
                setAttribute("android:scaleType", "fitCenter")
                setAttribute("android:contentDescription", "Subtitles")
                setAttribute("app:layout_constraintStart_toStartOf", "parent")
                setAttribute("app:layout_constraintTop_toTopOf", "@id/player_buttons_guideline")
                setAttribute("app:layout_constraintBottom_toTopOf", "@id/player_buttons_guideline")
            }
        }
    }
}

@Suppress("unused")
val playerSheetsPatch = patch(
    name = "Player quality and subtitles buttons",
    description = "Adds quality and subtitles buttons to the bottom row of the player. " +
        "They open the same pages as the player settings.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)

    dependsOn(sheetButtonsResourcePatch)

    extendWith("extensions/extension.mpe")

    execute {
        // Preserve native seek animation and its actual playback callback, including Stage91's
        // configured interval. The extension only paints a separate feedback view.
        val seek = SeekVisual92.method
        val code = seek.implementation!!.instructions.toList()
        val matches = code.indices.filter { index ->
            val ref = (code[index] as? ReferenceInstruction)?.reference as? MethodReference
            ref != null && ref.definingClass == PLAYER92 && ref.name == "setSeekString" && ref.returnType == "V" &&
                ref.parameterTypes.map { it.toString() } == listOf("I")
        }
        val seekCall = matches.singleOrNull() ?: throw PatchException("Native seek visual changed")
        val args = code[seekCall] as? FiveRegisterInstruction
        if (seek.implementation!!.registerCount != 5 || code[seekCall].opcode != Opcode.INVOKE_DIRECT ||
            args == null || args.registerCount != 2 || args.registerC != 3 || args.registerD != 4 ||
            code.last().opcode != Opcode.RETURN_VOID)
            throw PatchException("Native seek registers changed")
        seek.addInstruction(seekCall + 1,
            "invoke-static/range { p0 .. p1 }, $VISUAL92->seek(Landroid/view/View;I)V")

        val open = EpisodeOpen92.method
        val openCode = open.implementation!!.instructions.toList()
        val toggle = EpisodeToggle92.method
        val toggleCode = toggle.implementation!!.instructions.toList()
        fun containsCall92(code: List<com.android.tools.smali.dexlib2.iface.instruction.Instruction>, owner: String, name: String): Boolean =
            code.any { instruction ->
                val ref = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                ref != null && ref.definingClass == owner && ref.name == name
            }
        if (open.implementation!!.registerCount != 9 || openCode.last().opcode != Opcode.RETURN_VOID ||
            openCode.count { it.opcode == Opcode.RETURN_VOID } != 1 ||
            !containsCall92(openCode, "Lcom/shabakaty/downloader/xv2;", "setValue") ||
            toggle.implementation!!.registerCount != 9 || toggleCode.last().opcode != Opcode.RETURN_VOID ||
            !containsCall92(toggleCode, CONTROLLER92, "B") ||
            !containsCall92(toggleCode, "Lcom/shabakaty/downloader/xv2;", "setValue"))
            throw PatchException("Native episode visibility methods changed")
        open.addInstruction(openCode.lastIndex,
            "invoke-static/range { p0 .. p0 }, $VISUAL92->episodesOpened(Landroid/view/View;)V")
        toggle.addInstruction(0,
            "invoke-static/range { p0 .. p0 }, $VISUAL92->episodesClosed(Landroid/view/View;)V")

        PlayerSheetsOnResumeFingerprint.method.addInstruction(
            0,
            "invoke-static {p0}, $EXTENSION_CLASS->attach(Landroid/app/Activity;)V"
        )
    }
}
