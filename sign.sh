#!/bin/sh
# data.json বদলে এটা চালান: sh sign.sh  (তৈরি হবে config.json)
set -e
D=$(base64 < data.json | tr -d '\n')
S=$(openssl dgst -sha256 -sign private.pem data.json | base64 | tr -d '\n')
printf '{"data":"%s","sig":"%s"}\n' "$D" "$S" > config.json
echo "config.json OK"
