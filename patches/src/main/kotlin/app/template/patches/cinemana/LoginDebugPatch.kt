package app.template.patches.cinemana

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA

private const val EXTENSION_CLASS = "Lapp/template/extension/LoginDebug;"

private const val GOOGLE_LOGIN = "Lcom/shabakaty/usermanagement/utils/externalLogin/GoogleLogin;"
private const val TOKEN_CALLBACK =
    "Lcom/shabakaty/usermanagement/utils/externalLogin/GoogleLogin\$handleGoogleSigninResult\$accessTokenCallback\$1;"

/** Google account chosen; the app starts the token request. */
private object LoginStepFingerprint : Fingerprint(
    definingClass = GOOGLE_LOGIN,
    name = "handleGoogleSigninResult",
)

/** Answer of Google's token endpoint (p2 = the response). */
private object LoginResponseFingerprint : Fingerprint(
    definingClass = TOKEN_CALLBACK,
    name = "onResponse",
)

/** The token request failed (p2 = the exception). */
private object LoginFailureFingerprint : Fingerprint(
    definingClass = TOKEN_CALLBACK,
    name = "onFailure",
)

@Suppress("unused")
val loginDebugPatch = patch(
    name = "Login diagnostics (temporary)",
    description = "Shows short messages while signing in with Google, to find why the circle spins for ever. " +
        "Remove when the problem is understood.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CINEMANA)

    extendWith("extensions/extension.mpe")

    execute {
        LoginStepFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, $EXTENSION_CLASS->step(Ljava/lang/Object;)V"
        )
        LoginResponseFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p2 .. p2 }, $EXTENSION_CLASS->response(Ljava/lang/Object;)V"
        )
        LoginFailureFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p2 .. p2 }, $EXTENSION_CLASS->failure(Ljava/lang/Object;)V"
        )
    }
}
