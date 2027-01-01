#!/usr/bin/env python3
"""白い熊 記事 — the one table of colour roles. Generates sk/SkRole.java, values/sk_roles.xml and the
role strings (English, Japanese). Run from the repository root:  python3 tools/sk_roles.py
Columns: id, pref key, default, section, icon, English label, Japanese label, colour resource names
laid over at run time (upstream's own names and our sk_* names)."""
import re, os
Y, K = "#FFFF00", "#000000"
ROLES = [
 # --- Foundation
 ("WINDOW",        "chrome_bg",          K,        "foundation", "The app’s ground", "アプリの地色", ["sk_window","black_theme_prefItemBackground","black_theme_prefCategoryBackground","dark_theme_background","dark_theme_prefItemBackground","dark_theme_prefCategoryBackground"]),
 ("ACCENT",        "sk_accent",          Y,        "foundation", "Accent", "基調色", ["sk_accent","black_theme_color_accent","dark_theme_color_accent"]),
 ("DIM",           "sk_dim",             "#C8C800","foundation", "Dim gold — descriptions and notes", "くすんだ金色 — 説明と注記", ["sk_dim"]),
 ("DIVIDER",       "sk_divider",         "#B3B300","foundation", "Dividers", "区切り線", ["sk_divider"]),
 ("STATUS_BAR",    "sk_status_bar",      K,        "foundation", "Status bar", "ステータスバー", ["sk_status_bar","black_theme_color_primary_dark","dark_theme_color_primary_dark"]),
 ("NAV_BAR",       "sk_nav_bar",         K,        "foundation", "Navigation bar", "ナビゲーションバー", ["sk_nav_bar"]),
 # --- Text
 ("TEXT",          "sk_text",            Y,        "text", "Text", "文字", ["sk_text"]),
 ("TEXT_SECOND",   "sk_text_second",     Y,        "text", "Secondary text", "補助の文字", ["sk_text_second"]),
 ("TEXT_HINT",     "sk_text_hint",       "#8C8C00","text", "Hints in empty fields", "入力欄の案内文", ["sk_text_hint"]),
 ("TEXT_LINK",     "sk_text_link",       Y,        "text", "Links in the app’s own texts", "アプリ内の文章のリンク", ["sk_text_link"]),
 ("FIELD_TEXT",    "sk_field_text",      Y,        "text", "Text field — text", "入力欄 — 文字", ["sk_field_text"]),
 ("FIELD_FRAME",   "sk_field_frame",     Y,        "text", "Text field — frame", "入力欄 — 枠", ["sk_field_frame"]),
 ("FIELD_GROUND",  "sk_field_ground",    K,        "text", "Text field — ground", "入力欄 — 地色", ["sk_field_ground"]),
 ("CURSOR",        "sk_cursor",          Y,        "text", "Cursor", "カーソル", ["sk_cursor"]),
 ("SELECTION",     "sk_selection",       "#555500","text", "Selected text", "選択した文字の地色", ["sk_selection"]),
 # --- Buttons
 ("BTN_TEXT",      "sk_btn_text",        Y,        "buttons", "Button — label", "ボタン — 文字", ["sk_btn_text"]),
 ("BTN_FRAME",     "sk_btn_frame",       Y,        "buttons", "Button — frame", "ボタン — 枠", ["sk_btn_frame"]),
 ("BTN_GROUND",    "sk_btn_ground",      K,        "buttons", "Button — ground", "ボタン — 地色", ["sk_btn_ground"]),
 ("BTN_ICON",      "sk_btn_icon",        Y,        "buttons", "Icon buttons", "アイコンのボタン", ["sk_btn_icon"]),
 ("FAB_ICON",      "sk_fab_icon",        Y,        "buttons", "Round button — icon and ring", "丸いボタン — アイコンと輪", ["sk_fab_icon"]),
 ("FAB_GROUND",    "sk_fab_ground",      K,        "buttons", "Round button — ground", "丸いボタン — 地色", ["sk_fab_ground"]),
 # --- Dialogs
 ("DLG_GROUND",    "sk_dlg_ground",      K,        "dialogs", "Dialog — ground", "ダイアログ — 地色", ["sk_dlg_ground"]),
 ("DLG_FRAME",     "sk_dlg_frame",       Y,        "dialogs", "Dialog — frame", "ダイアログ — 枠", ["sk_dlg_frame"]),
 ("DLG_TITLE",     "sk_dlg_title",       Y,        "dialogs", "Dialog — title", "ダイアログ — 表題", ["sk_dlg_title"]),
 ("DLG_TEXT",      "sk_dlg_text",        Y,        "dialogs", "Dialog — text", "ダイアログ — 本文", ["sk_dlg_text"]),
 ("DLG_BTN_TEXT",  "sk_dlg_btn_text",    Y,        "dialogs", "Dialog button — label", "ダイアログのボタン — 文字", ["sk_dlg_btn_text"]),
 ("DLG_BTN_FRAME", "sk_dlg_btn_frame",   Y,        "dialogs", "Dialog button — frame", "ダイアログのボタン — 枠", ["sk_dlg_btn_frame"]),
 ("DLG_CAUTION",   "sk_dlg_caution",     "#FF8000","dialogs", "Dialog — a caution", "ダイアログ — 注意書き", ["sk_dlg_caution"]),
 # --- Switches
 ("SWITCH_ON",     "sk_switch_on",       Y,        "switches", "Switch — on", "スイッチ — オン", ["sk_switch_on"]),
 ("SWITCH_OFF",    "sk_switch_off",      "#8C8C00","switches", "Switch — off", "スイッチ — オフ", ["sk_switch_off"]),
 ("MARK_ON",       "sk_mark_on",         Y,        "switches", "Selection mark — chosen", "選択の印 — 選択中", ["sk_mark_on"]),
 ("MARK_OFF",      "sk_mark_off",        "#8C8C00","switches", "Selection mark — not chosen", "選択の印 — 未選択", ["sk_mark_off"]),
 ("SLIDER",        "sk_slider",          Y,        "switches", "Slider", "スライダー", ["sk_slider"]),
 # --- Menus
 ("MENU_GROUND",   "sk_menu_ground",     K,        "menus", "Menu — ground", "メニュー — 地色", ["sk_menu_ground"]),
 ("MENU_FRAME",    "sk_menu_frame",      Y,        "menus", "Menu — frame", "メニュー — 枠", ["sk_menu_frame"]),
 ("MENU_LABEL",    "sk_menu_label",      Y,        "menus", "Menu row — label and pill", "メニューの行 — 文字と枠", ["sk_menu_label"]),
 ("MENU_DIVIDER",  "sk_menu_divider",    "#B3B300","menus", "Menu — group divider", "メニュー — 区切り線", ["sk_menu_divider"]),
 ("MENU_VIEW",     "sk_menu_view",       Y,        "menus", "Icon: view, open, settings", "アイコン: 表示・開く・設定", ["sk_menu_view"]),
 ("MENU_CONNECT",  "chrome_menu_connect","#00A550","menus", "Icon: load, refresh, reset", "アイコン: 読み込み・更新・リセット", ["menu_connect"]),
 ("MENU_MARK",     "chrome_menu_mark",   "#0066FF","menus", "Icon: mark, write", "アイコン: 印を付ける・書く", ["menu_mark"]),
 ("MENU_CONTACT",  "sk_menu_contact",    "#00B0FF","menus", "Icon: feeds and labels", "アイコン: フィードとラベル", ["sk_menu_contact"]),
 ("MENU_SHARE",    "chrome_menu_share",  "#FF8000","menus", "Icon: copy, share, export", "アイコン: コピー・共有・書き出し", ["menu_share"]),
 ("MENU_BLOCK",    "chrome_menu_block",  "#FF3D7F","menus", "Icon: block, hide, cancel", "アイコン: 遮断・隠す・中止", ["menu_block"]),
 ("DELETE",        "chrome_warning",     "#FF0000","menus", "Delete and warnings", "削除と警告", ["menu_warning"]),
 # --- Lists
 ("LIST_TITLE",    "sk_list_title",      Y,        "lists", "Article list — title", "記事一覧 — 表題", ["sk_list_title","dark_theme_color_unread"]),
 ("LIST_SECOND",   "sk_list_second",     "#C8C800","lists", "Article list — source and date", "記事一覧 — 出典と日付", ["sk_list_second"]),
 ("LIST_READ",     "sk_list_read",       "#808080","lists", "Article list — read articles", "記事一覧 — 既読の記事", ["sk_list_read","dark_theme_color_read"]),
 ("LIST_FRAME",    "sk_list_frame",      Y,        "lists", "Article list — card frame", "記事一覧 — カードの枠", ["sk_list_frame"]),
 ("LIST_ICON",     "sk_list_icon",       Y,        "lists", "Article list — row icons", "記事一覧 — 行のアイコン", ["sk_list_icon"]),
 ("LIST_DIVIDER",  "sk_list_divider",    "#B3B300","lists", "Lists — divider", "一覧 — 区切り線", ["sk_list_divider"]),
 ("FEEDS_TEXT",    "sk_feeds_text",      Y,        "lists", "Feeds screen — text", "フィード画面 — 文字", ["sk_feeds_text"]),
 # --- Bars
 ("BAR_FG",        "chrome_fg",          Y,        "bars", "Top bar — title and icons", "上部バー — 表題とアイコン", ["sk_bar_fg"]),
 ("BAR_GROUND",    "sk_bar_ground",      K,        "bars", "Top bar — ground", "上部バー — 地色", ["sk_bar_ground","black_theme_color_primary","dark_theme_color_primary"]),
 ("SEARCH_BAR",    "sk_search_bar",      K,        "bars", "Search bar — ground", "検索バー — 地色", ["sk_search_bar","black_theme_search_bar_color"]),
 ("DRAWER_GROUND", "sk_drawer_ground",   K,        "bars", "Side menu — ground", "サイドメニュー — 地色", ["sk_drawer_ground","black_theme_drawer_background","dark_theme_drawer_background"]),
 ("DRAWER_TEXT",   "sk_drawer_text",     Y,        "bars", "Side menu — text", "サイドメニュー — 文字", ["sk_drawer_text"]),
 ("DRAWER_COUNT",  "sk_drawer_count",    Y,        "bars", "Side menu — unread counts", "サイドメニュー — 未読数", ["sk_drawer_count"]),
 ("DRAWER_DIVIDER","sk_drawer_divider",  "#B3B300","bars", "Side menu — divider", "サイドメニュー — 区切り線", ["sk_drawer_divider"]),
 # --- Settings pages
 ("TAB_LABEL",     "sk_tab_label",       Y,        "bars", "Tabs — label of the shown tab", "タブ — 表示中のタブの文字", ["sk_tab_label"]),
 ("TAB_DIM",       "sk_tab_dim",         "#B3B300","bars", "Tabs — label of the other tabs", "タブ — 他のタブの文字", ["sk_tab_dim"]),
 ("TAB_FRAME",     "sk_tab_frame",       Y,        "bars", "Tabs — frame", "タブ — 枠", ["sk_tab_frame"]),
 ("TAB_GROUND",    "sk_tab_ground",      K,        "bars", "Tabs — ground", "タブ — 地色", ["sk_tab_ground"]),
 ("TAB_LIST",      "sk_tab_list",        Y,        "bars", "Tabs — icon of a list", "タブ — 一覧のアイコン", ["sk_tab_list"]),
 ("TAB_ARTICLE",   "sk_tab_article",     "#00B0FF","bars", "Tabs — icon of an article", "タブ — 記事のアイコン", ["sk_tab_article"]),
 ("TAB_CLOSE_ON",  "sk_tab_close_on",    Y,        "bars", "Tabs — closing cross of the shown tab", "タブ — 表示中のタブの閉じる印", ["sk_tab_close_on"]),
 ("TAB_CLOSE",     "sk_tab_close",       "#B3B300","bars", "Tabs — closing cross of the other tabs", "タブ — 他のタブの閉じる印", ["sk_tab_close"]),
 ("TAB_SIDE",      "sk_tab_side",        Y,        "bars", "Side menu — mark that opens it", "サイドメニュー — 開く印", ["sk_tab_side"]),
 ("SCROLL_GRIP",   "sk_scroll_grip",     Y,        "bars", "Scroll bar — grip", "スクロールバー — つまみ", ["sk_scroll_grip"]),
 ("SCROLL_LINE",   "sk_scroll_line",     "#646400","bars", "Scroll bar — line", "スクロールバー — 線", ["sk_scroll_line"]),
 ("COUNT_TEXT",    "sk_count_text",      "#C8C800","bars", "Floating count — text", "現在位置の表示 — 文字", ["sk_count_text"]),
 ("COUNT_GROUND",  "sk_count_ground",    K,        "bars", "Floating count — ground", "現在位置の表示 — 地色", ["sk_count_ground"]),
 ("SET_HEADING",   "sk_set_heading",     Y,        "pages", "Settings — heading", "設定 — 見出し", ["sk_set_heading"]),
 ("SET_LABEL",     "sk_set_label",       Y,        "pages", "Settings — row label", "設定 — 行の名前", ["sk_set_label"]),
 ("SET_VALUE",     "sk_set_value",       Y,        "pages", "Settings — value", "設定 — 値", ["sk_set_value"]),
 ("SET_PILL",      "sk_set_pill",        Y,        "pages", "Settings — action pill", "設定 — 操作の枠", ["sk_set_pill"]),
 ("CHIP",          "sk_chip",            Y,        "pages", "Index chip — frame and label", "目次の札 — 枠と文字", ["sk_chip"]),
 ("FLASH",         "sk_flash",           Y,        "pages", "Flash of a found item", "見つけた項目の点滅", ["sk_flash"]),
 # --- Toasts
 ("TOAST_GROUND",  "sk_toast_ground",    K,        "toasts", "Toast — ground", "トースト — 地色", ["sk_toast_ground"]),
 ("TOAST_FRAME",   "sk_toast_frame",     Y,        "toasts", "Toast — frame", "トースト — 枠", ["sk_toast_frame"]),
 ("TOAST_TEXT",    "sk_toast_text",      Y,        "toasts", "Toast — text", "トースト — 文字", ["sk_toast_text"]),
 # --- Section icons
 ("SEC_BASE",      "sk_sec_base",        Y,        "secicons", "Section icon — the base", "セクションのアイコン — 基本", ["sk_sec_base"]),
 ("SEC_CONTROLS",  "sk_sec_controls",    "#00A550","secicons", "Section icon — controls", "セクションのアイコン — 操作するもの", ["sk_sec_controls"]),
 ("SEC_WORDS",     "sk_sec_words",       "#00B0FF","secicons", "Section icon — words", "セクションのアイコン — 言葉", ["sk_sec_words"]),
 ("SEC_FRAME",     "sk_sec_frame",       "#0066FF","secicons", "Section icon — the frame", "セクションのアイコン — 枠組み", ["sk_sec_frame"]),
 ("SEC_OUT",       "sk_sec_out",         "#FF8000","secicons", "Section icon — reaching out", "セクションのアイコン — 外とのやり取り", ["sk_sec_out"]),
 ("SEC_WARN",      "sk_sec_warn",        "#FF0000","secicons", "Section icon — warning", "セクションのアイコン — 警告", ["sk_sec_warn"]),
 ("SEC_FLASH",     "sk_sec_flash",       "#FF3D7F","secicons", "Section icon — a brief flash", "セクションのアイコン — 一瞬の表示", ["sk_sec_flash"]),
 # --- Filters (black-yellow skill, “Filters”): the head over the article list
 ("FL_FIELD_FRAME","sk_fl_field_frame",  Y,        "filters", "Search field — frame", "検索欄 — 枠", []),
 ("FL_FIELD_TEXT", "sk_fl_field_text",   Y,        "filters", "Search field — text", "検索欄 — 文字", []),
 ("FL_FIELD_HINT", "sk_fl_field_hint",   "#8C8C00","filters", "Search field — hint", "検索欄 — 案内文", []),
 ("FL_COUNT_FOUND","sk_fl_count_found",  Y,        "filters", "Count — found", "件数 — 該当数", []),
 ("FL_COUNT_TOTAL","sk_fl_count_total",  "#C8C800","filters", "Count — total", "件数 — 総数", []),
 ("FL_CLEAR_ALL",  "sk_fl_clear_all",    Y,        "filters", "✕ that clears every filter", "すべての絞り込みを解除する ✕", []),
 ("FL_BASE",       "sk_fl_base",         Y,        "filters", "Base — All, sort, buttons", "基本 — すべて・並べ替え・ボタン", []),
 ("FL_BADGE_GROUND","sk_fl_badge_ground",Y,        "filters", "Badge — ground", "バッジ — 地色", []),
 ("FL_BADGE_TEXT", "sk_fl_badge_text",   K,        "filters", "Badge — number", "バッジ — 数字", []),
 ("FL_PANEL_FRAME","sk_fl_panel_frame",  "#C8C800","filters", "Fold-under — frame", "折り込み欄 — 枠", []),
 ("FL_PANEL_GROUND","sk_fl_panel_ground",K,        "filters", "Fold-under — ground", "折り込み欄 — 地色", []),
 ("FL_HELP",       "sk_fl_help",         "#C8C800","filters", "Help line", "説明の行", []),
 ("FL_DROP_MARK",  "sk_fl_drop_mark",    Y,        "filters", "Where a carried chip lands", "運んだ札の置き場所", []),
 ("FL_GREEN",      "sk_fl_green",        "#00C853","filters", "Green — unread", "緑 — 未読", []),
 ("FL_RED",        "sk_fl_red",          "#FF0000","filters", "Red", "赤", []),
 ("FL_ORANGE",     "sk_fl_orange",       "#FF8000","filters", "Orange", "橙", []),
 ("FL_BLUE",       "sk_fl_blue",         "#0066FF","filters", "Heavy blue — read", "濃い青 — 既読", []),
 ("FL_LIGHT_BLUE", "sk_fl_light_blue",   "#00B0FF","filters", "Light blue — labels", "水色 — ラベル", []),
 ("FL_ROSE",       "sk_fl_rose",         "#FF3D7F","filters", "Rose", "薔薇色", []),
 ("FL_VIOLET",     "sk_fl_violet",       "#A060FF","filters", "Violet", "紫", []),
 # --- File dialog (black-yellow skill, “File dialog”): sk/file
 ("FILE_SURROUND", "sk_file_surround",   K,        "files", "Surround — what shows of the app behind, at 70 %", "周囲 — 後ろのアプリにかかる色（70 %）", []),
 ("FILE_GROUND",   "sk_file_ground",     K,        "files", "Panel — ground", "パネル — 地色", []),
 ("FILE_FRAME",    "sk_file_frame",      Y,        "files", "Panel — frame", "パネル — 枠", []),
 ("FILE_TITLE",    "sk_file_title",      Y,        "files", "Title", "表題", []),
 ("FILE_INFO",     "sk_file_info",       "#C8C800","files", "Lines of explanation", "説明の行", []),
 ("FILE_DIVIDER",  "sk_file_divider",    "#B3B300","files", "Dividers", "区切り線", []),
 ("FILE_BOX_FRAME","sk_file_box_frame",  "#B3B300","files", "Boxes — frame", "囲み — 枠", []),
 ("FILE_TEXT",     "sk_file_text",       Y,        "files", "Names", "名前", []),
 ("FILE_FILE_TEXT","sk_file_file_text",  "#8C8C00","files", "Names — standing back", "名前 — 選べないもの", []),
 ("FILE_ICON_DIRECTORY","sk_file_icon_directory","#0066FF","files", "Icon — directory", "アイコン — ディレクトリ", []),
 ("FILE_ICON_FILE","sk_file_icon_file",  "#00B0FF","files", "Icon — opening a file", "アイコン — ファイルを開く", []),
 ("FILE_ICON_SAVE","sk_file_icon_save",  "#FF8000","files", "Icon — saving a file", "アイコン — ファイルを保存", []),
 ("FILE_ICON_NAME","sk_file_icon_name",  "#00B0FF","files", "Icon — file name", "アイコン — ファイル名", []),
 ("FILE_LABEL",    "sk_file_label",      Y,        "files", "Label of the file name and words of the help", "ファイル名の見出しと使い方の文字", []),
 ("FILE_FIELD_TEXT","sk_file_field_text",Y,        "files", "File name and search field — text", "ファイル名と検索欄 — 文字", []),
 ("FILE_FIELD_FRAME","sk_file_field_frame",Y,      "files", "File name and search field — frame", "ファイル名と検索欄 — 枠", []),
 ("FILE_ROW_LINE", "sk_file_row_line",   "#4D4D00","files", "Rows — line", "行 — 線", []),
 ("FILE_MARK",     "sk_file_mark",       Y,        "files", "Frame of a marked file", "選択したファイルの枠", []),
 ("FILE_TOOL",     "sk_file_tool",       Y,        "files", "Tools — search, order, look and hidden ones", "道具 — 検索・並び順・表示形式・隠しファイル", []),
 ("FILE_GRIP",     "sk_file_grip",       Y,        "files", "Scroll grip", "スクロールのつまみ", []),
 ("FILE_STORAGE",  "sk_file_storage",    Y,        "files", "Storage bar", "容量の棒", []),
 ("FILE_STORAGE_LOW","sk_file_storage_low","#FF0000","files", "Storage bar — nearly full", "容量の棒 — 残りわずか", []),
 ("FILE_SIGN_NAME","sk_file_sign_name",  "#FF3D7F","files", "Search — sign of “Name”", "検索 — 「名前」の印", []),
 ("FILE_TAGS",     "sk_file_tags",       "#00B0FF","files", "Search — tags", "検索 — タグ", []),
 ("FILE_SIGN_REGEX","sk_file_sign_regex","#FF8000","files", "Search — sign of “Regular expression”", "検索 — 「正規表現」の印", []),
 ("FILE_ICON_HELP","sk_file_icon_help",  "#0066FF","files", "Search — book of “How to search”", "検索 — 「使い方」の本", []),
]
ROOT = "FlymFork/src/main"
def java():
    out = ["// GENERATED by tools/sk_roles.py — do not edit by hand.",
           "package ru.yanus171.feedexfork.sk;", "", "import ru.yanus171.feedexfork.R;", "",
           "/** 白い熊: every colour role of the app. The defaults are written here and nowhere else. */",
           "public enum SkRole {"]
    for i,(rid,key,dflt,sec,en,ja,res) in enumerate(ROLES):
        ids = ", ".join("R.color."+r for r in res)
        out.append('    %s("%s", 0xFF%s, "%s", R.string.sk_role_%s, new int[]{ %s })%s' % (rid,key,dflt[1:],sec,rid.lower(),ids, "," if i<len(ROLES)-1 else ";"))
    out += ["", "    /** The preference key the colour is stored under, as \"#RRGGBB\". */", "    public final String key;",
            "    public final int def;", "    /** The section of the UI page the role is set in. */", "    public final String section;",
            "    public final int label;", "    /** The colour resources the role is laid over at run time. */", "    public final int[] resources;", "",
            "    SkRole(String key, int def, String section, int label, int[] resources) {",
            "        this.key = key; this.def = def; this.section = section; this.label = label; this.resources = resources;", "    }", "}", ""]
    open(ROOT+"/java/ru/yanus171/feedexfork/sk/SkRole.java","w").write("\n".join(out))
def colours():
    # Our own role resources: placeholders in the default values/ only — a pink or magenta surface
    # on the phone means the loader missed it. Upstream's names keep upstream's values.
    out = ['<?xml version="1.0" encoding="utf-8"?>', "<!-- GENERATED by tools/sk_roles.py — do not edit by hand.",
           "     Role colour resources. The values are placeholders: the stored roles are laid over them",
           "     at run time (sk/SkPalette). Keep this file in values/ only. -->", "<resources>"]
    for rid,key,dflt,sec,en,ja,res in ROLES:
        for r in res:
            if r.startswith("sk_"):
                ground = any(w in r for w in ("ground","window","bar_ground","status_bar","nav_bar","selection","search_bar"))
                out.append('    <color name="%s">%s</color>' % (r, "#4A0033" if ground else "#FF66CC"))
    out.append("</resources>"); out.append("")
    open(ROOT+"/res/values/sk_roles.xml","w").write("\n".join(out))
def strings():
    for d,idx in (("values",4),("values-ja",5)):
        out = ['<?xml version="1.0" encoding="utf-8"?>', "<!-- GENERATED by tools/sk_roles.py — do not edit by hand. -->", "<resources>"]
        for r in ROLES:
            out.append('    <string name="sk_role_%s">%s</string>' % (r[0].lower(), r[idx].replace("'", "\\'")))
        out.append("</resources>"); out.append("")
        open(ROOT+"/res/%s/sk_role_strings.xml" % d,"w").write("\n".join(out))
java(); colours(); strings(); print(len(ROLES), "roles")
