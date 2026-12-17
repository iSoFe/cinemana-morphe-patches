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
private object CategoryAppBar55 : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/hj;",
    name = "f2",
    parameters = listOf("Z", "Ljava/lang/String;"),
)
private object CategoryAutoTab55 : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/ox;",
    name = "L",
    parameters = emptyList(),
)
private object CategoryPager55 : Fingerprint(
    definingClass = "Landroidx/viewpager2/widget/ViewPager2;",
    name = "d",
    parameters = listOf("I", "Z"),
)
private object CategoryMediaResults57 : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/fo3;",
    name = "a",
    parameters = listOf("Landroidx/recyclerview/widget/RecyclerView;", "Ljava/util/List;",
        "Ljava/lang/Integer;", "Lcom/shabakaty/downloader/tj\$a;"),
)
private object CategoryPagination58 : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/eo3;",
    name = "onScrolled",
    parameters = listOf("Landroidx/recyclerview/widget/RecyclerView;", "I", "I"),
)
private object CategoryAdapter58 : Fingerprint(
    definingClass = "Lcom/shabakaty/downloader/ej;",
    name = "e",
    parameters = listOf("Ljava/util/List;"),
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
                invoke-static { v${registers.registerC}, v${registers.registerD} }, $SIDEBAR->nativeCategorySpan(Landroid/view/View;Ljava/lang/Integer;)Ljava/lang/Integer;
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
        CategoryAppBar55.method.addInstructions(0, """
            invoke-static/range { p0 .. p0 }, $SIDEBAR->suppressBar(Ljava/lang/Object;)Z
            move-result v0
            if-eqz v0, :stage55_native_bar
            return-void
            :stage55_native_bar
            nop
        """.trimIndent())
        // rx$a invokes ox.L() after a native movie response. It forcibly selects tab 1.
        // The integrated browser must never change media type because an earlier response arrived.
        CategoryAutoTab55.method.addInstructions(0, """
            invoke-static/range { p0 .. p0 }, $SIDEBAR->suppressBar(Ljava/lang/Object;)Z
            move-result v0
            if-eqz v0, :stage55_native_tab
            return-void
            :stage55_native_tab
            nop
        """.trimIndent())
        // d(I,Z) is the original ViewPager2 internal set-current-item implementation.
        CategoryPager55.method.addInstructions(0, """
            invoke-static { p0, p2 }, $SIDEBAR->smoothPager(Landroid/view/View;Z)Z
            move-result p2
        """.trimIndent())
        CategoryMediaResults57.method.addInstructions(0, """
            invoke-static { p0, p1 }, $SIDEBAR->mediaResults(Landroid/view/View;Ljava/util/List;)Ljava/util/List;
            move-result-object p1
        """.trimIndent())
        // eo3.onScrolled has four registers; p2 (dx) is overwritten by its
        // original first instruction and can safely carry our result.
        CategoryPagination58.method.addInstructions(0, """
            invoke-static { p1, p3 }, $SIDEBAR->allowPagination(Landroid/view/View;I)Z
            move-result p2
            if-nez p2, :stage58_native_page
            return-void
            :stage58_native_page
            nop
        """.trimIndent())
        // ej.e has four registers, v0 is a local. Other adapters use native DiffUtil.
        CategoryAdapter58.method.addInstructions(0, """
            invoke-static { p0, p1 }, $SIDEBAR->fastCategoryUpdate(Ljava/lang/Object;Ljava/util/List;)Z
            move-result v0
            if-eqz v0, :stage58_native_diff
            return-void
            :stage58_native_diff
            nop
        """.trimIndent())
        // Only the RecyclerView marked by the native ux embedded fragment is affected.
        CategorySpan54.method.addInstructions(
            0, """
                invoke-static/range { p0 .. p1 }, $SIDEBAR->span(Landroid/view/View;Ljava/lang/Integer;)Ljava/lang/Integer;
                move-result-object p1
            """.trimIndent()
        )
    }
}
