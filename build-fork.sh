#!/usr/bin/env bash
# Build the signed release APK of shiroikuma-kiji (白い熊 記事, Handy News Reader fork), copy it to
# ~/tmp/shiroikuma-kiji_<version>_arm64-v8a.apk, then raise BUILD_NUMBER and FORK_VERSION_CODE in
# gradle.properties for the next build.
#
# (Upstream's own build.sh, release.sh, publish.sh and install.sh are theirs — Termux, a throwaway
# key — and are never used; this script is the fork's build entry point.)
#
# Versioning — FlymFork/fork-version.gradle computes it, gradle.properties holds the numbers:
#   versionName = <upstream versionName>+<base date>.<HH-MM>.g<sha8>+<BUILD_NUMBER, 3 digits>
#   versionCode = FORK_VERSION_CODE (a plain number, one higher with every build)
# A new upstream base commit (git merge-base HEAD upstream/master) restarts the counter at +000.
#
# Run unsandboxed: Gradle needs its caches, the network and the keystore.
set -euo pipefail
cd "$(dirname "$0")"

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=/home/shiroikuma/android-sdk
BUILD_TOOLS=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
# The release certificate (keystore handyrss-custom.jks, alias handyrss) — a public fingerprint.
RELEASE_CERT=a131b6a83f50979e46439bbc9ad8df7f8c9c9f2b53c008235aa16d91c85d967c
PROPS=gradle.properties
OUT_DIR=FlymFork/build/outputs/apk/fdroid/release
# Japanese-locale javac, aapt and AGP chatter; real errors pass.
NOISE='(^|m)w: |warn: removing resource|Multiple substitutions specified|non-positional format|without required default value|source value 8|target value 8|ソース値8|ターゲット値8|廃止されたオプション|推奨されないAPI|-Xlint|(^|m)ノート:|(^|m)警告:|警告[0-9]+個|Deprecated Gradle features|Problems report is available|^$'

prop() { sed -n "s/^$1=//p" "$PROPS" | tr -d '[:space:]'; }
setprop() { sed -i "s/^$1=.*/$1=$2/" "$PROPS"; }
die() { printf '\033[31m!!! %s\033[0m\n' "$*" >&2; exit 1; }

[ -f keystore.properties ] || die "keystore.properties is missing — the APK would be unsigned"

# A new upstream base restarts the counter.
BASE=$(git merge-base HEAD upstream/master) || die "no upstream base (git fetch upstream?)"
BASE=${BASE:0:8}
if [ "$BASE" != "$(prop FORK_BASE)" ]; then
    printf '\033[36m>>> new upstream base %s: counter restarts at +000\033[0m\n' "$BASE"
    setprop FORK_BASE "$BASE"
    setprop BUILD_NUMBER 0
fi
BUILD_NUMBER=$(prop BUILD_NUMBER)
VERSION_CODE=$(prop FORK_VERSION_CODE)
[ -n "$BUILD_NUMBER" ] && [ -n "$VERSION_CODE" ] || die "$PROPS: BUILD_NUMBER or FORK_VERSION_CODE is missing"

GRADLE=(./gradlew --console=plain --warning-mode none
    -Pandroid.javaCompile.suppressSourceTargetDeprecationWarning=true)

VERSION_NAME=$("${GRADLE[@]}" -q :FlymFork:printForkVersion < /dev/null | sed -n 's/^FORK_VERSION_NAME=//p')
[ -n "$VERSION_NAME" ] || die "gradle did not print the version"
APK="$HOME/tmp/shiroikuma-kiji_${VERSION_NAME}_arm64-v8a.apk"
# Never overwrite an older build.
[ ! -e "$APK" ] || die "$APK exists already — raise BUILD_NUMBER instead of overwriting it"
printf '\033[36m>>> building %s (versionCode %s)\033[0m\n' "$VERSION_NAME" "$VERSION_CODE"

# A stale APK must not pass for the new one.
rm -f "$OUT_DIR"/*.apk
"${GRADLE[@]}" :FlymFork:assembleFdroidRelease < /dev/null 2>&1 | grep -vE "$NOISE" || true
[ "${PIPESTATUS[0]}" -eq 0 ] || die "the build failed"

OUT="$OUT_DIR/shiroikuma.kiji_fdroidRelease_${VERSION_NAME}_${VERSION_CODE}.apk"
[ -f "$OUT" ] || die "$OUT was not built"
# Only a release-signed APK leaves the build directory.
CERTS=$("$BUILD_TOOLS"/apksigner verify --print-certs "$OUT" 2>/dev/null) || CERTS=
CERT=$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p;s/^V[0-9.]* Signer: certificate SHA-256 digest: //p' <<<"$CERTS" | sed -n 1p)
[ "$CERT" = "$RELEASE_CERT" ] ||
    die "$OUT is not signed with the release key (got '${CERT:-no signature}') — check keystore.properties"
BADGING=$("$BUILD_TOOLS"/aapt2 dump badging "$OUT")
BADGING=${BADGING%%$'\n'*}
case "$BADGING" in
    *"name='shiroikuma.kiji' versionCode='$VERSION_CODE' versionName='$VERSION_NAME'"*) ;;
    *) die "unexpected badging: $BADGING" ;;
esac
mkdir -p "$HOME/tmp"
cp "$OUT" "$APK"

setprop BUILD_NUMBER $((BUILD_NUMBER + 1))
setprop FORK_VERSION_CODE $((VERSION_CODE + 1))

printf '\033[36m>>> %s\033[0m\n' "$APK"
printf '\033[36m>>> versionCode %s; next build +%03d, code %s\033[0m\n' "$VERSION_CODE" $((BUILD_NUMBER + 1)) $((VERSION_CODE + 1))
