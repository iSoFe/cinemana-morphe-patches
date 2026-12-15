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

private const val USER_NETWORK = "Lcom/shabakaty/usermanagement/data/api/UserNetworkManager;"

/** Answer of the Shabakaty account server to the token request (p1 = the response). */
private object TokenResponseFingerprint : Fingerprint(definingClass = USER_NETWORK, name = "onResponseLogin")

/** The token request failed (p1 = the exception). */
private object TokenErrorFingerprint : Fingerprint(definingClass = USER_NETWORK, name = "onErrorLogin")

/** Answer to the user info request (p1 = the response). */
private object InfoResponseFingerprint : Fingerprint(definingClass = USER_NETWORK, name = "onResponseUserInfo")

/** The user info request failed (p1 = the exception). */
private object InfoErrorFingerprint : Fingerprint(definingClass = USER_NETWORK, name = "onErrorUserInfo")

/** The app asks for the user info with the token (p1 = the TokenResponse). */
private object FetchInfoFingerprint : Fingerprint(definingClass = USER_NETWORK, name = "fetchUserInfoByToken")

/** RxJava's "UndeliverableException" (kv4): built when an error has nowhere to go; p1 = the lost error. */
private object LostErrorFingerprint : Fingerprint(definingClass = "Lcom/shabakaty/downloader/kv4;", name = "<init>")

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
        TokenResponseFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p1 .. p1 }, $EXTENSION_CLASS->tokenOk(Ljava/lang/Object;)V"
        )
        TokenErrorFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p1 .. p1 }, $EXTENSION_CLASS->tokenError(Ljava/lang/Object;)V"
        )
        InfoResponseFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p1 .. p1 }, $EXTENSION_CLASS->infoOk(Ljava/lang/Object;)V"
        )
        InfoErrorFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p1 .. p1 }, $EXTENSION_CLASS->infoError(Ljava/lang/Object;)V"
        )
        FetchInfoFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p1 .. p1 }, $EXTENSION_CLASS->fetching(Ljava/lang/Object;)V"
        )
        LostErrorFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p1 .. p1 }, $EXTENSION_CLASS->rxError(Ljava/lang/Object;)V"
        )
    }
}
