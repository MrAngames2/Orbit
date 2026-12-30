#!/bin/bash
# Publish an already built, locally signed APK in a tag without adding it to main.
set -eu
if [[ -n "${CODEX_THREAD_ID:-}" ]]; then
 export GIT_AUTHOR_NAME=Codex GIT_AUTHOR_EMAIL=noreply@openai.com
fi
cd "$(dirname "$0")/.."
version=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml)
tag="v$version"
test -f "releases/$tag.md"
git diff --quiet HEAD
git ls-files --error-unmatch "releases/$tag.md" >/dev/null
test "$(git rev-parse HEAD)" = "$(git ls-remote origin refs/heads/main | cut -f1)"
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/.local/opt/skyphone-build/sdk}}
export PATH="${JAVA_HOME:-$HOME/.local/opt/skyphone-build/jdk/usr/lib/jvm/java-21-openjdk}/bin:$sdk/build-tools/36.0.0:$PATH"
cert=$(apksigner verify --print-certs Orbit.apk)
grep -F 'Signer #1 certificate SHA-256 digest: 24b4fb4de7dc431f4cb583b83687d43de24df4cabd37d07f51f2051d6755eef6' <<< "$cert"
package=$(aapt2 dump badging Orbit.apk)
grep -F "package: name='dev.orbit.home'" <<< "$package" | grep -F "versionName='$version'"
python3 tests/wallpapers_test.py
tmp=$(mktemp -d)
trap 'rm -f "$tmp/index"; rmdir "$tmp"' EXIT
(
export GIT_INDEX_FILE="$tmp/index"
git read-tree HEAD
git add -f Orbit.apk
tree=$(git write-tree)
commit=$(printf 'Package Orbit %s\n' "$version" | git commit-tree "$tree" -p HEAD)
git tag -a "$tag" "$commit" -m "Orbit $version"
git push origin "refs/tags/$tag"
)
sha256sum Orbit.apk > "releases/$tag.sha256"
git add "releases/$tag.sha256"
git commit -m "Publish signed Orbit $version" -- "releases/$tag.sha256"
git push origin HEAD:main
