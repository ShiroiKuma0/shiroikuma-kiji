package ru.yanus171.feedexfork.sk;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.IOException;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.utils.UiUtils;
import ru.yanus171.feedexfork.view.ArticleSaver;
import ru.yanus171.feedexfork.view.MenuItem;
import ru.yanus171.feedexfork.view.MenuPills;

/**
 * 白い熊: the share panel in place of the system's sheet, with the look and measures of 書類管理's
 * skui/SkShareDialog.kt: every app that takes what is shared, as an outlined pill with its own icon,
 * in two columns where the screen is wide. A pill is held and moved to its place, and the order is
 * kept for every later share; held and let go, it shows its menu, with the editor of its name, icon and
 * colours (SkShareEditor). How a pill looks with its edits is SkSharePill.
 */
public final class SkShare {
    /** Makes a file of the article on screen, for a direct target that wants one. */
    public interface Article { void make(ArticleSaver.Kind kind, ArticleSaver.Ready ready); }

    private static final class Target {
        final ComponentName component;
        final SkShareLinks.Link link;   // a direct target; it has no component
        final String key;
        final SkSharePill pill;
        Target(ComponentName component, String label, Drawable icon) {
            this.component = component;
            this.key = component.flattenToString();
            this.link = null;
            this.pill = new SkSharePill(key, label, icon, null);
        }
        Target(SkShareLinks.Link link, Drawable icon) {
            this.component = null;
            this.key = link.key();
            this.link = link;
            this.pill = new SkSharePill(key, link.name, icon, link);
        }
    }

    private final Activity mActivity;
    private final Intent mSend;
    private final Article mArticle;
    private final List<Target> mTargets;
    private final int mColumns;
    private final Map<String, SkShareLinks.Edit> mEdits = SkShareLinks.edits();
    private final Adapter mAdapter = new Adapter();
    private static final int FRAME = 2;   // dp, the frame Theme.TintDialog draws
    private RecyclerView mList;
    private AlertDialog mDialog;

    /** @param send an ACTION_SEND or ACTION_SEND_MULTIPLE, not wrapped into a chooser */
    public static void show(Context context, Intent send) { show(context, send, null); }

    /** @param article the open article, null where only its address is at hand */
    public static void show(Context context, Intent send, Article article) { show(context, send, article, null); }

    private static void show(Context context, Intent send, Article article, Runnable then) {
        final Activity activity = activityOf(context);
        if (activity == null) {
            context.startActivity(Intent.createChooser(send, context.getString(R.string.menu_share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        // Names and icons of some thirty apps are read from their packages: not on the drawing thread.
        new Thread(() -> {
            final List<Target> targets = ordered(targets(activity, send));
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed())
                    return;
                new SkShare(activity, send, article, targets).open();
                if (then != null)
                    then.run();
            });
        }).start();
    }

    private static Activity activityOf(Context c) {
        while (c instanceof ContextWrapper) {
            if (c instanceof Activity)
                return (Activity) c;
            c = ((ContextWrapper) c).getBaseContext();
        }
        return null;
    }

    private SkShare(Activity activity, Intent send, Article article, List<Target> targets) {
        mActivity = activity;
        mArticle = article;
        mSend = send;
        mTargets = targets;
        mColumns = activity.getResources().getConfiguration().screenWidthDp >= 600 ? 2 : 1;
    }

    private static List<Target> targets(Context c, Intent send) {
        final PackageManager pm = c.getPackageManager();
        final List<Target> out = new ArrayList<>();
        final List<String> hidden = SkShareLinks.hidden();
        for (ResolveInfo info : pm.queryIntentActivities(send, PackageManager.MATCH_DEFAULT_ONLY))
            if (info.activityInfo.exported && !info.activityInfo.packageName.equals(c.getPackageName()))
                out.add(new Target(new ComponentName(info.activityInfo.packageName, info.activityInfo.name),
                        info.loadLabel(pm).toString(), info.loadIcon(pm)));
        for (int i = out.size() - 1; i >= 0; i--)
            if (hidden.contains(out.get(i).key))
                out.remove(i);
        // By the original names: a new name moves nothing.
        final Collator collator = Collator.getInstance();
        Collections.sort(out, (a, b) -> collator.compare(a.pill.getName(), b.pill.getName()));
        // A mail with a fixed receiver: a target gets its files or its text, never the address (sendTo).
        // An empty one has nothing for a target.
        final boolean isEmpty = !send.hasExtra(Intent.EXTRA_STREAM) && TextUtils.isEmpty(send.getCharSequenceExtra(Intent.EXTRA_TEXT));
        final List<SkShareLinks.Link> links = isMail(send) && isEmpty ? new ArrayList<>() : SkShareLinks.all();
        for (int i = 0; i < links.size(); i++) {
            Drawable icon = null;
            try {
                icon = pm.getApplicationIcon(links.get(i).app);
            } catch (PackageManager.NameNotFoundException e) {
                // The app is gone; the pill stays, so that it can be removed.
            }
            out.add(i, new Target(links.get(i), icon));
        }
        return out;
    }

    // ---- the order -----------------------------------------------------------------------------

    // An app without a place, a new one, keeps to the alphabet behind those that have one.
    private static List<Target> ordered(List<Target> targets) {
        final Map<String, Integer> places = new HashMap<>();
        for (String key : SkShareLinks.order())
            places.put(key, places.size());
        Collections.sort(targets, (a, b) -> Integer.compare(place(places, a), place(places, b)));
        return targets;
    }

    private static int place(Map<String, Integer> places, Target t) {
        final Integer at = places.get(t.key);
        return at == null ? Integer.MAX_VALUE : at;
    }

    // The panel shows only the apps for the kind of thing being shared. Those not on it stay behind
    // the one they used to follow.
    private void keepOrder() {
        final List<String> shown = new ArrayList<>();
        for (Target t : mTargets)
            shown.add(t.key);
        final List<String> merged = new ArrayList<>();
        final Map<String, List<String>> behind = new HashMap<>();
        String last = null;
        for (String key : SkShareLinks.order())
            if (shown.contains(key))
                last = key;
            else if (last == null)
                merged.add(key);
            else {
                if (!behind.containsKey(last))
                    behind.put(last, new ArrayList<>());
                behind.get(last).add(key);
            }
        for (String key : shown) {
            merged.add(key);
            if (behind.containsKey(key))
                merged.addAll(behind.get(key));
        }
        SkShareLinks.setOrder(merged);
    }

    private void move(int from, int to) {
        mTargets.add(to, mTargets.remove(from));
        mAdapter.notifyItemMoved(from, to);
    }

    private void moveAndKeep(int from, int to) {
        move(from, to);
        mList.scrollToPosition(to);
        keepOrder();
    }

    // ---- the panel -----------------------------------------------------------------------------

    private int dp(float v) { return SkUi.dp(mActivity, v); }

    private void open() {
        mList = new RecyclerView(mActivity);
        mList.setLayoutManager(new GridLayoutManager(mActivity, mColumns));
        mList.setAdapter(mAdapter);
        // Below the last line there is room for the button that floats over the list.
        mList.setPadding(dp(13) - dp(FRAME), dp(4), dp(13) - dp(FRAME), dp(46));
        mList.setClipToPadding(false);
        new ItemTouchHelper(new Drag()).attachToRecyclerView(mList);

        final Button cancel = new Button(mActivity);
        cancel.setText(android.R.string.cancel);
        cancel.setTextSize(16);
        Theme.Pill(cancel, false, SkRoles.get(SkRole.DLG_BTN_TEXT), SkRoles.get(SkRole.DLG_BTN_FRAME));
        final GradientDrawable ground = new GradientDrawable();
        ground.setColor(SkRoles.get(SkRole.DLG_GROUND));
        ground.setCornerRadius(dp(100));
        cancel.setBackground(new LayerDrawable(new Drawable[]{ ground, cancel.getBackground() }));
        cancel.setMinHeight(dp(36));
        cancel.setStateListAnimator(null);
        cancel.setTag(R.id.sk_styled, Boolean.TRUE);
        cancel.setOnClickListener(v -> mDialog.dismiss());

        final Fade fade = new Fade(mActivity);
        final SkScrollBar bar = new SkScrollBar(mActivity, mList, null, new Scroll(cancel)).within();
        final FrameLayout.LayoutParams barAt = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        barAt.rightMargin = dp(3);
        barAt.bottomMargin = dp(4);
        final FrameLayout.LayoutParams cancelAt = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.RIGHT);
        cancelAt.rightMargin = dp(16) - dp(FRAME);
        cancelAt.bottomMargin = dp(8) - dp(FRAME);
        final Pane pane = new Pane(mActivity);
        // The frame of the window is drawn behind its contents.
        pane.setPadding(dp(FRAME), 0, dp(FRAME), dp(FRAME));
        pane.addView(mList, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        pane.addView(fade, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pane.addView(bar, barAt);
        pane.addView(cancel, cancelAt);
        final Runnable moved = () -> {
            bar.update();
            fade.invalidate();
        };
        mList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(@NonNull RecyclerView list, int dx, int dy) { moved.run(); }
        });
        mList.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> moved.run());

        final AlertDialog.Builder builder = Theme.CreateDialog(mActivity);
        builder.setTitle(R.string.menu_share);
        builder.setIcon(SkUi.icon(mActivity, R.drawable.ic_share, SkRoles.get(SkRole.DLG_TITLE)));
        builder.setView(pane);
        mDialog = builder.show();
        Theme.TintDialog(mDialog);
        fit();
    }

    /** As tall as the list; what lies over it takes its size from it. */
    private final class Pane extends FrameLayout {
        Pane(Context c) { super(c); }
        @Override
        protected void onMeasure(int wide, int tall) {
            int height = MeasureSpec.getSize(tall);
            if (MeasureSpec.getMode(tall) != MeasureSpec.EXACTLY) {
                measureChildWithMargins(mList, wide, 0, tall, 0);
                height = mList.getMeasuredHeight() + getPaddingTop() + getPaddingBottom();
            }
            super.onMeasure(wide, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
        }
    }

    /** The list comes out of the ground and goes back into it, wherever more of it follows. */
    private final class Fade extends View {
        private final Paint mPaint = new Paint();
        Fade(Context c) { super(c); }
        @Override
        protected void onDraw(Canvas canvas) {
            final int ground = SkRoles.get(SkRole.DLG_GROUND);
            final float above = lines(true), below = lines(false), top = dp(48), bottom = dp(80);
            if (above > 0)
                band(canvas, 0, top, SkRoles.alpha(ground, Math.min(1, above / top)), SkRoles.alpha(ground, 0));
            if (below > 0)
                band(canvas, getHeight() - bottom, getHeight(), SkRoles.alpha(ground, 0), SkRoles.alpha(ground, Math.min(1, below / bottom)));
        }
        private void band(Canvas canvas, float from, float to, int first, int last) {
            mPaint.setShader(new LinearGradient(0, from, 0, to, first, last, Shader.TileMode.CLAMP));
            canvas.drawRect(0, from, getWidth(), to, mPaint);
        }
    }

    // Pixels of the list above what is shown of it, or below.
    private float lines(boolean above) {
        final View first = mList.getChildCount() == 0 ? null : mList.getChildAt(0);
        final int at = first == null ? -1 : mList.getChildAdapterPosition(first);
        if (at < 0)
            return 0;
        final float line = first.getHeight() + 2 * dp(3);
        final float gone = at / mColumns * line - (first.getTop() - dp(3) - mList.getPaddingTop());
        if (above)
            return mList.canScrollVertically(-1) ? Math.max(0, gone) : 0;
        final float all = (mAdapter.getItemCount() + mColumns - 1) / mColumns * line + mList.getPaddingTop() + mList.getPaddingBottom();
        return mList.canScrollVertically(1) ? Math.max(0, all - mList.getHeight() - gone) : 0;
    }

    private final class Scroll implements SkScrollBar.Source {
        private final View mCorner;
        Scroll(View corner) { mCorner = corner; }
        @Override public float part() {
            final float above = lines(true), room = above + lines(false);
            return room <= 0 ? -1 : above / room;
        }
        @Override public void scrollTo(float part) {
            final float above = lines(true), room = above + lines(false);
            mList.scrollBy(0, Math.round(part * room - above));
        }
        // "Add…" is not counted.
        @Override public String count() {
            final int last = ((GridLayoutManager) mList.getLayoutManager()).findLastVisibleItemPosition();
            return last < 0 || part() < 0 ? "" : Math.min(last + 1, mTargets.size()) + "/" + mTargets.size();
        }
        @Override public View corner() { return mCorner; }
        @Override public boolean raised() { return true; }
    }

    // The window is centred on the whole screen, the status bar included: one that is as tall as
    // the screen lets it be has its top frame beneath that bar. So it stays clear of the higher bar
    // at both ends, and the list scrolls inside.
    private void fit() {
        final Window window = mDialog.getWindow();
        final View screen = mActivity.getWindow().getDecorView();
        final WindowInsets insets = screen.getRootWindowInsets();
        if (window == null || insets == null || screen.getHeight() == 0)
            return;
        final int bar = Math.max(insets.getStableInsetTop(), insets.getStableInsetBottom());
        final int width = Math.min(screen.getWidth() - dp(32), dp(mColumns == 2 ? 620 : 420));
        final View panel = window.getDecorView();
        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(screen.getHeight() - 2 * (bar + dp(8)), View.MeasureSpec.AT_MOST));
        window.setLayout(width, panel.getMeasuredHeight());
    }

    private void send(Target t) {
        mDialog.dismiss();
        if (t.link != null) {
            sendTo(t.link);
            return;
        }
        // A task of its own for the other app, as the system's sheet gives it.
        final Intent intent = new Intent(mSend).setComponent(t.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        if (intent.hasExtra(Intent.EXTRA_STREAM))
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            mActivity.startActivity(intent);
        } catch (android.content.ActivityNotFoundException | SecurityException e) {
            UiUtils.toast(R.string.cant_open_activity);
        }
    }

    // ---- direct targets ------------------------------------------------------------------------

    private void sendTo(SkShareLinks.Link link) {
        final ArrayList<Uri> files = new ArrayList<>();
        final Object stream = mSend.getExtras() == null ? null : mSend.getExtras().get(Intent.EXTRA_STREAM);
        if (stream instanceof Uri)
            files.add((Uri) stream);
        else if (stream instanceof List)
            for (Object o : (List<?>) stream)
                if (o instanceof Uri)
                    files.add((Uri) o);
        if (!files.isEmpty()) {
            deliver(link, files, isMail(mSend) ? typeOf(files) : mSend.getType());
            return;
        }
        if (link.form != SkShareLinks.Form.LINK && mArticle != null) {
            final ArticleSaver.Kind kind = link.form == SkShareLinks.Form.PDF ? ArticleSaver.Kind.PDF : ArticleSaver.Kind.HTML;
            mArticle.make(kind, (file, name) -> {
                // Saving uses the prepared file again: this one goes its own way.
                final File out = SkShareLinks.outgoing(mActivity, name);
                if (file.renameTo(out))
                    deliver(link, one(out), kind.mime);
                else
                    UiUtils.toast(R.string.sk_save_failed);
            });
            return;
        }
        final CharSequence text = mSend.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if (link.form != SkShareLinks.Form.LINK)
            UiUtils.toast(R.string.sk_share_only_link);
        // As it is, where the app says that it takes text; else as a file.
        final Intent plain = text == null ? null : SkShareLinks.sendingText(mActivity, link, mSend.getStringExtra(Intent.EXTRA_SUBJECT), text.toString());
        if (plain != null) {
            start(plain);
            return;
        }
        try {
            final File out = SkShareLinks.textFile(mActivity, mSend.getStringExtra(Intent.EXTRA_SUBJECT), text == null ? "" : text.toString());
            deliver(link, one(out), out.getName().endsWith(".html") ? "text/html" : "text/plain");
        } catch (IOException e) {
            UiUtils.toast(R.string.sk_save_failed);
        }
    }

    private static boolean isMail(Intent send) {
        return send.hasExtra(Intent.EXTRA_EMAIL) || Intent.ACTION_SENDTO.equals(send.getAction()) || "message/rfc822".equals(send.getType());
    }

    // The type of a mail is that of the mail: its files are asked for their own. Several that differ
    // go under what they have in common.
    private String typeOf(List<Uri> files) {
        String common = null;
        for (Uri file : files) {
            String type = mActivity.getContentResolver().getType(file);
            if (type == null) {
                final String ending = android.webkit.MimeTypeMap.getFileExtensionFromUrl(file.toString());
                type = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ending.toLowerCase(java.util.Locale.ROOT));
            }
            if (type == null || type.indexOf('/') < 0)
                return "*/*";
            if (common == null || common.equals(type))
                common = type;
            else if (common.substring(0, common.indexOf('/')).equals(type.substring(0, type.indexOf('/'))))
                common = type.substring(0, type.indexOf('/')) + "/*";
            else
                return "*/*";
        }
        return common;
    }

    private static ArrayList<Uri> one(File file) {
        final ArrayList<Uri> list = new ArrayList<>();
        list.add(SkShareLinks.uri(file));
        return list;
    }

    private void deliver(SkShareLinks.Link link, ArrayList<Uri> files, String type) {
        final Intent intent = SkShareLinks.sending(mActivity, link, files, type == null ? "*/*" : type);
        if (intent == null) {
            UiUtils.toast(R.string.sk_share_app_gone);
            return;
        }
        // The transfer may outlive the window it began in, and with it the right to read.
        for (Uri file : files)
            try {
                mActivity.grantUriPermission(link.app, file, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException e) {
                // Not ours to give; the intent's own grant is tried below.
            }
        start(intent);
    }

    private void start(Intent intent) {
        try {
            mActivity.startActivity(intent);
        } catch (android.content.ActivityNotFoundException | SecurityException e) {
            UiUtils.toast(R.string.cant_open_activity);
        }
    }

    private void again() { again(null); }

    private void again(Runnable then) {
        mDialog.dismiss();
        show(mActivity, mSend, mArticle, then);
    }

    // The menu of "Add…": the apps that offer places of their own, and the hidden apps.
    private void add() {
        final List<MenuItem> rows = new ArrayList<>();
        for (Map.Entry<String, String> app : SkShareLinks.offering(mActivity).entrySet())
            rows.add(new MenuItem(mActivity.getString(R.string.sk_share_target_in, app.getValue()), R.drawable.ic_add_circle_outline,
                    (d, w) -> pick(app.getKey())).share().opens());
        final int hidden = SkShareLinks.hidden().size();
        if (hidden > 0)
            rows.add(new MenuItem(mActivity.getString(R.string.sk_share_hidden, hidden), R.drawable.ic_visibility, (d, w) -> showHidden()).opens());
        if (rows.isEmpty())
            UiUtils.toast(R.string.sk_share_nothing_to_add);
        else
            MenuItem.ShowMenu(rows.toArray(new MenuItem[0]), mActivity.getString(R.string.sk_share_add_title), mActivity);
    }

    private void pick(String app) {
        if (!(mActivity instanceof ComponentActivity))
            return;
        SkShareLinks.pick((ComponentActivity) mActivity, app, null, (link, isProtected) -> {
            for (SkShareLinks.Link l : SkShareLinks.all())
                if (l.key().equals(link.key())) {
                    UiUtils.toast(R.string.sk_share_link_exists);
                    return;
                }
            if (isProtected) {
                // Nothing of it is kept before "Add" is tapped.
                Drawable icon = null;
                try {
                    icon = mActivity.getPackageManager().getApplicationIcon(app);
                } catch (PackageManager.NameNotFoundException e) {
                    // It has just answered; without its icon the general one stands in.
                }
                edit(new SkSharePill(link.key(), link.name, icon, link), true, true);
            } else if (SkShareLinks.save(null, link, null))
                // The question stands over the new panel.
                again(() -> chooseForm(link));
        });
    }

    private void edit(SkSharePill pill, boolean isNew, boolean isProtected) {
        new SkShareEditor((ComponentActivity) mActivity, pill, isNew, isProtected,
                link -> again(isNew ? () -> chooseForm(link) : null));
    }

    private static String shownName(SkShareLinks.Link link) {
        final SkShareLinks.Edit edit = SkShareLinks.edits().get(link.key());
        return edit == null || edit.name == null ? link.name : edit.name;
    }

    private void chooseForm(SkShareLinks.Link link) {
        final List<MenuItem> rows = new ArrayList<>();
        for (SkShareLinks.Form form : SkShareLinks.Form.values())
            rows.add(new MenuItem((form == link.form ? "✓ " : "") + mActivity.getString(form.label), form.icon, (d, w) -> {
                link.form = form;
                SkShareLinks.setForm(link);
            }).share());
        MenuItem.ShowMenu(rows.toArray(new MenuItem[0]), mActivity.getString(R.string.sk_share_form_title, shownName(link)), mActivity);
    }

    private void showHidden() {
        final PackageManager pm = mActivity.getPackageManager();
        final List<MenuItem> rows = new ArrayList<>();
        for (String key : SkShareLinks.hidden()) {
            String label = key;
            try {
                label = pm.getActivityInfo(ComponentName.unflattenFromString(key), 0).loadLabel(pm).toString();
            } catch (PackageManager.NameNotFoundException | NullPointerException e) {
                // No longer installed: its address stands for the name.
            }
            final SkShareLinks.Edit edit = mEdits.get(key);
            rows.add(new MenuItem(edit == null || edit.name == null ? label : edit.name, R.drawable.ic_visibility, (d, w) -> {
                SkShareLinks.setHidden(key, false);
                again();
            }));
        }
        MenuItem.ShowMenu(rows.toArray(new MenuItem[0]), mActivity.getString(R.string.sk_share_hidden_title), mActivity);
    }

    private void menu(Target t) {
        final int at = mTargets.indexOf(t), end = mTargets.size() - 1;
        final List<MenuItem> rows = new ArrayList<>();
        if (mActivity instanceof ComponentActivity)
            rows.add(new MenuItem(R.string.sk_share_edit, R.drawable.sk_fd_edit, (d, w) -> edit(t.pill, false, false)).mark().opens());
        if (at > 0)
            rows.add(new MenuItem(R.string.sk_share_to_top, R.drawable.ic_sk_arrow_up, (d, w) -> moveAndKeep(at, 0)));
        if (at < end)
            rows.add(new MenuItem(R.string.sk_share_to_bottom, R.drawable.ic_sk_arrow_down, (d, w) -> moveAndKeep(at, end)));
        if (!SkShareLinks.order().isEmpty())
            rows.add(new MenuItem(R.string.sk_share_reset_order, R.drawable.ic_sk_reorder, (d, w) -> {
                SkShareLinks.resetOrder();
                again();
            }).connect());
        if (t.link != null) {
            rows.add(new MenuItem(mActivity.getString(R.string.sk_share_form, mActivity.getString(t.link.form.label)), t.link.form.icon,
                    (d, w) -> chooseForm(t.link)).share().opens());
            rows.add(new MenuItem(R.string.sk_share_remove, R.drawable.ic_delete, (d, w) -> {
                SkShareLinks.remove(t.link);
                again();
            }).destructive());
        } else
            rows.add(new MenuItem(R.string.sk_share_hide, R.drawable.ic_close, (d, w) -> {
                SkShareLinks.setHidden(t.key, true);
                again();
            }).block());
        if (!rows.isEmpty())
            MenuItem.ShowMenu(rows.toArray(new MenuItem[0]), t.pill.shownName(mEdits.get(t.key)), mActivity);
    }

    // ---- the pills -----------------------------------------------------------------------------

    private Drawable pill(Target t, boolean held) {
        return SkUi.pill(mActivity, t == null ? SkRoles.get(SkRole.MENU_FRAME) : t.pill.frameColor(mEdits.get(t.key)), held);
    }

    private static final class Holder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView label;
        Holder(View row, ImageView icon, TextView label) {
            super(row);
            this.icon = icon;
            this.label = label;
        }
    }

    private final class Adapter extends RecyclerView.Adapter<Holder> {
        @Override
        public int getItemCount() { return mTargets.size() + 1; }   // the last one is "Add…"

        @Override
        public int getItemViewType(int position) { return position < mTargets.size() ? 0 : 1; }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            final LinearLayout row = new LinearLayout(mActivity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(7), dp(14), dp(7));
            row.setBackground(pill(null, false));
            final RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            row.setLayoutParams(lp);

            final ImageView icon = new ImageView(mActivity);
            final LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(28), dp(28));
            iconLp.setMarginEnd(dp(10));
            row.addView(icon, iconLp);

            final TextView label = SkUi.text(mActivity, "", 16, SkRoles.get(SkRole.MENU_LABEL), false);
            label.setSingleLine();
            label.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (type == 1) {
                icon.setImageDrawable(SkUi.icon(mActivity, R.drawable.ic_add_circle_outline, SkRoles.get(SkRole.MENU_SHARE)));
                label.setText(R.string.sk_share_add);
                final ImageView opens = new ImageView(mActivity);
                opens.setImageDrawable(MenuPills.chevron(mActivity, SkRoles.get(SkRole.MENU_LABEL)));
                row.addView(opens);
                row.setOnClickListener(v -> add());
            }
            return new Holder(row, icon, label);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            if (position >= mTargets.size())
                return;
            final Target t = mTargets.get(position);
            final SkShareLinks.Edit edit = mEdits.get(t.key);
            h.icon.setImageDrawable(t.pill.icon(mActivity, edit));
            h.label.setText(t.pill.shownName(edit));
            h.label.setTextColor(t.pill.textColor(edit));
            h.itemView.setBackground(pill(t, false));
            h.itemView.setOnClickListener(v -> send(t));
        }
    }

    private final class Drag extends ItemTouchHelper.Callback {
        private boolean mMoved;
        private Target mHeld;

        @Override
        public int getMovementFlags(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder h) {
            return h.getItemViewType() == 1 ? 0 : makeMovementFlags(ItemTouchHelper.UP | ItemTouchHelper.DOWN
                    | (mColumns > 1 ? ItemTouchHelper.START | ItemTouchHelper.END : 0), 0);
        }

        @Override
        public boolean onMove(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder h, @NonNull RecyclerView.ViewHolder over) {
            final int from = h.getAdapterPosition(), to = over.getAdapterPosition();
            if (from < 0 || to < 0 || to >= mTargets.size())
                return false;
            move(from, to);
            mMoved = true;
            return true;
        }

        @Override
        public void onSwiped(@NonNull RecyclerView.ViewHolder h, int direction) {}

        @Override
        public void onSelectedChanged(RecyclerView.ViewHolder h, int state) {
            super.onSelectedChanged(h, state);
            if (state != ItemTouchHelper.ACTION_STATE_DRAG || h == null || h.getAdapterPosition() < 0)
                return;
            mMoved = false;
            mHeld = mTargets.get(h.getAdapterPosition());
            h.itemView.setBackground(pill(mHeld, true));
        }

        @Override
        public void clearView(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder h) {
            super.clearView(list, h);
            final Target held = mHeld;
            h.itemView.setBackground(pill(held, false));
            mHeld = null;
            if (held == null || !mDialog.isShowing())
                return;
            if (mMoved)
                keepOrder();
            else
                menu(held);
        }
    }
}
