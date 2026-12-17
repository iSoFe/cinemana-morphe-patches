package app.template.patches.cinemana

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA
import com.android.tools.smali.dexlib2.Opcode

private object ProfileCreated69 : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/jg3;",
    name = "onViewCreated",
    parameters = listOf("Landroid/view/View;", "Landroid/os/Bundle;"),
)

@Suppress("unused")
val accountLayoutPatch = patch(
    name = "Minimal account layout",
    description = "Modern full-width account cards and outline icons, keeping native account actions and adding a Morphe settings entry.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)
    extendWith("extensions/extension.mpe")
    execute {
        val method = ProfileCreated69.method
        val body = method.implementation!!.instructions.toList()
        if (body.lastOrNull()?.opcode != Opcode.RETURN_VOID ||
            body.count { it.opcode == Opcode.RETURN_VOID } != 1)
            throw PatchException("Native account lifecycle changed")
        method.addInstruction(body.lastIndex,
            "invoke-static/range { p1 .. p1 }, Lapp/template/extension/AccountLayout69;->install(Landroid/view/View;)V")
    }
}
