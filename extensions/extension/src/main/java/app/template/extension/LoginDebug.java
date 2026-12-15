package app.template.extension;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

/**
 * Temporary: tells what happens in the Google sign-in step of the app, which can spin for ever without
 * a message. Reads nothing private: only the step reached, the HTTP code of Google's reply and the error type.
 */
public final class LoginDebug {

    private LoginDebug() {
    }

    /** Hook at the start of handleGoogleSigninResult: Google returned from the account picker. */
    public static void step(Object ignored) {
        show("login 1: account chosen, asking Google for a token");
    }

    /** Hook in the token request callback: Google answered (the text holds protocol, code and url host). */
    public static void response(Object response) {
        String text = String.valueOf(response);
        int url = text.indexOf(", url=");
        if (url > 0) text = text.substring(0, url) + "}";
        show("login 2: Google replied " + text);
    }

    /** Hook in the token request callback: the request itself failed. */
    public static void failure(Object error) {
        show("login 2: request failed " + error);
    }

    /** Shabakaty account server answered the token request. */
    public static void tokenOk(Object response) {
        String text = String.valueOf(response);
        int url = text.indexOf(", url=");
        if (url > 0) text = text.substring(0, url) + "}";
        String body = "body ?";
        try {
            java.lang.reflect.Field field = response.getClass().getDeclaredField("b");
            field.setAccessible(true);
            body = field.get(response) == null ? "BODY EMPTY" : "body present";
        } catch (Throwable ignored) {
        }
        show("login 3: Shabakaty token reply " + text + " " + body);
    }

    /** The token request to the Shabakaty account server failed (the app then reports a failed login). */
    public static void tokenError(Object error) {
        show("login 3: Shabakaty token error " + error);
    }

    /** The app is about to ask for the user info with the token it got (p1 = the TokenResponse). */
    public static void fetching(Object token) {
        String info;
        try {
            Object access = token == null ? null : token.getClass().getMethod("getAccessToken").invoke(token);
            info = access == null ? "NO ACCESS TOKEN" : "access token length " + access.toString().length();
        } catch (Throwable error) {
            info = "token? " + error;
        }
        show("login 3b: asking for user info, " + info);
    }

    /** The user info request (after the token) answered. */
    public static void infoOk(Object response) {
        show("login 4: user info reply " + shorten(response));
    }

    /** The user info request failed. */
    public static void infoError(Object error) {
        show("login 4: user info error " + error);
    }

    /** An error that the app's own code lost: RxJava could not deliver it to anyone. */
    public static void rxError(Object error) {
        StringBuilder text = new StringBuilder("rx lost error: ");
        if (error instanceof Throwable) {
            Throwable throwable = (Throwable) error;
            text.append(throwable);
            StackTraceElement[] frames = throwable.getStackTrace();
            for (int i = 0; i < 3 && i < frames.length; i++) text.append(" | ").append(frames[i]);
            if (throwable.getCause() != null) text.append(" | cause ").append(throwable.getCause());
        } else {
            text.append(error);
        }
        show(text.toString());
    }

    /** Start of "save the account on the device" (this = UserManagement, info = UserInfoResponse). Reads only lengths. */
    public static void saving(Object manager, Object info) {
        String token;
        try {
            java.lang.reflect.Field field = manager.getClass().getDeclaredField("userNetworkManager");
            field.setAccessible(true);
            Object network = field.get(manager);
            java.lang.reflect.Method getter = network.getClass().getMethod("getToken");
            getter.setAccessible(true);
            token = getter.invoke(network) == null
                    ? "TOKEN IS NULL (the app then silently does nothing)" : "token present";
        } catch (Throwable error) {
            token = "token? " + error;
        }
        show("login 5: saving the account on the device, " + token + ", name " + length(info, "getName")
                + ", sub " + length(info, "getSub") + ", email " + length(info, "getEmail"));
    }

    /** The save step failed (the app only writes this to the system log). */
    public static void saveFailed(Object error) {
        show("login 5b: saving the account FAILED " + describe(error));
    }

    /** The save step finished, the app now calls loginResult(true). */
    public static void saved() {
        show("login 6: account saved on the device");
    }

    /** UserManagement.loginResult was called. */
    public static void loginResultCalled(boolean success) {
        show("login 7: loginResult(" + success + "), now saving the login state");
    }

    /** Saving the login state failed: the app's handler is an empty method, so nothing else would show it. */
    public static void stateFailed(Object error) {
        show("login 7b: saving the login state FAILED " + describe(error));
    }

    /** The login state was saved and the app tells the login screen. */
    public static void screenNotified() {
        show("login 8: login finished, telling the screen");
    }

    /** Any error that RxJava could not deliver (RxJavaPlugins.onError). */
    public static void rxAny(Object error) {
        show("rx error: " + describe(error));
    }

    private static String length(Object object, String getter) {
        try {
            Object value = object.getClass().getMethod(getter).invoke(object);
            return value == null ? "null" : "len " + value.toString().length();
        } catch (Throwable error) {
            return "?";
        }
    }

    private static String describe(Object error) {
        if (!(error instanceof Throwable)) return String.valueOf(error);
        Throwable throwable = (Throwable) error;
        StringBuilder text = new StringBuilder(String.valueOf(throwable));
        StackTraceElement[] frames = throwable.getStackTrace();
        for (int i = 0; i < 3 && i < frames.length; i++) text.append(" | ").append(frames[i]);
        if (throwable.getCause() != null) text.append(" | cause ").append(throwable.getCause());
        return text.toString();
    }

    private static final StringBuilder LOG = new StringBuilder();

    /** Messages vanish fast, so the whole log is put on the clipboard after each message. */
    private static void copyLog(Context context, String message) {
        LOG.append(new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(new java.util.Date()))
                .append(' ').append(message).append('\n');
        if (LOG.length() > 6000) LOG.delete(0, LOG.length() - 6000);
        android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("login log", LOG.toString()));
        }
    }

    private static String shorten(Object response) {
        String text = String.valueOf(response);
        return text.length() > 90 ? text.substring(0, 90) : text;
    }

    private static void show(final String message) {
        try {
            final Application app = currentApplication();
            if (app == null) return;
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    try {
                        Context context = app.getApplicationContext();
                        Toast.makeText(context, message + "\n(whole log copied, just paste it)",
                                Toast.LENGTH_LONG).show();
                        DebugLog.log(context, message);
                        copyLog(context, message);
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static Application currentApplication() throws Exception {
        Class<?> thread = Class.forName("android.app.ActivityThread");
        return (Application) thread.getMethod("currentApplication").invoke(null);
    }
}
