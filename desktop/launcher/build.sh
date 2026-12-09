#!/usr/bin/env bash
set -euo pipefail
version=${1:?Pass the package version}
output=${2:?Pass the destination EXE}
case "$output" in
    /*) ;;
    *) output="$PWD/$output" ;;
esac
cd -- "$(dirname -- "$0")"
GO111MODULE=off GOOS=windows GOARCH=amd64 CGO_ENABLED=0 "${GO_BINARY:-go}" build -trimpath \
    -ldflags="-s -w -H windowsgui -X main.version=$version" \
    -o "$output" .
