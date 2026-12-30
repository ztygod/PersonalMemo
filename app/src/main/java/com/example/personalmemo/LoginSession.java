package com.example.personalmemo;

import android.app.Activity;
import android.content.Intent;

/** 登录状态只保留在进程内。退出登录时同时清除备忘录页面的返回栈。 */
final class LoginSession {
    private static boolean signedIn;

    private LoginSession() {}

    static boolean isSignedIn() {
        return signedIn;
    }

    static void signIn(Activity activity) {
        signedIn = true;
        openAsRoot(activity, MainActivity.class);
    }

    static void signOut(Activity activity) {
        signedIn = false;
        openAsRoot(activity, LoginActivity.class);
    }

    private static void openAsRoot(Activity activity, Class<? extends Activity> destination) {
        Intent intent = new Intent(activity, destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
