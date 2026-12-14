package ru.yanus171.feedexfork.sk;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.loader.ResourcesLoader;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.RequiresApi;

import com.google.android.material.color.SkColorLoaderBridge;

import java.util.WeakHashMap;

/**
 * 白い熊: lays the colour roles over the app's colour resources ("the mixed way" of the
 * black-yellow-theme skill, decided for this fork by 白い熊 on 2026-12-14, because it follows
 * upstream's tip): a layout, a drawable or a theme attribute that names one of the colours listed
 * in {@link SkRole#resources} resolves to the role's present value. Upstream's XML is therefore
 * not edited for colour, and a sync brings no colour conflicts.
 *
 * Needs Android 11. Below it the roles reach only what code paints, and the XML shows the values
 * written in values/ (the placeholders of sk_roles.xml for our own names).
 *
 * Applied to the application's resources at start and to each activity's before it is created;
 * an activity built at an older generation of the roles is recreated when it comes back.
 */
public final class SkPalette {
    private SkPalette() {}

    private static final String TAG = "SkPalette";

    private static final class Applied {
        final ResourcesLoader loader;
        final int generation;
        Applied(ResourcesLoader loader, int generation) { this.loader = loader; this.generation = generation; }
    }

    private static final WeakHashMap<Resources, Applied> sApplied = new WeakHashMap<>();
    private static final WeakHashMap<Activity, Integer> sBuiltAt = new WeakHashMap<>();

    public static void install(Application app) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R)
            return;
        apply(app);
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityPreCreated(Activity activity, Bundle state) {
                apply(activity);
                sBuiltAt.put(activity, SkRoles.generation());
            }
            @Override public void onActivityResumed(Activity activity) {
                final Integer at = sBuiltAt.get(activity);
                if (at != null && at != SkRoles.generation()) {
                    sBuiltAt.put(activity, SkRoles.generation());
                    activity.recreate();
                }
            }
            @Override public void onActivityCreated(Activity activity, Bundle state) { }
            @Override public void onActivityStarted(Activity activity) { }
            @Override public void onActivityPaused(Activity activity) { }
            @Override public void onActivityStopped(Activity activity) { }
            @Override public void onActivitySaveInstanceState(Activity activity, Bundle out) { }
            @Override public void onActivityDestroyed(Activity activity) { }
        });
    }

    /** Lays the roles over the resources of this context (and of the application). */
    public static synchronized void apply(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || context == null)
            return;
        applyTo(context);
        final Context app = context.getApplicationContext();
        if (app != null && app != context)
            applyTo(app);
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private static void applyTo(Context context) {
        final Resources resources = context.getResources();
        final Applied current = sApplied.get(resources);
        final int generation = SkRoles.generation();
        if (current != null && current.generation == generation)
            return;
        try {
            final ResourcesLoader loader = SkColorLoaderBridge.create(context, SkRoles.resourceColors(context));
            if (loader == null)
                return;
            if (current != null)
                resources.removeLoaders(current.loader);
            resources.addLoaders(loader);
            sApplied.put(resources, new Applied(loader, generation));
        } catch (Throwable e) {
            Log.e(TAG, "could not lay the colour roles over the resources", e);
        }
    }
}
