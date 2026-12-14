package ru.yanus171.feedexfork.sk;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.activity.GeneralPrefsActivity;

/**
 * 白い熊: the 白い熊 記事 UI page as an activity of its own. It is the settings activity with another
 * fragment, so the directory picker, the import picker and the font-file picker the page's rows
 * use keep working as they are.
 */
public class SkUiActivity extends GeneralPrefsActivity {
    @Override protected int contentLayout() { return R.layout.activity_sk_ui; }
    @Override protected int titleRes() { return R.string.settings_category_fonts; }
}
