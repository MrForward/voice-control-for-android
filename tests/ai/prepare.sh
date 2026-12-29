#!/usr/bin/env bash
# Prepare a new loopback-only HTTPS fixture before assembling the opt-in debug APK.
set -euo pipefail
umask 077
cd "$(dirname "$0")/../.."
root=app/build/generated/aiFixture
mkdir -p "$root/res/raw" "$root/server"
ca="$root/res/raw/fixture_ca.pem"
server="$root/server"
config=tests/ai/openssl.cnf
ca_key=$(mktemp "$server/ca.XXXXXXXX")
trap 'rm -f "$ca_key"' EXIT
openssl req -new -x509 -newkey rsa:2048 -nodes -sha256 -days 2 \
    -config "$config" -extensions ca_extensions -keyout "$ca_key" -out "$ca"
openssl req -new -newkey rsa:2048 -nodes -sha256 \
    -subj '/CN=localhost' -keyout "$server/key.pem" -out "$server/request.csr"
openssl x509 -req -in "$server/request.csr" -CA "$ca" -CAkey "$ca_key" \
    -set_serial 2 -days 2 -sha256 -extfile "$config" -extensions server_extensions \
    -out "$server/localhost.pem"
openssl verify -CAfile "$ca" "$server/localhost.pem"
