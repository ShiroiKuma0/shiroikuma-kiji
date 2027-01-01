# Changelog — 白い熊 記事

The releases of the 白い熊 記事 fork (until 2026-11-01: 白い熊 Handy RSS), newest first. Each section
names our changes under “白い熊 記事” and what the release newly contains from upstream under
“Upstream Handy News Reader”. Upstream keeps its own per-release notes in
`fastlane/metadata/android/en-US/changelogs/`.

Since `1.1.35+2026-10-12.09-39.g3611801b+033` the version carries the upstream commit the fork is
rebased on (date, time in UTC, `g` + hash); the build counter after the last `+` is zero-padded and
starts again at `+000` on every new upstream commit.

---

## 1.1.39+2026-12-28.12-57.g521a6849+026 — 2027-01-01

Built on the `upstream/master` commit `521a6849` (2026-12-28), upstream version `1.1.39`, as the release before it.

### 白い熊 記事

- **Tabs.** The list and every article you open stand in one row of tabs at the top, in the list and in the
  article alike. The open articles, their order and the place in each text are kept when the app is closed,
  updated or restarted, and go into the export. The “v” at the end of the row turns over and shows
  them all in as many lines as needed; the pills below have the same mark. Hold a tab for its menu, hold and move it to put it elsewhere. Back goes to the list
  and leaves the tab open; only ✕ or the menu closes it. Every tab has
  its ✕, the lists too; the tabs have the look and measures of 白い熊 書類管理, and no
  two lines cross where neighbours meet. A list’s tab carries its picture from the side bar. A sideways swipe goes to the next open article.
- **Tabs switch in place**: no slide between lists and articles, and full screen is one state for both; it stays as it is
  when the tab changes.
- **One file dialog of our own** for everything that is saved, opened or chosen: the export directory, the import of an
  export or a feed list, a font, the export of the recordings, an article saved as HTML or PDF, the tag list. It is the
  form of all sister apps: the path with its storages and the directories used last, five looks of the list, four orders,
  hidden ones, new directories. Its search finds names in the open directory and all below it, by a part of the name, by
  tags (“sumo -- 相撲 2019”) or by a regular expression, with filters by kind, code, year and tag. While the filters are open, the list gets the room of the head and the path. 書類管理 is no longer needed for saving.
  Without “All files access” Android’s own picker is asked, as before; the app asks for that access at each start until it is granted.
- **“File dialog” on the UI page**: whether the access to all files is granted, with the way there; the tag list (an Org file); 26 colours.
- **Closing an article goes back to the list it was opened from**, at the place where it was left, not to the next open article.
- **Sharing opens our own panel**, like the one of 白い熊 書類管理, not the system’s sheet: every app as a pill with its icon, in
  two columns on a wide screen. The list runs down to the frame and fades there, with the scroll bar and the count; Cancel floats over it. Hold a pill and move it to its place; the order is kept and goes into the export.
- **Direct targets in the share panel.** “Add…”, the last pill, puts one paired device of 白い熊 魔法絨毯, or a place in any other app that
  offers them, into the panel as a pill of its own: one tap sends there. Each can be edited, removed, and set to get an
  article as a link, as HTML or as PDF. A chat of 白い熊 GNU Jami comes with its picture, and gets the link itself, not a file. Apps you never share to can be hidden, and shown again under “Add…”.
- **Every pill of the share panel can be edited**: hold it, then “Edit…”. Its name, its icon (its own, one of 25 glyphs, the icon of any installed app, or any picture) and its
  colour, for the glyph alone or for the frame and the text too; “Reset” brings the original back. The edits go into the export. Any other colour is set with red, green and blue sliders, with the pill itself as the preview.
- **Our dialogs are dialogs again**: 420 dp wide and as high as their text, with the app dimmed behind them, not as large as the
  screen. This holds for the request for the access to all files, the questions, the colour and measure pickers, the language and the editors.
- **A file shared out of a mail** goes to a direct target with its own type, not with the type of the mail.
- **Several lines of tabs or pills roll up to one** while the article or the list is scrolled, and come back at its top.
- **A new tab shows unread articles only**; a switch on the UI page (Bars) turns that off. Starred and “Last read” are always whole.
- **Side bar**, dragged wider, narrower or away by its edge: lists, groups with their full
  names, labels. A tap opens a list in a new tab to the right of the shown one, or goes to the tab it is
  already open in. It replaces the drawer and the back arrow.
- **Saved articles are set tight**: line spacing 0.9 and small gaps in the HTML and the PDF; the PDF has no side
  margins and 9 pt text (12 pt before).
- **Every list tab keeps its own filters and look**: unread only, labels, sorting, search, grid and title font belong to
  the tab they were set in, and stay with it when the tab changes or the app closes.
- **“Delete articles from before today…”** in the menu of a feed or a group, whatever keep time its feeds have; it asks
  first and names the feeds, the number of articles and their keep times. Starred and open articles stay.
- **Three lines before the first line of pills open the side bar** while it is put away; nothing is left at the edge of the screen then.
  Open, it is put away by its grip as before, and the three lines are gone.
- **A scroll bar at the right edge**, a grip on a thin line like the one of the side bar, for the list and for an article;
  the grip is dragged. At the bottom right floats how far you are: “38/100” in a list, “50%” in an article,
  as bare digits without a frame, so that they do not look like a button.
- **The grip works under the edge gestures of 白い熊 自由作業盤**: it is told where the grip is and leaves that piece of the
  edge free; a sideways swipe that starts on the grip is handed back to it. Needs a 自由作業盤 that knows this.
- **The line with the progress bar, count, battery, date and clock is gone**, with its settings: the tabs stand at the
  very top. The bar shown while feeds are refreshed no longer pushes them down.
- **A new tab starts at its oldest article**; a switch on the UI page (Bars) turns that off. An open tab comes back where
  it was left, after a restart too.
- **Side bar rows are tight**, with thin lines between them; each group has a round badge with its own character and
  colour, and the numbers stand in coloured pills.
- **Two fingers change the size**, separately for the side bar, the article list and the text of an article.
  In the list text and pictures grow alike and the line holds as many cards as then fit; in an article the
  text flows anew while the pictures never get wider than the screen. Side bar and list keep their size for
  each fold state.
- **The numbers beside groups and feeds are counted in the articles themselves.** Folded groups showed old
  numbers that no clean-up ever corrected.
- **Pills with colour icons** replace the row of icons: all lines in the article, one in the list, and a
  round ⋮ with everything else. Hold a pill to rename it, change its icon or colour, remove it or add
  another; hold and move it to put it elsewhere.
- **“Open behind”** when a card is held, and a switch on the UI page (Bars) that makes it the tap. The list marks the
  articles that are open.
- **Open articles and their pictures are never deleted** by the automatic clean-up. Pictures of starred
  articles were not protected from the clean-up of leftover files; now they are.
- **The label shown when an icon is held** is black and yellow.
- **A gentler refresh.** The automatic refresh waits until the app has finished starting, runs one at a
  time and loads at most two things at once.
- “Full screen” and “Action bar” in the article’s menu no longer mark the article as unread and close it.
- **Save as HTML, Save as PDF.** Two rows in the article’s share menu save the article as shown: title,
  date, author, source, text and pictures in the app’s colours, and a link to the original — no script, no
  advert. The HTML is one file with the pictures inside, at most 1600 px wide; the PDF has A5 pages, dark to
  the edges, with the reading font. The directory and the name are chosen in the file dialog.
- **UI page → Saving articles.** The file names are made from templates, one for HTML and one for PDF, with
  fields, alternatives, optional parts and changes, a live example and a syntax help. A title gets all the
  room the 255 bytes of a name leave; characters a name cannot contain become their full-width forms.
- **“Log in to the site”.** A pill in the feed editor, and beside “Open the check”, opens the site so
  that you can log in; the page stays open until you tap “Done”. The site’s cookies then serve the
  full-text loads. Neither the user name nor the password is stored by the app.
- **One load per article.** Tapping “Show full article” again joins the load that is running instead of
  starting another beside it.
- **The message about an unfinished check** goes away once the article has loaded.
- **A light refresh.** Articles whose full text could not be loaded were queued again at every refresh,
  up to four times each, and kept an invisible page busy every half hour. Now there is one queue with one
  entry per article, and each article and each picture gets one automatic try; what fails is loaded when
  the article is opened. A lost connection does not count as a try.
- **Unchanged feeds are skipped.** The app asks the server whether a feed has changed; where the server
  does not say, a feed with the same content is not read again.
- **Invisible pages take turns**: one at a time and at most three per refresh, and the page is copied out
  once at the end instead of twice a second.
- **When a site’s browser check comes back**, background loads leave the site alone and one notice asks
  for the check. Once it is passed, up to twenty waiting articles are loaded at once, the rest later.
- **Diagnostics → Refresh record**, off by default: unchanged feeds, every article load with its site,
  duration and result, and the processor time of each refresh.
- One way of reading a feed parsed a stream that had already been read to its end; it now parses the
  text that was read.
- **respekt.cz, short news:** the menu above the text and everything below the agency's signature
  (share button, adverts, lists of other news and articles) are left out as well.
- **An article is no longer cut down to a box inside it** (Deník N’s grey boxes): when the text runs on
  around the chosen part, the whole text is taken.
- The message “Article list loading” and its circle no longer stay over an article that was opened while
  the list was still being read.
- **The buttons in the article** have colour icons and take the button colours of the UI page; the buttons
  that download pictures are pills as well.
- A picture that a server refuses no longer puts a red error strip on the article.
- **respekt.cz:** only the article remains — cover, lead, text, pictures with their captions. The site had
  renamed its page classes, so the earlier clean-up no longer worked; the section and date line, the
  authors, the audio player, the e-mail form, adverts, the subscription offer and the cards of other
  articles are left out again, now by the way the page is built instead of by class names.

### Upstream Handy News Reader 1.1.39 (`521a6849`)

Nothing new from upstream: the base is the one of `+000`.

## 1.1.39+2026-12-28.12-57.g521a6849+000 — 2026-12-29

Built on the `upstream/master` commit `521a6849` (2026-12-28), upstream version `1.1.39`.

### 白い熊 記事

- **The feed’s cover for articles without a picture.** A new switch in the feed editor, off by
  default. Podcast feeds often carry only the show’s cover (In Moscow’s Shadows has no picture on
  any of its 299 episodes), so their tiles were empty. With the switch on, the next refresh
  downloads the cover once and the list shows it wherever an article has no picture of its own,
  on the articles already loaded too. An episode that names its own picture (`itunes:image`) uses
  that one when it is loaded.
- **Articles behind a browser check (Respekt and other Cloudflare sites).** A full-text load that met
  such a check often ended in a red “WebView hard timeout”. Now the invisible page takes the article
  once its text stands still, whatever the adverts around it do; it no longer claims to be another
  browser; and it waits up to 25 seconds, instead of 10, while the check is still running.
- **“Open the check”.** When a page still does not load, the article screen says so in plain words
  instead of the red line and offers to open it. Pass the check there; the page closes by itself and
  the article loads. Further articles of the site then load without asking, for as long as the
  site’s pass holds. After a failed check, background loading leaves the site alone for five minutes.

### Upstream Handy News Reader 1.1.39 (`50464e8f` → `521a6849`)

Eleven upstream commits, 2026-12-13 to 2026-12-28. The fork is rebased onto `521a6849`, upstream’s
branch tip.

- **FB2 books:** the reader is offered for FB2 files sent as `application/octet-stream`,
  `application/x-zip-compressed` and `application/xml`.
- **FB2 headings:** a bold block that holds only a number now shows as a heading.
- **Version:** upstream’s own version literal moves to 1.1.39 (version code 376). The fork’s name
  still comes from its own version file.
- **Upstream’s developer tooling:** the `skills/` directory and the scripts `build_ai.sh`,
  `back_to_deepseek.sh` and `release.sh` belong to upstream’s own AI helpers. They are not part of
  the app.

## 1.1.37+2026-12-13.16-36.g50464e8f+015 — 2026-12-27

Built on the `upstream/master` commit `50464e8f` (2026-12-13), upstream version `1.1.37`.

### 白い熊 記事

- **The automation method `screen_state`.** 自由作業盤 asks
  which article is on screen and gets its address, title, feed and every visible word with its
  place in physical screen pixels, so that a sentence tapped in a screenshot can be ringed and
  linked. It answers within a second or with an error, and only for the page in front. Measured
  on the unfolded phone: the places sit within about a pixel of the words, a call takes 60–85 ms.

### Upstream Handy News Reader

Nothing new: the base is unchanged since `1.1.37+2026-12-13.16-36.g50464e8f+000`.

## 1.1.37+2026-12-13.16-36.g50464e8f+014 — 2026-12-27

Built on the `upstream/master` commit `50464e8f` (2026-12-13), upstream version `1.1.37`.

### 白い熊 記事

- **The feed editor’s pickers are black-yellow.** The group list, the refresh interval and the
  articles keep time open on the framed black menu panel with yellow rows, and the chosen value
  is yellow instead of white.
- **“Show full article” is on for a new feed** — added by hand, shared to the app or opened from
  a link. Feeds that already exist keep their setting.
- **“Auto images load” is on for a feed shared to the app or opened from a link**, as it already
  was for one added by hand (it came up off, so such a feed got no tile pictures).
- **The Unread ↔ All button is back in the article list's top bar** (lost in `+003` when the
  filter head took over the states). It and the head's Unread / Read chips now move together.
- **Article list pictures whose file name holds “=” are shown** (Noema: every tile was empty). The
  list asked the image register for the file under its percent-encoded `file://` form, so such a
  picture was downloaded and shown in the article but never found for the tile.
- **“Load older pages” in the feed editor** (RSS feeds). Once, on the next refresh, the feed’s older
  pages — `?paged=2`, `?paged=3`, … as WordPress sites serve them — are read into the same feed:
  2, 5, 10, 20 or 50 pages, or all of them (up to 500). An article already in the feed is not
  doubled, and the switch turns itself off afterwards. Turning it on sets the feed’s articles keep
  time to Forever.
- **Select several articles and mark them read or unread.** “Select” heads an article’s long-press
  menu. While selecting, a tap selects or deselects an article instead of opening it, and a
  long-press selects every article from the last one picked to this one. A selected article wears
  a thick accent frame and a ✓. A bar takes the top bar’s place with the count and the pills
  “Mark read”, “Mark unread” and “Select all”, and ✕; Back ends the selection too. Marking shows
  the usual snackbar with Undo.
- **“Keep out of Unread and All”**, a switch in the feed editor and in a group’s edit dialog. The
  feed’s articles — or those of every feed of the group — leave the Unread and All lists and their
  counts in the side menu, so “mark all as read” there (the ✓✓ button, “Mark all visible”) cannot
  reach them. They are read in their own feed or group, where nothing changes. Meant for long
  reads such as Noēma beside the day’s news.

### Upstream Handy News Reader

Nothing new: the base is unchanged since `1.1.37+2026-12-13.16-36.g50464e8f+000`.

## 1.1.37+2026-12-13.16-36.g50464e8f+007 — 2026-12-27

Built on the `upstream/master` commit `50464e8f` (2026-12-13), upstream version `1.1.37`.

### 白い熊 記事

- **The search line of the article list has one ✕ for each job.** The ✕ inside the field only
  empties the search text; a heavier ✕ at the far right of the line closes the search and filters
  (before, only a second tap on the top bar’s magnifier did, and nothing said so). “Clear every
  filter” left the search line: it is now a pill “✕ All” at the right of the filter row, beside
  the fold button, shown while two or more filters are on, and it leaves the search text alone.

### Upstream Handy News Reader

Nothing new: the base is unchanged since `1.1.37+2026-12-13.16-36.g50464e8f+000`.

## 1.1.37+2026-12-13.16-36.g50464e8f+006 — 2026-12-26

Built on the `upstream/master` commit `50464e8f` (2026-12-13), upstream version `1.1.37`.

### 白い熊 記事

- **A bot wall’s verification page is no longer saved as the article.** Cloudflare’s “Performing
  security verification … Waiting for … to respond” page (mobilmania.cz) passed every test: the
  hidden page loader took any page that stood still for half a second, and the wall test looked
  for its markers only in pages shorter than the loader ever returns. The loader now waits past a
  challenge page until it moves on to the article or the time runs out, and the wall test judges
  by the page’s visible text. An article already saved with the wall needs “Reload full text”.
- **echo24.cz: the author is shown on every article** — also on the free ones, whose text is not
  in the hidden full-text block; the photo caption comes along the same way.
- **The article list has the house filter look** (the black-yellow “Filters”), opened and closed by a
  magnifier in the top bar: a search field over the titles, with the count “found / all” and a ✕
  that clears every filter; a share bar of
  **Unread** and **Read** (a tap shows only those, another tap all again — it replaces the
  “Unread|All” switch); a row with what is on and the fold button with its number; and the
  fold-under with **State**, **Labels** (the “Filter by labels” dialog, now live, with counts) and
  **Sort by** (newest or oldest first). Chips are held to explain, carried to reorder or to pin.
  The UI page has a new section **Filters** with its colours and sizes, and Maintenance has
  “Reset filter order”. A chip’s count stands dimmed right after its name; in the “Unread” view,
  which has no states, the row offers the labels while nothing is on. The head remembers whether it
  was left open; the top bar’s former search, “Unread|All” and “Filter by labels” are gone from it.
- **echo24.cz: the e-shop promotion inside the text is cut out** (“Již podvanácté přináší Týdeník
  Echo … Best of Echo … objednat zde”).

### Upstream Handy News Reader

Nothing new: the base is unchanged since `1.1.37+2026-12-13.16-36.g50464e8f+000`.

## 1.1.37+2026-12-13.16-36.g50464e8f+001 — 2026-12-19

Built on the `upstream/master` commit `50464e8f` (2026-12-13), upstream version `1.1.37`.

### 白い熊 記事

- **Four crashes of the article view are fixed.** All had one cause: something that ran in the
  background — mostly the full-text load — ended after the article had been left or its data had
  been replaced, and the app then touched what was gone. Reloading an article is now skipped when
  its screen is no longer attached (“Can’t access ViewModels from detached fragment”), a redraw
  is skipped when the article’s data is missing or closed, and a link that finishes loading after
  its screen was closed is dropped. The code is upstream’s; the fork guards it.
- **Diagnostics**, a new section of the 白い熊 記事 UI page. Two recordings, each behind its own
  switch and off by default: the **crash record** (every crash with the time, the build, the
  thread and the stack trace) and the **article trace** (what the article view does; no article
  text). The files are `kiji-<kind>_<day>.txt` in the app’s own `diag` directory, at most 64 MB a
  day. “Recorded data” shows what is stored and offers keeping for a number of days, export into
  a dated subdirectory of a chosen directory, sharing, and deleting everything behind a warning
  that lists the files. While a recording is on, a notification offers “Mark” and “Turn all off”.

### Upstream Handy News Reader

Nothing new: the base is unchanged since `1.1.37+2026-12-13.16-36.g50464e8f+000`.

## 1.1.37+2026-12-13.16-36.g50464e8f+000 — 2026-12-14

Built on the `upstream/master` commit `50464e8f` (2026-12-13), upstream version `1.1.37`.

### 白い熊 記事

- **The black-yellow theme, applied to the whole app.** Every colour is now a role of its own —
  73 of them: text, frames, grounds, icons, dividers, each state of a switch — with `#FFFF00` and
  `#000000` as the only defaults, written once in `sk/SkRole.java`. Upstream’s layouts keep their
  shape and name a role colour; a run-time loader lays the stored colours over them (“the mixed
  way”, Android 11 and newer).
- **The app is black-yellow only**: upstream’s Light and Dark themes are no longer offered, and the
  “toggle theme” row of the reading menu is gone.
- **The 白い熊 記事 UI page is a page of its own**, opened as before (long-press on the drawer’s
  settings button, the entry-list menu, the settings list). From the top: a pill to the app’s
  settings, a **search field** that finds any item of the page in every language at once, a
  **chip index** of the sections (tap to jump, long-press to drag — the sections reorder), an
  **“About this app”** block (package, versions, upstream commit, installation times, licence,
  source), then sixteen **folding sections**, all folded at first. Order and fold state are kept
  and travel in the settings export.
- **“App language” is the first section**: 日本語 and English on top, then System default and the
  languages the app is mostly translated into (Deutsch, Eesti, Español, Français, Italiano,
  Русский, Українська, العربية, 简体中文), each with its flag. It sets the same value as upstream’s
  own language row.
- **Every colour is set in the section of its item** (Foundation, Text, Buttons, Dialogs, Switches
  and marks, Menus, Lists, Reading view, Bars, Settings pages, Toasts, Section icons), with
  “Default” per colour and “Reset all colours” under Maintenance. The reading-view colours moved
  here from upstream’s theme page; the seven chrome colours kept their stored values.
- **Every check box of the settings is an outlined switch** (71 rows), every button a pill — the
  buttons of stock dialogs included — and radio buttons, sliders and text fields take their roles.
- **Icons are coloured by what the row does** in the drawer and in the settings list; the four menu
  icon defaults moved to heavy green, heavy blue, light blue and rose (a colour already set is
  kept).
- **The Japanese translation follows upstream’s renamed page-scroll setting** (“ページ送りで 1 行残す”),
  and the settings export carries the new key `page_scroll_one_line_overlap`.
- **Our changes moved with upstream’s refactoring** (see below): the dialog frames, the pill rows of
  the link and picture menus, the styled toasts, the reading-toolbar entries, the horizontal-swipe
  guard, the “Request pictures as JPEG” switch and the ghost sweep now live in upstream’s new
  classes (`EntryMenuBuilder`, `ExtractRuleEditor`, `EnclosureController`, `WebEntryActions`,
  `WebViewExtended` / `WebViewScrollController`, `EntryMobilizer`, `GhostCleaner`).
- **An HTTP error page is still never saved as the article**, now after upstream’s own retry: a 401,
  a 403 or a known bot wall is first loaded again in upstream’s invisible WebView, and what the
  WebView brings back is checked — still a wall, or next to no text, fails the fetch. Every other
  answer of 400 and above fails it too, so the entry keeps the feed’s own text.
- **The articles export carries upstream’s two new reading-position columns** beside our
  `ENCLOSURE` and `CATEGORIES`.

### Upstream Handy News Reader `3611801b`..`50464e8f` (1.1.35 → 1.1.37, 47 commits)

- **The reading position is restored by a text anchor**: after a rotation the article returns to the
  same paragraph, not to the same fraction of its height. The database moves to version 46 (two new
  columns per article, also in the backup).
- **Bot walls are answered with an invisible WebView**: a full-text fetch that meets a 401, a 403 or
  a known challenge page loads the page in a headless WebView and takes its text once it stands
  still. New key `page_load_timeout_sec` (10 s by default; no settings row yet).
- **“Page scroll 90%” became “Scroll page without one line”**: a tap that turns the page keeps one
  line of the previous page, or turns a full page when the setting is off. The key is new
  (`page_scroll_one_line_overlap`) and on by default; the old setting is not carried over.
- **Automatic backups have dated names** (`HandyNewsReader_auto_<date>.backup`), and only the four
  newest are kept in the public backup directory.
- Fixed: the full text loads by itself again when an article is opened.
- Fixed: the central tap zone no longer covers links while the control panel is shown.
- Fixed: turning off the forced landscape returns to the sensor’s orientation.
- Internal: `FetcherService`, `WebEntryView` and `WebViewExtended` were split into some thirty
  smaller classes; a `FORCE_FULLTEXT` intent extra for tests; Gradle build cache and parallel
  build; the PDF viewer of the `full` flavour pinned to `3.2.0-beta.1` (we build `fdroid`).

## 1.1.35+2026-10-12.09-39.g3611801b+036 — 2026-12-14

Built on the `upstream/master` commit `3611801b` (2026-10-12), upstream version `1.1.35`.
(`+033`–`+035` were test builds; everything in them is included here.)

### 白い熊 記事

- **A feed can be set inactive.** “Edit a feed” has a new switch “Inactive”: the feed stays in the
  list with its settings and articles, but is no longer updated — not by the automatic refresh, nor
  by refreshing everything or its group. Refreshing that one feed by hand still works. The switch
  travels with the OPML and state exports.
- **The Feeds screen and the drawer show which feeds are inactive**: the row is dimmed and reads
  “*name* — inactive”.
- **A group can be hidden.** The group’s edit dialog (long press on the group in the Feeds screen,
  then the pencil) has a new switch “Hidden”: the group and its feeds leave the side menu, but stay
  in the Feeds screen — dimmed, “*name* — hidden” — keep their articles and go on being updated.
- **A tap on a feed in the Feeds screen opens its edit screen.** Until now a tap did nothing (or, on
  a feed outside every group, selected it), and editing needed a long press and the pencil. While a
  selection is being made, a tap still adds the feed to it.
- **Japanese translation.** The whole app is translated into Japanese, upstream’s texts included.
  The four texts that were written straight into a menu and the settings (“Language”, “Convert XML
  symbols before parsing”, the two search arrows) are translatable now; “Previuos” is spelled right.
- **The version names its upstream commit.** `1.1.35+2026-10-12.09-39.g3611801b+033` instead of
  `1.1.35+033`: upstream’s `1.1.35` stands still for months, the pin says which commit of it the
  build contains. The version code is now a plain running number (`3720033`, one higher with every
  build). No change in the app itself.

### Upstream Handy News Reader

Nothing new: the base is unchanged since `1.1.35+001`.

## 1.1.35+032 — 2026-11-19

Built on upstream **`1.1.35`** (versionCode 372), the untagged `upstream/master` tip `3611801b`.
(`1.1.35+016`–`+031` were test builds; everything in them is included here.)

### 白い熊 記事

#### Menus

- **Every menu in the black-yellow pill look.** Each action row of the toolbar ⋮ overflow, its
  submenus and the app’s own menus — the link and image menus in the reading view, the article
  long-press menu, the label menu and the OPML import question — is an outlined pill spanning the
  menu, with its icon inside at the left. A row that opens something (a submenu, a dialog, a screen)
  ends in ›. Delete rows are red throughout. Checkable rows stay plain and carry the outlined switch
  instead of a checkbox. Groups are split by a clear inset line, and the menu panel has a thin yellow
  frame.
- **Icons coloured by what the row does**, each a settable colour under the chrome colours: load,
  reload and refresh green; mark, star and labels blue; share, copy and export orange; disable,
  cancel and close magenta; delete red. Rows that had no icon (show log, filter by labels, reload all
  texts, unstar, send report, …) got one.
- The icon is no longer drawn twice (the upstream icon in the title is switched off), and a large
  bitmap icon can no longer push the label out of its row.

#### Feeds and pictures

- **Pictures from `media:thumbnail`, `media:content` and image enclosures.** The feed parser strips
  namespace prefixes, so these were never recognised and feeds that carry their picture only there
  (MMA Weekly, Respekt) got no image or thumbnail. The feed’s picture is used only when the item’s
  text has none, so it never appears twice.
- **New per-feed switch “Request pictures as JPEG”** (Edit feed). Image servers that take the format
  in the address (`fm=png`) are asked for JPEG instead — Deník N’s 3 MB PNG pictures were above the
  download limit, so its articles had no thumbnail.
- **A bot wall’s error page is never saved.** When a site answers with an HTTP error (DataDome’s
  “Please enable JS” page on mmaweekly.com), the full-text download and the image download fail
  instead of storing that page as the article or as an image; the article keeps the feed’s own text.

#### Article text

- **echo24.cz:** the related-article card and the e-shop banner are removed, and the photo caption
  (often a pull quote) and the author line, which sat outside the extracted text, are brought in.
- **respekt.cz:** the ad slots, the subscription box, the “Mohlo by vás zajímat” and section grids
  with their “Načíst další články” button, the “Chcete nás vidět v Google nahoře?” box and the
  print-only second copy of every picture are removed.
- **rlsbb.to:** the theme’s “P2P” badge no longer becomes the article’s main image.
- **The page’s main picture is not added twice** when the article already shows it under a slightly
  different address (another size query, `&amp;` escaping, or no scheme).

Articles whose full text was downloaded earlier pick these up with “Reload full text”.

---

## 1.1.35+015 — 2026-11-12

Built on upstream **`1.1.35`** (versionCode 372), the untagged `upstream/master` tip `3611801b`.
(`1.1.35+013` and `+014` were test builds; everything in them is included here.)

### 白い熊 記事

#### Article text

- **The lead paragraph is no longer lost.** News sites such as aktualne.cz and lidovky.cz put the
  article’s lead (perex) in the header, beside the body that the full text is taken from, so the
  article started at its second paragraph. The page’s own description is now matched against the
  header, and when it is found there the lead is placed at the top of the article. Nothing is added
  when the page has no matching paragraph.
- **Mafra’s in-article ad boxes are removed.** idnes.cz, lidovky.cz and expres.cz insert promos such
  as the “Rodinné auto” contest box into the article text in an ad slot with no class to hide; every
  such slot is now dropped from the full text.
- **Embedded videos fit the screen.** A video in an article was drawn at its poster’s native size
  (about 1920 px wide) and ran off the screen; it now takes the screen width with proportional height.

Articles whose full text was downloaded earlier pick these up with “Reload full text”.

---

## 1.1.35+012 — 2026-11-11

Built on upstream **`1.1.35`** (versionCode 372), the untagged `upstream/master` tip `3611801b`.
(`1.1.35+010` was an interrupted build and `+011` an unreleased test build; everything is included here.)

### 白い熊 記事

#### Article text

- **Remove headings and paragraphs by their opening words.** New setting under Settings → Advanced →
  Content extract rules, right below “Remove text”: one phrase per line, and every heading or
  paragraph whose text starts with one of them is left out of the article, whatever the case. It
  catches promos that have no class to remove — aktualne.cz’s editor-typed “Mohlo by vás také
  zajímat: …” heading goes together with its link. Like the other rules it applies when the full
  text is downloaded, and it travels in backups.
- **End-of-article actions are outlined pills.** “Get full text”, “Show original text”, “Reload full
  text” and “Go back” were white text on a coloured slab; they are now thin outlined pills in the
  article’s text colour.

#### Settings

- **Every Settings page in the look of the 白い熊 記事 UI page.** Section headings are bold and
  underlined, rows sit at the same indent with minimal padding and compact checkboxes, and rows that
  open another page are outlined pills with a ›, as wide as their label. The main list of sections
  is unchanged.
- **Black-and-yellow entry dialogs.** The text-entry and choice dialogs have the black box with a
  rounded yellow frame, the text field its own yellow-framed box with a yellow cursor, and OK /
  Cancel are pills — OK thick and bold, Cancel thin. The pill buttons apply to the app’s other
  black-and-yellow dialogs too.
- **Pills hug their label.** The Export / Import pill on the UI page is now only as wide as its
  label, following the shared theme rule.

---

## 1.1.35+009 — 2026-11-08

Built on upstream **`1.1.35`** (versionCode 372), the untagged `upstream/master` tip `3611801b`.
(`1.1.35+008` was an unreleased test build; everything in it is included here.)

### 白い熊 記事

#### Fixes & behavior

- **Feeds refresh in the background again.** Since the rename to `shiroikuma.kiji`, every scheduled
  refresh failed: on Android 12 an app may not start a foreground service from the background unless
  it is exempt from battery optimisation, and the new package was not. Feeds then updated only while
  the app was open. When Android refuses, the scheduled job now runs the refresh itself — the way the
  auto-backup and delete-old jobs already work — so background refresh no longer depends on the
  battery exemption. (With the exemption, the refresh still runs as a service with its notification.)
- **Undo snackbars are visible again.** “Marked as read”, “Removed from favourites” and the message
  bar appeared under the bottom status lines (“Updating feeds …”) and the page-down tap zone, so they
  were hidden and a tap on “Undo” turned the page instead. They now sit just above that strip, in
  whichever pane they belong to.

#### UI & theming

- **Pressable rows are outlined pills** on the 白い熊 記事 UI screen, following the shared
  black-and-yellow rule for settings pages: a row that does something when tapped is a full-width
  outlined pill with its explanation beneath, and a › when it opens something. **Export / Import** is
  the section’s main action: a thick frame and a bold label. Only the pill reacts to a tap. The token
  row’s **Regenerate** button gets the thin frame of a secondary action. Rows with their own value or
  control (fonts, weights, sizes, intervals, checkboxes) are unchanged.

---

## 1.1.35+007 — 2026-11-01

Built on upstream **`1.1.35`** (versionCode 372), the untagged `upstream/master` tip `3611801b`.

### 白い熊 記事

#### Renamed: 白い熊 Handy RSS → 白い熊 記事

- **New name and package.** The app is now **白い熊 記事**, package `shiroikuma.kiji`, and the repository
  is `ShiroiKuma0/shiroikuma-kiji`. Because the package id changed, it installs as a new app beside
  the old `shiroikuma.handyrss` rather than over it.
- **Moving your data across.** Export from the old app, then import into the new one with the
  Export/Import panel. Backups named `shiroikuma-handyrss_…` are still found by “import newest”, and
  nothing in them is tied to the old package. New exports are named `shiroikuma-kiji_…`.
- **Automation.** The 保存復元 actions are now `shiroikuma.kiji.action.EXPORT_STATE`,
  `LIST_CATEGORIES` and `CANCEL_EXPORT`, and the data door is `shiroikuma.kiji.automation`. A caller
  that addressed the old package has to be pointed at `shiroikuma.kiji`.
- **Stale crash reports no longer travel in backups.**

#### Black-and-yellow everywhere

- **Wait strips** (Exporting to file, Importing, Download image, the feed-search “Loading…”) were a
  grey Android slab with grey text. They are now the app’s black box with a yellow border and yellow
  text.
- **Undo snackbars** (marked as read / unread, removed from favourites) and the plain message bar
  were grey with white text. They are now black rounded boxes with a yellow border, yellow text and a
  yellow “Undo”.
- **The “+N” page-count toast** in the reading view now matches every other toast.

---

## 1.1.35+003 — 2026-11-01

Built on upstream **`1.1.35`** (versionCode 372), the untagged `upstream/master` tip `3611801b`.

### 白い熊 記事

#### Fixes & behavior

- **Memory leak in the reading view fixed.** Each article page subscribed to app-wide link-status
  updates and unsubscribed only when it was swiped out of the pager. The pages still open when you
  left an article never unsubscribed, so every article screen you closed stayed in memory with its
  web view. After a night of reading the app held 41 screens, 114 web views and 728 MB. Every page
  left in the pager is now destroyed when the article screen closes. Measured on the phone: ten
  open-and-close rounds leave 3 screens, 2 web views and about 156 MB, where each round used to add
  one screen and one web view for good.

---

## 1.1.35+002 — 2026-10-31

Built on upstream **`1.1.35`** (versionCode 372), the untagged `upstream/master` tip `3611801b`.

### 白い熊 記事

#### Fixes & behavior

- **Memory leak on fold and unfold fixed.** The article list’s status bar subscribed to the app-wide
  refresh-status updates and never unsubscribed. It held on to the list’s views, so every time the
  main screen was rebuilt the old one stayed in memory for good. On the Mate XT every fold or unfold
  rebuilds the screen, so after 47 days of uptime the app was holding 69 copies of it and 1.1 GB of
  memory while idle. The status bar now unsubscribes when its view is destroyed. Measured on the
  phone: after 20 forced rebuilds the app holds 3 screens instead of one more per rebuild, and about
  87 MB.

---

## 1.1.35+001 — 2026-10-31

Built on upstream **`1.1.35`** (versionCode 372) — the untagged `upstream/master` tip `3611801b`
(2026-10-12). Upstream moved from `1.1.6` to `1.1.35` on master without tagging a release; per this
fork's rule of always following the latest untagged version, the base is adopted and the build counter
starts again at `+001`. All fork features carry over unchanged.

### Upstream Handy News Reader 8ed995eb..3611801b (1.1.6 → 1.1.35)

- **One shared HTTP connection for all feeds** (new Advanced setting, on by default) — a bounded
  connection pool replaces a new client per request, which leaked sockets and could crash long refresh
  cycles on EMUI.
- **Refreshes no longer stall** — each feed's fetch is capped at 30 seconds instead of a whole refresh
  pass waiting silently on one stuck feed; fewer screen updates while many feeds refresh; the long-
  operation wakelock is renewed during long refreshes and a hit traffic limit is reported in a
  notification.
- **Steadier read state and unread counts** — a swipe to unread survives list refreshes, and the
  per-feed unread counts are recounted from the database without racing an in-flight swipe.
- **Article view** — images load properly when an article opens; an open article reloads when its
  content changed underneath it; the first article opened is now marked read.
- **Draw around the camera cutout** (new Advanced setting).
- **Article-list search** moved into its own class, and the action bar turns a search colour while you
  search.
- **“Send report to developer”** in the ⋮ menu (emails upstream's developer a report file, including
  the feeds that failed to update); crash reports carry the stacktrace in the mail body.
- **Crash fixes** — 「Couldn't read row from CursorWindow」 during auto-refresh, the full-text download
  on a broken cursor, notifications on Android 8 (EMUI), a missing search box, and links no app can
  open; errors while downloading images no longer stop the download.
- The feed-filter edit dialog scrolls; the landscape control panel has a reload button; brightness
  gestures change brightness exponentially.

### 白い熊 記事

- The Mafra paywall bypass (Googlebot user agent for lidovky.cz, idnes.cz, expres.cz and
  antiyoutuber.cz) now rides on upstream's shared HTTP connection.
- The black window and navigation-bar background sits beside upstream's cutout handling; crash
  messages keep the fork's styled toast.

---

## 1.1.6+014 — 2026-10-31

Built on upstream **`v1.1.6`** (versionCode 341) — same upstream base as `1.1.6+012`, so everything
here is fork work. (`1.1.6+013` was a test build of the grid dialog alone and is not released.)

### 白い熊 記事

#### One grid-layout dialog, with a layout per fold state

The three grid icons in the article-list top bar — columns, title lines, image height — are now
**one grid icon** opening **one dialog with all three sliders**: articles per row (1–8), title lines
(1–12) and image height (40–400 dp). Every slider applies to the grid live while you drag it.

The layout is kept **separately for each fold state** of a foldable — **folded**, **semi-folded** and
**unfolded** — so each screen can have its own number of columns and card size. The dialog's title
names the state being edited (「Grid layout — semi-folded」). The state is read from the aspect ratio
of the physical panel (Huawei Mate XT: about 2.2 : 1 folded, 1.1 : 1 semi-folded, 1.4 : 1 unfolded),
which does not change with the orientation; an ordinary phone counts as folded, a tablet as unfolded.
Folding or unfolding the phone, or coming back to the list in a different state, switches the grid to
that state's layout.

A state never adjusted uses the previous single layout, so nothing changes until you tune it. The
three typed-number fields for these values in Settings → Article list are gone — the dialog is the one
place to set them. The title-font picker stays its own icon, one font for all states.

#### Mark all as read always clears the list

With 「Show read articles」 off, the mark-all-read button (bottom right) sometimes left every card on
screen; only after going back did the drawer's unread count drop, and only reopening the group showed
it empty. The articles *were* marked read — but the app's content provider suppresses its change
notifications globally while any background job is running (the scheduled auto-refresh, the full-text
download, the silent mark-as-read on scroll), so a tap during one of them never told the list to
reload. The drawer count followed only because it uses a separate flag.

The mark — and its Undo — now notify the article list directly, so the list empties (or refills) at
once whatever is running in the background.

---

## 1.1.6+012 — 2026-10-17

Built on upstream **`v1.1.6`** (versionCode 341) — same upstream base as `1.1.6+011`, so everything
here is fork work.

### 白い熊 記事

#### A horizontal swipe in the reading view changes the article at once

Swiping left or right on an article whose content was **wider than the screen** — a wide table, an
image or embed with a fixed width — first panned the article sideways, exposing up to about one and a
half screens of empty space on the right, and only then jumped to the next article.

The reading view is a `ViewPager` with one `WebView` per article, and the pager hands a horizontal
drag to any child that can still scroll horizontally before it pages itself. Our article `WebView`
(`WebViewExtended`) now reports that it **cannot scroll horizontally**, so the swipe goes straight to
the pager, and any horizontal offset the page picks up anyway (a fling, a layout change) is snapped
back to the left edge.

Trade-off: content wider than the screen can no longer be panned sideways; its overflow is clipped.

---

## 1.1.6+011 — 2026-10-03

Built on upstream **`v1.1.6`** (versionCode 341) — same upstream base as `1.1.6+010`, so everything
here is fork work.

### 白い熊 記事

#### The grid's top row no longer slides off the screen on Back

`1.1.6+010` fixed the list jumping elsewhere on return, but left one case wrong. Scroll so that the
article you are about to read sits in the **top row** of the grid, open one that is **not the first
card of that row**, press Back — and that row came back lifted just above the top edge of the screen,
so you had to scroll down a little to see where you were.

The page was being put back **twice**:

- **The list widget already restores it.** Swapping in the shortened cursor fires the adapter's
  change observer, and `AbsListView` remembers its first position together with that row's pixel
  top. On the next layout, `handleDataChanged()` replaces the selection we had just asked for with
  that remembered position and offset. When the article you read sits after the first card of its
  row, the first card keeps its position — so this alone puts the page back exactly.
- **Then the fork applied the offset again.** `1.1.6+010` followed `setSelection()` with a posted
  `scrollListBy(-offset)`, assuming the row had been snapped flush to the top. It had not, so the
  page moved a second time by however much of the top row was hidden above the screen — usually
  most of a card, which is why the row ended up just out of sight.

Now the offset is a **correction, not a blind scroll**. Once the layout has run, the restore measures
where the anchor card actually is and scrolls only by the difference — nothing at all when the list
already got it right. If the anchor ended up off screen, it is selected and measured once more.

The scroll listener also records the **pixel top of every visible card**, not just the top row's. If
the article you read was the first card of its row, the next card takes its place and goes back to
that card's own old height instead of being pushed flush to the top of the screen.

---

## 1.1.6+010 — 2026-09-29

Built on upstream **`v1.1.6`** (versionCode 341) — same upstream base as `1.1.6+008`, so everything
here is fork work.

### 白い熊 記事

#### The article list keeps its place when a read article drops out

Opening an article from the middle of the grid and pressing Back moved the page. With 「Show read
articles」 off the article leaves the cursor on the way back, and the list returned somewhere other
than where it had been — which makes it hard to find where you had got to.

The anchoring machinery was already in `EntriesListFragment`, and it had three faults:

- **The saved offset was never read.** `onScroll` records both the id of the row at the top of the
  screen and that row's pixel offset, but the restore called `setSelection()`, which snaps the row
  flush to the top of the viewport. With the grid's image-top cards that throws the page by most of
  a card height on every single return.
- **Reading the top row gave up entirely.** When the article you opened was the one at the top of
  the screen, it is gone from the shortened cursor, the id lookup returned `-1`, and the restore did
  nothing at all — leaving the list widget's own bookkeeping to put the page wherever it liked.
- **A stale anchor at the top of the list.** The save was guarded by `firstVisibleItem > 0`, so
  sitting at the very top left the anchor holding an id from earlier in the session, and returning
  from the first article restored to that old row.

Now the visible ids are recorded top row first, and the anchor is saved at position 0 as well. The
restore walks that row of ids until one survives the cursor change — the first is the old anchor and
carries its pixel offset, a fallback sat lower down the screen and goes flush to the top.
**The articles above the one that vanished do not move.** The ones below it close up by one card,
which is simply what removing an item from a grid means.

#### Why this does not use `setSelectionFromTop`

Worth recording, because it is the obvious call and it is a trap here. `fragment_entry_list.xml`
declares a **`GridView`**, and row layout is that same `GridView` with `setNumColumns(1)` — so both
layout modes are a GridView, never a ListView. `GridView` does not override `setSelectionFromTop`,
so it falls through to `AbsListView`'s, which in touch mode records only `mResurrectToPosition` and
leaves `mSelectedPosition` at `INVALID_POSITION`. `GridView.layoutChildren` then hands that straight
to `fillSpecific()`:

- with 4 columns, `-1 - (-1 % 4)` resolves to row **0** — the list jumps to the top of the feed;
- with 1 column it resolves to **-1** — `getView(-1)` throws `IllegalStateException: couldn't move
  cursor to position -1`, and the app crashes on Back.

So the position is set with `setSelection()`, the primitive `GridView` actually implements, and the
pixel offset follows with `scrollListBy`, posted — `setSelection()` only *requests* the layout that
the offset depends on.

---

## 1.1.6+008 — 2026-09-11

Built on upstream **`v1.1.6`** (versionCode 341) — same upstream base as `1.1.6+007`, so everything
here is fork work.

A restore onto a new phone came up with feeds that refreshed but showed **no thumbnails**, and every
feed's own settings — 「Show full article」, 「Auto images load」 — sitting at their zero default.
This release fixes the two causes, both in the OPML export/import.

### 白い熊 記事

#### Why a restored feed lost its settings — and its articles
- The backup ZIP holds two OPML documents: `feeds.opml` (Thunderbird-native — URL, title, group,
  nothing more) and `articles.backup` (the same feeds **with** their settings, filters and entries),
  written in that order. Import replays the archive in file order, so `feeds.opml` created every
  feed with every flag explicitly **off**, and `articles.backup` then found each feed already present
  and **skipped it wholesale** — settings, filters and entries alike. After `feeds.opml`, the whole
  `articles.backup` was a no-op. That is stock Handy News Reader's importer behaviour; the fork's
  two-document archive was what made it bite on every restore.
- A feed whose edit form was never saved keeps 「Auto images load」 as NULL, which every runtime read
  treats as **on** — but the backup wrote that NULL out as `false`.

#### Export: the settings ride on both documents
- The per-feed settings (retrieve full text, show text in list, auto-refresh, image auto-load,
  options, fetch mode) are now written into **`feeds.opml` as well**, so even a Feeds-only restore
  carries them. Thunderbird ignores attributes it does not know; the file imports there exactly as
  before.
- A NULL 「Auto images load」 is written as `true` — the file now says what the app does.
- Last-update stamps and priority stay in `articles.backup` only.

#### Import: merge into what is already there
- A feed that already exists is **merged, not skipped**: the settings the outline states are
  applied by update, and its filters and entries go in. Absent attributes leave the column alone,
  so an attribute-less OPML (Thunderbird's own export, an older `feeds.opml`) never zeroes a
  setting. Priority is deliberately left out of the merge — the provider's feed update reshuffles
  the whole list on it.
- **Filters** are deduplicated by text + scope, **entries** by link, **labels** by name, so a
  re-import never doubles anything.
- An entry the phone has already fetched keeps its content and gains the backup's **read / starred /
  scroll / zoom / saved full text** as a **union** — nothing read or starred on the phone since is
  undone by an older file.
- On a fresh insert an absent flag is left NULL — the app's own default, which for 「Auto images
  load」 means on — instead of being forced off.
- Label-to-article rows whose article never made it in are no longer inserted with an empty
  article reference.

#### Restoring an existing backup
- A ZIP taken **before** this release restores every feed whose settings had been saved explicitly
  (their flags were written as `true`), plus the articles and filters that were being dropped; only
  feeds whose 「Auto images load」 had never been saved still need that box ticked by hand. A fresh
  export from `1.1.6+008` carries everything.

---

## 1.1.6+007 — 2026-09-05

Built on upstream **`v1.1.6`** (versionCode 341) — same upstream base as `1.1.6+006`, so everything
here is fork work.

A small, sharp follow-up to the `1.1.6+006` automation release.

### 白い熊 記事

#### A failed backup row now offers the repair — but only when the repair works
- When a backup is triggered while this app is cold, Android can refuse the foreground-service start
  outright. That failure was already caught and reported rather than crashing; what is new is that
  it now reports **which kind** of refusal it was, using a key the backup app matches to put a
  「電池最適化を除外」 button directly on the failed row — the same treatment a missing All-Files-Access
  grant already gets.
- **The key is emitted only when the button can actually fix the fault**: the refusal must be the
  platform's foreground-start refusal *and* this app must not already hold the battery-optimisation
  exemption. If the exemption is already granted and the start was still refused, the cause is
  something the button cannot touch — on this phone most likely アプリ起動管理 set to 自動管理, which
  no app can change for itself. Every other start failure keeps a descriptive line and earns no
  button.
- The reasoning is worth stating because the tempting implementation is the wrong one: a blanket
  key on any start failure produces a button that appears often and repairs nothing, pressed by the
  one person who cannot route around the fault.
- The battery-optimisation notification this app already raised is unchanged and still shown — it is
  the part that actually gets the exemption granted.

---

## 1.1.6+006 — 2026-09-04

Built on upstream **`v1.1.6`** (versionCode 341) — the same upstream base as `1.1.6+003`, so
everything here is fork work.

The 保存復元 backup contract moved to **v2**. The case it now has to serve is 応用管理 restoring apps
**and their data** onto a wiped phone, where nothing has been configured and nobody has pasted
anything — so the gate that used to depend on a pasted secret had to stop depending on one, and the
app gained a second door that hands its whole archive to a caller the system can identify.

### 白い熊 記事

#### The gate opens by default
- **Automation export is now ON out of the box**, and the authorization token became an **opt-in**
  under a new 「Use authorization token?」 switch. There is nothing to turn on and nothing to paste
  for this app to answer the backup batch. The master switch stays, because it is the only way to
  close this app off — a feature that can be turned on but never off is one you cannot retreat from.
- **A token sent to an app that is not asking for one is ignored, never refused.** Tokens outlive
  the settings they were pasted for, and refusing them would turn "the switch was turned off" into
  "half the batch mysteriously fails".
- **The token row is hidden unless the token is actually being asked for** — a 48-character secret
  sitting under an off switch only invites pasting it somewhere it will do nothing.
- Both checks now live in **one function** rather than being written out at each entry point, so
  "automation disabled" and "bad token" cannot drift apart — they are different faults with
  different fixes and are reported separately.
- The new preference joins the other two in the export-exclusion list, so it can never ride inside
  a backup.

#### Back up the app itself, data and all
- **A new data door** lets a companion app ask for the complete archive and hand it back on a wiped
  phone, so the app can be restored with its feeds, articles, downloaded text, images and settings
  rather than reinstalled empty.
- **The caller is identified by the system and checked three ways** — exact package name, a uid
  cross-check the kernel answers, and a pinned signing certificate. Not a name prefix: package names
  are not a namespace anyone owns, and since the caller supplies the destination, a prefix check
  would have been weaker than the token it replaces.
- **The archive travels down a file descriptor the caller opens** — not a path and not a URI. The
  caller stages its backup in a temporary directory it renames on commit, and encrypts and checksums
  each file it knows about, so a file this app dropped in itself would end up in plaintext and
  unverified inside an otherwise protected backup. A descriptor is also a capability that expires
  when it is closed.
- **Restoring exists only on that identified channel** and deliberately has no broadcast form: an
  import overwrites the app's data, and the broadcast half of the contract is open by design.
- Both directions run in a foreground service under a wakelock, report the same real-count progress
  as the existing export, and can be cancelled.

#### Fixes found while building it
- **Replies to the app that actually drives the backup batch were being discarded.** The manifest's
  package-visibility list named only the restore app, so `setPackage()` on the reply silently failed
  on Android 11+ — the export ran, wrote correctly, and was never heard of. Both callers are now
  named, which also matters for the identity check: the calls that read a caller's certificate are
  visibility-filtered too, so an invisible caller failed as "signature unreadable" rather than
  merely losing its reply.
- **A restore could report success over settings that were never written to disk.** The restoring
  app force-stops this one the instant it reports success — correctly, since a live process would
  write its cached preferences back out and undo the import — but that stop is a kill, and the
  preference write was asynchronous. The import now flushes synchronously before answering. This was
  invisible in testing, because a hand-run import is followed by a normal shutdown that flushes it.
- **A refused service start no longer leaks the caller's open file.** Several things can fail in the
  window between accepting a job and the worker thread owning the descriptor — a background
  foreground-service start can be refused outright on Android 12+, the wakelock can throw, the
  thread can fail to start — and any of them would have held the caller's file open and left it
  waiting. One guard now covers the whole window and answers with a real reason.
- **A refused start also raises the one repair the user can actually perform**, as a notification
  offering the battery-optimisation exemption, without blocking the reply.
- **Progress and replies from the data door carry the correlation id under both names** the family's
  callers read, so neither side needs a special case.

#### Notes for other forks on this contract
- **A large import spools to disk rather than into a byte array.** Reading the whole archive before
  touching anything is the right rule — a partial read would otherwise import half an archive — but
  this app's backup carries its article corpus and roughly 3,700 images, so the bound has to be disk
  rather than memory.
- **The data service declares `dataSync`, not `specialUse`.** The latter is an API 34 value that the
  resource compiler rejects outright below that, which is a build failure rather than a preference.

---

## 1.1.6+003 — 2026-08-17

Built on upstream **`v1.1.6`** (versionCode 341). The first release in which the fork sits on a real
upstream tag again since the master-tip refreshes — `v1.1.6` is also upstream's `master` tip.

### Upstream Handy News Reader 9c1c6dd4..8ed995eb (v1.1.6)
- **Screen keep-on duration** — a new setting that holds the display awake for a chosen interval while reading.
- **Full-width images now only in books** (FB2/EPUB) rather than in every article.
- **A wakelock over long operations** — refresh, import, delete-old and full-text loads no longer stall when the CPU dozes.
- **FB2 footnote extraction fixed.**
- 45 translation updates across ~20 locales.

### 白い熊 記事
- **Build numbers are zero-padded to three digits** (`1.1.6+003`), so APKs and release tags sort in
  build order instead of `+10` landing before `+3`. Previously published unpadded tags are left as they are.
- **`gradlew` executable bit restored** — upstream shipped it non-executable as fallout of a repo-wide
  line-ending round-trip, which broke the build outright.
- **Duplicate `WAKE_LOCK` permission removed** — upstream's new declaration for its wakelock landed
  beside the fork's existing one for the export service; one declaration now serves both.
- **Ghost-sweep call site retargeted** to upstream's extracted `LongOper` class, which moved the
  refresh-cancel API off `FetcherService`.
- **The Chinese app label stayed rebranded** — upstream added a localized `app_name` of "Handy News
  Reader", which would have relabelled the app on a Chinese-locale device; it now reads 白い熊 Handy RSS
  like every other locale.
- **Reading-view fonts survived upstream's CSS refactor** — the configurable body and heading
  family/size/weight rules were carried onto upstream's reworked stylesheet builder.

---

## Everything this fork adds on top of stock Handy News Reader

The full standing feature set, carried by every release above.

### Identity & packaging
- Installs **side-by-side** with the official app: own `applicationId` (`shiroikuma.handyrss`), own
  content-provider authorities and custom permission, own launcher icon and app label (白い熊 Handy RSS).
- Black/yellow line-art launcher icon at all six densities.
- Self-signed with a stable key, so builds update cleanly over one another.
- `fdroid` flavor (no GMS), correct for a microG device.
- De-branded About screen and issue form; product name purged across all locales.

### Article list & grid
- **Grid article layout** — image-top cards as an alternative to classic list rows.
- **Configurable list layout** — row/grid toggle, columns per row, title line count, and grid image height.
- **Uniform card height** in grid mode, so a taller card is never painted over by the next row.
- **Quick-control top bar** — live sliders for columns, title lines and image height, plus an
  article-title font picker, each row previewing its own typeface.

### Fonts
- **Per-surface fonts** — independent family, weight and size for the article title, the in-list
  article text, and the feed/category drawer.
- **Reading-view body font** — family (via CSS `@font-face`), size and weight, resolved independently
  of the app-wide font.
- **Reading-view heading font** — its own family/weight/size, with h2 tracking 2 pt below h1 to keep
  the hierarchy; falls back to inheriting the body font when unset.
- Fonts may come from the bundled assets or from your own font files on storage.
- Live size-slider previews and a named weight dropdown instead of cryptic numeric fields.

### Theme & chrome
- **Black/yellow chrome across every surface** — window, toolbar, drawer, overflow and popup menus,
  settings screens, dialogs, action icons, FAB, feed-list rows and the label list.
- **Customizable chrome colors** — foreground and background pickers driving toolbars, icons, drawer,
  FAB and dialog text.
- **Content-color pickers** — article background, quote background and rule, subtitle and its border.
- Every toast styled to match the theme.
- All 52 hard-tinted action-icon vectors retinted.

### The 白い熊 Handy RSS UI screen
- One consolidated screen for all fonts and colors, styled with text-wide underlined headings, thin
  section hairlines and a strict indentation ladder.
- **Three entry points** — long-press the drawer settings icon, the top-left home icon, or the article
  list's top-right ⋮.

### Backup, export & import
- **One ZIP holding nine categories** — feeds, articles with their read/starred/scroll state, labels
  and filters, downloaded article text, downloaded images, installed font files, and the settings groups.
  Stock's own backup carries none of the last three, and restores font settings pointing at fonts it
  never saved.
- **Export/Import by category** — a shared export folder with a live "last export" line, and category
  checkboxes behind round pill buttons.
- **Crash-safe writes** — every export goes to a `.part` file and is renamed only once whole, so an
  interrupted backup never leaves a half-written archive that looks real.
- **Thunderbird-native feed OPML** — categories and feeds import into Mozilla Thunderbird as folders
  with individually readable feeds inside.
- **Scheduled auto-backup** to a folder of your choice, on a configurable interval.
- Import still reads every older plain-OPML backup, and can no longer be used to plant a foreign
  automation token or export directory.

### Headless automation
- A **token-gated intent** lets a companion automation app trigger the same export with no UI, choose
  categories and destination, and read back the written path and size.
- **Live progress in real counts** — names the category in progress, files and articles done, and bytes
  written, with a heartbeat so a long silent phase never looks dead.
- **Cancellable from outside**, mid-export, cleanly.
- Off by default, behind a 24-byte random token that never travels inside a backup.
- The export runs in a **foreground service holding a wakelock**, so it survives the screen going off
  instead of being killed part-way with nothing written and nobody told.

### Storage hygiene
- Deleting a feed or a group **reaps the downloaded images and article files** that went with it —
  upstream leaves them behind indefinitely.
- The periodic cleanup **no longer requires the charger**, matching what its own settings checkbox showed.

### Reading
- **Reading-view toolbar** — text size, title size and body font adjustable in place.
- **★ Star always visible** in the reading toolbar rather than buried in the overflow.
- **Articles are marked read on leaving the reading view even when starred.**
- **Pay-or-consent wall bypass** for Mafra sites (lidovky.cz, idnes.cz, expres.cz, antiyoutuber.cz),
  fetched with a search-crawler user agent so the full text loads.

### Fixes
- **Co-install crash fixed** — settings entries carried an explicit intent still targeting the official
  package, which crashed with a permission denial whenever both apps were installed.
- Toolbar/menu icons, compound-button labels and outlier screens recolored where the theme could not reach them.

---

## Earlier fork releases

- **1.1.5+9** (2026-07-28) — export progress that names the running category, keeps a heartbeat through
  the long articles write and reports bytes; the export moved into a foreground service with a wakelock.
- **1.1.5+8** (2026-07-28) — orphaned images and article files reaped on feed and group deletion; the
  delete-old job no longer requires the charger.
- **1.1.5+5** (2026-07-25) — the 保存復元 automation contract: one-ZIP export and a token-gated receiver.
  Base moved to upstream's untagged `1.1.5`.
- **1.1.4+46** (2026-07-24) — the UI screen restyled, and the Export/Import panel with category selection.
- **1.1.4+41** (2026-07-16) — first master-tip rebase; upstream's feed-editor split reconciled with the
  fork's dialog theming.
- **1.1.4+38** (2026-06-27) — first published release.
