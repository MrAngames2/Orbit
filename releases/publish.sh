#!/bin/bash
# Publish an already built, locally signed APK in a tag without adding it to main.
set -eu
cd "$(dirname "$0")/.."
version=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml)
tag="v$version"
test -f "releases/$tag.md"
git diff --quiet HEAD
git ls-files --error-unmatch "releases/$tag.md" >/dev/null
test "$(git rev-parse HEAD)" = "$(git ls-remote origin refs/heads/main | cut -f1)"
python3 tests/wallpapers_test.py
tmp=$(mktemp -d)
trap 'rm -f "$tmp/index"; rmdir "$tmp"' EXIT
export GIT_INDEX_FILE="$tmp/index"
git read-tree HEAD
git add -f Orbit.apk
tree=$(git write-tree)
commit=$(printf 'Package Orbit %s\n\nCo-authored-by: Codex <noreply@openai.com>\n' "$version" | git commit-tree "$tree" -p HEAD)
git tag -a "$tag" "$commit" -m "Orbit $version"
git push origin "refs/tags/$tag"
