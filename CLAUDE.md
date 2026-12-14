# shiroikuma-kiji — project context for Claude Code

**白い熊 記事** (`shiroikuma.kiji`; renamed 2026-11-01 from 白い熊 Handy RSS / `shiroikuma.handyrss`). 白い熊’s rebranded fork of [yanus171/Handy-News-Reader](https://github.com/yanus171/Handy-News-Reader) (itself a Flym fork), run on the Huawei Mate XT (Android 12+, microG). It installs beside the official app. Built on Tuxedo OS with OpenJDK 21.

## How this repository is worked

- **Sync, commit and release are the global skills “up”, “c”, “p”**, with the sheet `~/.claude/skills/up/repos/shiroikuma-kiji.md` (remotes, tracking, version, build, what must survive a sync, conflict points) and the rules `~/.claude/skills/up/RULES.md`. There are no local skills.
- **Before a change to the app’s code, read `NOTES-shiroikuma.md`**: the record of feature commits on `custom`, the architecture of what the fork adds (colours, fonts, the UI screen, the state ZIP, the automation contract) and the traps that each cost a build.
- **Branches:** all work on `custom`; `master` mirrors `upstream/master` and never carries our changes.
- **Upstream tracking: `git`** — `custom` is rebased onto the tip of `upstream/master` even when it has no tag (白い熊, 2026-07-25), so the version pins the upstream base: `<upstream>+<base date>.<HH-MM>.g<sha>+<BUILD_NUMBER, 3 digits>`. See the global **git-versioning** skill.
- **Version:** `FlymFork/fork-version.gradle` computes the name and reads the code; the root `gradle.properties` holds `BUILD_NUMBER`, `FORK_VERSION_CODE` and `FORK_BASE` for the NEXT build. Lines 16–17 of `FlymFork/build.gradle` are upstream’s and are never edited.
- **Build:** `./build-fork.sh` (unsandboxed) — signs with the gitignored `keystore.properties`, verifies the certificate and the badging, refuses to overwrite, copies to `~/tmp/shiroikuma-kiji_<version>_arm64-v8a.apk`, raises both numbers. Delivery is the global after-build skill.
- **Changelog:** `CHANGELOG-shiroikuma.md`; work on the fork adds its lines under `## Unreleased` before the build.
- **Clean a tree with `git reset --hard HEAD`**, never `git checkout -- .` (that restores from a dirty index).
- **Strings:** every string added gets its Japanese translation in `values-ja/strings.xml` in the same change.

## Standing facts about the app

- **The export artefact is a ZIP** (`shiroikuma-kiji_<ts>.zip`, nine categories, written as `.part` + rename); import still accepts old plain-OPML and `shiroikuma-handyrss_*` backups. The wire format id stays `handyrss-state`.
- **The 保存復元 receiver contract** is driven by 自由作業盤 (`LIST_CATEGORIES`, `EXPORT_STATE`, `CANCEL_EXPORT`, live progress). Never exercised so far: the `path` override and an `items` subset.
- **The keystore** file and alias kept their `handyrss` names through the rename on purpose.
- **Sister-repository leftover, not ours to edit from here:** `shiroikuma-jiyusagyoban`’s manifest `<queries>` still names `shiroikuma.handyrss` (it also holds `QUERY_ALL_PACKAGES`, so nothing breaks).

## Open work

1. **D2f shelved** (2026-05-24): app-wide chrome body text (`textColorPrimary`/`Secondary`), settings row and category backgrounds, control accents. Revisit only if the mismatch nags.
2. Open question (deferred with D2f): whether to consolidate all colours under the “白い熊 記事 UI” screen.
3. Not yet measured: whether the downloaded image files are orphans or belong to live articles — run **delete old articles** from the entry-list menu and compare the image count on the next export.

## Commit convention — no Claude attribution

No `Co-Authored-By: Claude …` trailer and no “Generated with Claude Code” line in commit messages or pull-request bodies. End the message at the last line of the body.
