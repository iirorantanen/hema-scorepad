#!/usr/bin/env bash
# One-time setup, run by the maintainer: generates the Play edition's upload key and uploads it as the
# PLAY_UPLOAD_* repository secrets, for the release workflow's Play job (#347). A key of its own, never the release key (ADR 0008).
set -euo pipefail
cd "$(dirname "$0")/.."

keystore=play-upload.jks # covered by .gitignore
# Not a plain word: GitHub masks every secret's value wherever it appears in a workflow log.
key_alias=hema-scoreboard-play-upload-key

if [ -e "$keystore" ]; then
  echo "$keystore already exists. Refusing to overwrite what may be the only copy of the upload key." >&2
  echo "If it has never signed a bundle uploaded to Google Play, delete it and run this script again." >&2
  exit 1
fi

# Fail before generating anything if gh is missing, signed out, or lacks access to secrets.
gh secret list >/dev/null

# One password for both store and key: keytool's PKCS12 keystores do not support a separate key password.
read -rsp "Choose a keystore password (at least 6 characters): " password; echo
read -rsp "Repeat it: " repeated; echo
if [ "$password" != "$repeated" ]; then
  echo "The passwords do not match." >&2
  exit 1
fi
if [ "${#password}" -lt 6 ]; then
  echo "The password is shorter than 6 characters." >&2
  exit 1
fi

# The password goes to keytool through the environment and to gh through stdin, never as an argument.
UPLOAD_PASSWORD="$password" keytool -genkeypair \
  -keystore "$keystore" -storepass:env UPLOAD_PASSWORD \
  -alias "$key_alias" -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=HEMA Scoreboard Play upload"

base64 < "$keystore" | gh secret set PLAY_UPLOAD_KEYSTORE_BASE64
printf %s "$password" | gh secret set PLAY_UPLOAD_KEYSTORE_PASSWORD
printf %s "$key_alias" | gh secret set PLAY_UPLOAD_KEY_ALIAS
printf %s "$password" | gh secret set PLAY_UPLOAD_KEY_PASSWORD

cat <<EOF

Done. Now store $keystore and its password in your password manager, as a backup.
Repository secrets cannot be read back. A lost upload key is replaced through
Google Play: the Play Console's App signing page takes a new upload certificate.
EOF
