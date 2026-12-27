#!/bin/sh
# Nağmedar 1.6.0: the personal release in a draft GitHub release as well (CI's personal-release
# job, only when the owner asks for it: personal_draft).
#
#   buildsystem/release/draft_personal.sh <apk> <delivery-dir> <commit>
#
# Puts <apk>, the personal APK that deliver_personal.sh has checked, and its SHA256SUMS into the
# draft release personal-<version> ("Nağmedar <version> (kişisel sürüm)"), so that the owner can
# download and install it on the phone itself, without a computer and the delivery key. The notes
# are what <delivery-dir>/README.md says of this APK (deliver_personal.sh wrote it for the
# encrypted delivery) and the version's section of CHANGELOG.md.
# A draft is seen only by those who can write to the repository. An existing draft of the same
# version is renewed; a release that has been published is the owner's and is never touched.
# Needs gh (GH_TOKEN; GH_REPO outside a checkout), python3 and sha256sum.
set -eu

HERE=$(cd "$(dirname "$0")" && pwd)
APK=$1
DELIVERY=$2
COMMIT=$3

fail() { echo "::error title=Kişisel sürüm (taslak)::$*"; exit 1; }

[ -f "$APK" ] || fail "no APK at $APK"
[ -f "$DELIVERY/README.md" ] || fail "no delivery README at $DELIVERY/README.md"
VERSION=$(python3 "$HERE/notes.py" --version)
TAG="personal-$VERSION"
TITLE="Nağmedar $VERSION (kişisel sürüm)"
NAME=$(basename "$APK")

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
(cd "$(dirname "$APK")" && sha256sum "$NAME") > "$WORK/SHA256SUMS"

# the APK uploaded is the APK that was checked and encrypted: the delivery's README names its SHA-256
SUM=$(cut -d' ' -f1 "$WORK/SHA256SUMS")
grep -q "$SUM" "$DELIVERY/README.md" || fail "the delivery's README does not name this APK's SHA-256 ($SUM)"

{
    cat <<EOF
Kişisel sürüm (arm64): yalnızca Galaxy S24 ve Galaxy Tab S11 Ultra için. Bu bir **taslaktır**: yalnızca depoya yazabilenler görür, yayımlanmamıştır.

**Kurmak için** aşağıdaki \`$NAME\` dosyasını cihaza indirip açın. Android “Güncelle” der; kütüphane, ayarlar, podcast abonelikleri, çalma listeleri ve indirilenler yerinde kalır. Önce Ayarlar › Yedekleme'den yedek alın.

EOF
    sed -n '/^| | |$/,/^| targetSdk /p' "$DELIVERY/README.md"
    cat <<EOF

Aynı APK'nın şifreli hali \`ci/personal-release\` dalındadır.

---

EOF
    python3 "$HERE/notes.py" "$VERSION"
} > "$WORK/notes.md"

if gh release view "$TAG" --json isDraft --jq .isDraft > "$WORK/draft" 2>/dev/null; then
    # a published release is the owner's: CI never changes it
    [ "$(cat "$WORK/draft")" = true ] || fail "$TAG yayımlanmış; CI ona dokunmaz. Yeni bir taslak için yayımlanan sürümü silin ya da versionName'i artırın."
    gh release edit "$TAG" --draft --title "$TITLE" --notes-file "$WORK/notes.md" --target "$COMMIT"
    gh release upload "$TAG" "$APK" "$WORK/SHA256SUMS" --clobber
else
    # created with its files in one call: a draft just made need not be found again by its tag
    gh release create "$TAG" "$APK" "$WORK/SHA256SUMS" --draft --title "$TITLE" --notes-file "$WORK/notes.md" --target "$COMMIT"
fi
echo "::notice title=Taslak sürüm::$TITLE ($TAG): Releases'ta taslak olarak duruyor; yalnızca depoya yazabilenler görür."
