package ru.yanus171.feedexfork.sk;

import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.activity.EntryActivity;
import ru.yanus171.feedexfork.activity.HomeActivity;
import ru.yanus171.feedexfork.provider.FeedData;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.utils.UiUtils;

/**
 * 白い熊: "All files access" is asked for at every start by hand while it is not granted (black-yellow-theme
 * skill, "All files access is requested at the start"). A start by hand is the app's icon, or the app
 * coming back from the recent ones after its process was ended. A widget, a notification, a shared
 * address and the automation contract never bring the question up.
 */
public final class SkFileAccess {
    private SkFileAccess() {}

    // Once per start: due until it is answered, also when the screen is built anew in between.
    private static boolean sDue, sSeen;
    /** Another request is on the screen: the question comes right after it. */
    private static boolean sWaits;
    private static AlertDialog sDialog;
    private static Activity sOwner;

    private static boolean isGranted() {
        // Before Android 11 there is no such access; the storage permission is asked for by HomeActivity.
        return Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager();
    }

    private static boolean isFromIcon(Intent i) {
        return i != null && Intent.ACTION_MAIN.equals(i.getAction()) && i.hasCategory(Intent.CATEGORY_LAUNCHER);
    }

    // An article of ours, not an address that another app has opened here.
    private static boolean isOurs(Activity a) {
        if (a instanceof HomeActivity)
            return true;
        final Uri data = a instanceof EntryActivity && a.getIntent() != null ? a.getIntent().getData() : null;
        return data != null && FeedData.AUTHORITY.equals(data.getAuthority());
    }

    public static void onCreate(Activity a, Bundle state) {
        if (!isOurs(a))
            return;
        if (state == null ? isFromIcon(a.getIntent()) : !sSeen)
            sDue = true;
        sSeen = true;
    }

    public static void onNewIntent(Intent i) {
        if (isFromIcon(i))
            sDue = true;
    }

    public static void setWaits(AppCompatActivity a, boolean waits) {
        sWaits = waits;
        if (!waits)
            ask(a);
    }

    /** After the screen has come up. */
    public static void onResume(AppCompatActivity a) {
        a.getWindow().getDecorView().post(() -> ask(a));
    }

    public static void onDestroy(Activity a) {
        if (sOwner == a)
            close();
    }

    private static void close() {
        if (sDialog != null)
            sDialog.dismiss();
        sDialog = null;
        sOwner = null;
    }

    private static void ask(AppCompatActivity a) {
        if (isGranted()) {
            sDue = false;
            close();
            return;
        }
        if (!sDue || sWaits || sDialog != null || !isOurs(a) || a.isFinishing()
                || !a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)
                || ((KeyguardManager) a.getSystemService(Context.KEYGUARD_SERVICE)).isKeyguardLocked())
            return;
        sOwner = a;
        sDialog = Theme.CreateDialog(a)
                .setTitle(R.string.sk_file_access)
                .setIcon(SkUi.icon(a, R.drawable.sk_fd_directory, SkRoles.get(SkRole.DLG_TITLE)))
                .setMessage(R.string.sk_file_access_why)
                .setPositiveButton(R.string.sk_file_access_grant, (d, which) -> {
                    answered();
                    openPage(a);
                })
                .setNegativeButton(R.string.sk_file_access_later, (d, which) -> answered())
                .setOnCancelListener(d -> answered())
                .show();
        Theme.TintDialog(sDialog);
    }

    private static void answered() {
        sDue = false;
        sDialog = null;
        sOwner = null;
    }

    /** Android's page with the switch for this app. */
    static void openPage(Activity a) {
        try {
            a.startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.fromParts("package", a.getPackageName(), null)));
        } catch (ActivityNotFoundException | SecurityException e) {
            // Some builds of Android refuse the app's own page: then the list of all apps.
            try {
                a.startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            } catch (ActivityNotFoundException | SecurityException none) {
                UiUtils.styledToast(a, R.string.cant_open_activity, Toast.LENGTH_LONG);
            }
        }
    }
}
