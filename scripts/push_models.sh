#!/usr/bin/env bash
# Copy every model downloaded in ./models to the connected Android device / emulator.

source "$(dirname "$0")/common.sh"

files=()
for path in "$MODELS_DIR"/*.gguf; do
    [ -e "$path" ] && files+=("$(basename "$path")")
done

if [ ${#files[@]} -eq 0 ]; then
    echo "No models found in $MODELS_DIR. Run one of the download scripts first."
    exit 1
fi

push "${files[@]}"
