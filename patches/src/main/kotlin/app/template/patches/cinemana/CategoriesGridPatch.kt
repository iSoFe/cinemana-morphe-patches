package app.template.patches.cinemana

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val SIDEBAR = "Lapp/template/extension/CategoriesSidebar;"
private object CategoriesGridBindingFingerprint : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/ni1;",
    name = "i",
)
private object CategoriesRoot54 : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/bx;",
    name = "onViewCreated",
)
private object CategoryDetails54 : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/ox;",
    name = "onViewCreated",
)
private object CategoryWorks54 : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/ux;",
    name = "onViewCreated",
)
private object CategoryFilters54 : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/pi1;",
    name = "i",
)
private object CategoryMediaTab54 : Fingerprint(
    definingClass = "Lcom/google/android/material/tabs/TabLayout;",
    name = "j",
    parameters = listOf("Lcom/google/android/material/tabs/TabLayout\$f;", "Z"),
)
private object CategorySpan54 : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/fo3;",
    name = "c",
    parameters = listOf("Landroidx/recyclerview/widget/RecyclerView;", "Ljava/lang/Integer;"),
)

@Suppress("unused")
val categoriesGridPatch = patch(
    name = "Categories grid for landscape tablets",
    description = "Integrated landscape tablet category browser with a right sidebar, original category filters and real poster results.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)
    extendWith("extensions/extension.mpe")
    execute {
        // Keep the Stage 53 native grid as a fallback. Its binding still owns category data.
        val binding = CategoriesGridBindingFingerprint.method
        val calls = binding.implementation!!.instructions.toList().withIndex().filter { (_, insn) ->
            insn.opcode == Opcode.INVOKE_STATIC &&
                (insn as ReferenceInstruction).reference.let {
                    it is MethodReference && it.definingClass == "Lcom/shabakaty/downloader/fo3;" &&
                        it.name == "c" && it.parameterTypes.size == 2
                }
        }
        if (calls.size != 1) throw PatchException("Native categories grid binding changed")
        val call = calls.single()
        val registers = call.value as FiveRegisterInstruction
        binding.addInstructions(
            call.index, """
                invoke-static { v${registers.registerC}, v${registers.registerD} }, Lapp/template/extension/CategoriesGrid;->configure(Landroid/view/View;Ljava/lang/Integer;)Ljava/lang/Integer;
                move-result-object v${registers.registerD}
            """.trimIndent()
        )
        // Post from binding entry so the original binding has completed before the adapter is read.
        binding.addInstructions(0, "invoke-static/range { p0 .. p0 }, $SIDEBAR->categoriesBound(Ljava/lang/Object;)V")
        CategoryFilters54.method.addInstructions(
            0, "invoke-static/range { p0 .. p0 }, $SIDEBAR->filtersBound(Ljava/lang/Object;)V"
        )
        // The three native onViewCreated bodies recycle p1 (original View argument).
        // At return p1 is a RecyclerView/spinner, not the root. Only p0 remains
        // the fragment; resolve its actual root using Fragment.getView().
        for ((fingerprint, hook) in listOf(
            CategoriesRoot54 to "mount", CategoryDetails54 to "embed", CategoryWorks54 to "works"
        )) {
            val method = fingerprint.method
            val instructions = method.implementation!!.instructions.toList()
            if (instructions.last().opcode != Opcode.RETURN_VOID) throw PatchException("Category $hook lifecycle changed")
            method.addInstructions(
                instructions.lastIndex,
                "invoke-static/range { p0 .. p0 }, $SIDEBAR->$hook(Ljava/lang/Object;)V"
            )
        }
        CategoryMediaTab54.method.addInstructions(
            0, "invoke-static/range { p0 .. p1 }, $SIDEBAR->mediaTab(Ljava/lang/Object;Ljava/lang/Object;)V"
        )
        // Only the RecyclerView marked by the native ux embedded fragment is affected.
        CategorySpan54.method.addInstructions(
            0, """
                invoke-static/range { p0 .. p1 }, $SIDEBAR->span(Landroid/view/View;Ljava/lang/Integer;)Ljava/lang/Integer;
                move-result-object p1
            """.trimIndent()
        )
    }
}
