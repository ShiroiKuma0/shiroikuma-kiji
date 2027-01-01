# 白い熊 記事

A personal, rebranded Android RSS reader — a fork of
**[Handy News Reader](https://github.com/yanus171/Handy-News-Reader)** (itself a fork of
[Flym](https://github.com/FredJul/Flym)). It installs **side-by-side** with the official app
(`shiroikuma.kiji`), with its own icon and name, fully signed for self-install.

> **Renamed on 2026-11-01** from *白い熊 Handy RSS* (`shiroikuma.handyrss`, repo `shiroikuma-handyrss`).
> The new package id installs as a new app; move your feeds, articles and settings across with the
> Export/Import panel — backups written under the old name import unchanged.

**Latest release:** [`1.1.39+2026-12-28.12-57.g521a6849+026`](https://github.com/ShiroiKuma0/shiroikuma-kiji/releases/latest) · arm64 (universal) · Android 4.0+ · F-Droid flavor (no GMS).

## What this fork adds on top of Handy News Reader

- **Tabs for lists and articles** — every list and every article you open is a tab in one row at the
  top. Tabs, their order, their filters and the place in each text survive a restart; a tab is closed
  only by its ✕ or its menu, and switching between them never slides or leaves full screen.
- **A side bar you size yourself** — lists, groups and labels with coloured badges and counts, dragged
  wider, narrower or away. Pinch to zoom the side bar, the list and the article, each on its own.
- **Save an article as HTML or PDF** — one self-contained HTML file with its pictures, or dark A5 pages
  to the edges, without scripts or adverts, under a file name made from your own template.
- **Our own share panel** — every app as a pill you can move, rename, recolour or hide, and direct
  targets that send with one tap to a paired device or a chat, as a link, as HTML or as PDF.
- **Our own file dialog** — five looks, four orders, and a search by name, tags or regular expression
  through all directories below, for everything the app saves, opens or asks for.
- **A refresh that leaves the phone alone** — unchanged feeds are skipped, each article gets one
  automatic try, and invisible pages take turns, so the half-hourly refresh stays light.
- **Log in to a site once** — open the site from the feed editor, log in, and its articles load in full.
  The app keeps the site’s cookies, never your user name or password.
- **Long reads kept apart from the news** — a feed or a whole group can be kept out of Unread and
  All, so scanning the day’s news and marking it all read never sweeps away a magazine’s articles;
  they wait in their own feed. **Load older pages** reads a WordPress feed’s back catalogue
  (`?paged=2`, `?paged=3`, …) into the same feed once, then switches itself off.
- **Select several articles at once** — “Select” in an article’s long-press menu; then a tap picks
  or drops an article, a long-press picks the whole run up to it, and a bar marks them read or
  unread, with Undo.
- **Park a feed, hide a group** — set a feed *inactive* and it keeps its settings and articles but is
  no longer updated; set a group *hidden* and it leaves the side menu with its feeds. Both stay on the
  Feeds screen, dimmed and named, ready to be switched back. A tap on a feed there opens its settings.
- **Search and filters in one head** — a magnifier in the top bar opens the search over the titles
  with the count “found / all”, a share bar of unread and read articles, and a fold-under with
  State, Labels and Sort by, each with live counts. Filtering happens as you tap; chips can be
  pinned and reordered, and every colour and size of it is on the UI page. Each ✕ has one job: the
  one in the field empties the text, the one at the far right closes the search, “✕ All” in the
  filter row clears every filter.
- **Bot walls never saved as the article** — a Cloudflare or similar verification page is waited
  past, and if the wall holds, the article keeps the feed’s own text instead of the wall’s.
- **A cover for articles without a picture** — a per-feed switch shows the show’s or the site’s
  cover on every article that has no picture of its own, so podcast feeds keep their tiles filled.
- **Japanese** — the whole app is translated into Japanese.
- **Side-by-side install** — its own package id, content-provider authorities, launcher icon, and name,
  so it coexists with the official Handy News Reader and never collides on updates.
- **Grid & card article layout** — switch between classic list rows and an image-top card grid with
  uniform card heights; tune columns, title-line count, and image height live from one grid dialog —
  kept separately for the folded, semi-folded and unfolded screen of a foldable.
- **The list stays where you left it** — open an article from the middle of the grid with 「Show read
  articles」 off and it leaves the list on the way back; the articles above it do not move a pixel.
  Stock restores only the row, flush to the top of the screen, throwing away the part-scrolled
  offset — most of a card height with image-top cards — and gives up entirely when the article you
  read was the one at the top of the screen, leaving the page wherever the list widget lands it.
- **Fully configurable per-surface fonts** — independent font family, weight, and size for the article
  title, the in-list text, the side bar, and the reading view's body & headings — using
  bundled fonts or your own font files.
- **Black and yellow, every colour yours** — the whole app is black with pure yellow, and nothing is
  pinned: 133 colour roles — each kind of text, frame, ground, icon and switch state — are set one by
  one, each in the section of the thing it colours, with a reset per colour and for all. Every button
  is an outlined pill, every check box of the settings an outlined switch.
- **A UI page you can find your way in** — the 白い熊 記事 UI page folds into sections under a
  chip index you can drag into your own order, with a search field that finds any setting in every
  language at once, an “About this app” block, and the app language as its first section.
- **Menus you can read at a glance** — every action row of the ⋮ overflow, its submenus and the
  long-press menus (link, image, article, label) is an outlined pill with its icon inside, coloured by
  what it does: green to load or reload, blue to mark, star or label, orange to share or export,
  magenta to disable or close, and the whole row red when it deletes. Rows that open something end
  in ›, and toggles carry an outlined switch instead of a checkbox. Every colour is settable.
- **白い熊 記事 UI screen** — one consolidated screen for all fonts & colors, styled with text-wide
  underlined headings and thin section separators, reachable instantly by long-pressing the side
  bar’s settings icon or the round ⋮ button.
- **Diagnostics you switch on when you need them** — a section of the UI page with a crash record
  and a trace of the article view, each behind its own switch and off by default. What was recorded
  can be kept for a number of days, exported into a dated subdirectory, shared, or deleted behind a
  warning that lists the files; a notification with “Mark” shows while a recording runs.
- **A backup that actually holds everything** — one ZIP, `shiroikuma-kiji_<timestamp>.zip`,
  covering **nine categories**: feeds, your **articles** with their read/starred/scroll state,
  labels and filters, the **downloaded article text**, the **downloaded images**, your **installed
  font files**, and the four settings groups. Stock's own backup carries none of the last three, and
  restores font settings that point at fonts it never saved. Import restores only the categories you
  tick, and still reads every older plain-OPML backup.
- **A restore that lands complete** — importing a backup into an app that already has some of its
  feeds (a fresh install that just created them, a phone that has refreshed since) **merges** instead
  of skipping: every feed takes its own settings back — Show full article, Auto images load, text in
  list, auto-refresh, options — and its filters and articles follow, deduplicated, with read and
  starred state joined as a union that never undoes anything read on the phone. Stock skips any feed
  it already has, silently dropping its settings and every article under it.
- **Export / Import by category** — the UI screen's first section: one shared export directory (last
  export shown live) and a panel of category checkboxes behind round pill buttons. Every export is
  written to a `.part` file and renamed only once it is whole, so an interrupted backup never leaves
  a half-written archive that looks like a real one.
- **Headless automation backup** — an intent lets a companion automation app trigger the
  same export with no UI, pick the categories, choose the destination directory, and read back the
  written path and size. It reports live progress in real counts — naming the category it is on,
  the files and articles done, and the bytes written — never goes quiet for long enough to look
  dead, and can be **cancelled from outside** mid-export, cleanly and without a trace. **On by
  default**, with an optional 24-byte token you can switch on if you want callers to prove
  themselves; neither the switch nor the token ever travels inside a backup.
- **Back up the app itself, data and all** — a companion app can also ask for the whole archive
  down a file descriptor it opens, and hand it back on a wiped phone, so the app can be restored
  with its feeds, articles, images and settings rather than reinstalled empty. The caller is
  identified by the system and checked three ways — exact package name, a uid cross-check, and a
  pinned signing certificate — because it is the caller that supplies the destination. Restoring
  is only ever available through that identified channel, never over a broadcast.
- **What is on screen, word by word** — the same identified caller can ask which article is open
  and get every visible word with its exact place in screen pixels, so a sentence tapped in a
  screenshot can be marked and linked back to the article.
- **Exports that finish** — the work runs in a foreground service holding a wakelock, not inside a
  broadcast receiver, so a long backup survives the screen going off instead of being killed
  part-way with nothing written and nobody told.
- **Storage that cleans up after itself** — deleting a feed or a group now reaps the downloaded
  images and article files that went with it, and the periodic cleanup no longer waits for the phone
  to be on a charger. Upstream leaves both behind indefinitely.
- **Thunderbird-compatible feed export** — your categories and feeds go out as OPML (`feeds.opml`
  inside the backup ZIP) that imports into **Mozilla Thunderbird** as folders (Thunderbird’s own word), each with the
  individual feeds inside, readable separately.
- **Scheduled auto-backup** — periodic full backup (feeds, starred articles, filters, labels, settings)
  to a directory of your choice, on a configurable interval.
- **Quick-control toolbars** — adjust text size, title size, and body font in the reading view, or
  the whole grid layout from one dialog, on the fly; star/unstar an article with one tap from
  the always-visible ★ in the reading toolbar.
- **Paywall bypass for Mafra sites** — articles from lidovky.cz and idnes.cz load their full text past
  the pay-or-consent wall (fetched with a Googlebot user agent).
- **Cleaner full text** — the lead paragraph that news sites keep in the article header (aktualne.cz,
  lidovky.cz, …) is brought back to the top of the article, Mafra’s in-article ad boxes are dropped,
  embedded videos fit the screen width, and per-site clean-ups strip respekt.cz’s and echo24.cz’s
  ads, paywall boxes and related-article grids (keeping echo24’s photo caption and author). A page
  behind a bot wall is never saved as the article, feeds that carry their picture only in
  `media:thumbnail`, `media:content` or an image enclosure get it, and a per-feed **Request pictures
  as JPEG** switch fetches huge PNG pictures (Deník N) as small JPEGs so they download.
- **Tracks upstream** — regularly rebased onto the latest Handy News Reader development, taking
  untagged `master` bumps too rather than waiting for a release. Currently on **`1.1.39`** (untagged
  master), which brings a reading position that survives a rotation paragraph by paragraph, an
  invisible WebView that gets past bot walls, and dated automatic backups — on
  top of earlier pickups like the screen keep-on duration, feed multiselect delete and the newest jsoup.

## Install

Download the APK from the [latest release](../../releases/latest) and install it (allow installing from
unknown sources). It updates cleanly over previous 白い熊 記事 builds (stable signing key) and
coexists with the official app.

## Build

`./build-fork.sh` — the `fdroid` flavor, release build, signed with the keystore named in a
`keystore.properties` at the repository root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`;
never committed). The version is `<upstream version>+<upstream commit date>.<time>.g<hash>+<build>`. The Java/Kotlin namespace stays `ru.yanus171.feedexfork`; only the `applicationId`, provider
authorities, app label, and icon are rebranded.

## Credits & license

Based on **Handy News Reader** by [yanus171](https://github.com/yanus171/Handy-News-Reader) and **Flym**
by Frédéric Julian. Licensed under the **GNU General Public License v3** (inherited). This is an
unaffiliated personal fork.
