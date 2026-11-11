#!/usr/bin/env bash
# Shared helpers for the download scripts. Not meant to be run directly.

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
MODELS_DIR="$PROJECT_DIR/models"

APP_ID="ai.nobodywho.starter"
# App-specific external storage: readable by the app without any permission,
# and preserved when Android Studio reinstalls the app.
DEVICE_MODELS_DIR="/sdcard/Android/data/$APP_ID/files/models"

mkdir -p "$MODELS_DIR"

# download <url> <output-file-name> <display-name>
download() {
    local url="$1"
    local output="$MODELS_DIR/$2"
    local name="$3"

    # Skip files already downloaded from the same URL (the URL is stored next to the file,
    # so switching between e.g. the text-only and multimodal chat model re-downloads it).
    if [ -s "$output" ] && [ "$(cat "$output.source" 2>/dev/null)" = "$url" ]; then
        echo "$name already downloaded ($output)"
        return
    fi

    echo "Downloading $name..."
    if command -v curl &> /dev/null; then
        curl -L --fail -o "$output.part" "$url"
    elif command -v wget &> /dev/null; then
        wget -O "$output.part" "$url"
    else
        echo "Error: curl or wget is required." >&2
        exit 1
    fi
    mv "$output.part" "$output"
    echo "$url" > "$output.source"
    echo "Done. $name saved to $output"
}

find_adb() {
    if command -v adb &> /dev/null; then
        command -v adb
    elif [ -n "$ANDROID_HOME" ] && [ -x "$ANDROID_HOME/platform-tools/adb" ]; then
        echo "$ANDROID_HOME/platform-tools/adb"
    elif [ -x "$HOME/Library/Android/sdk/platform-tools/adb" ]; then
        echo "$HOME/Library/Android/sdk/platform-tools/adb"
    elif [ -x "$HOME/Android/Sdk/platform-tools/adb" ]; then
        echo "$HOME/Android/Sdk/platform-tools/adb"
    fi
}

# push <file-name>... : copies models to the connected device / emulator.
push() {
    local adb
    adb="$(find_adb)"

    if [ -z "$adb" ]; then
        echo
        echo "adb not found: models were downloaded to $MODELS_DIR but not copied to a device."
        echo "Install the Android SDK platform-tools, then run ./scripts/push_models.sh"
        return
    fi

    if [ "$("$adb" devices | awk 'NR > 1 && $2 == "device"' | wc -l)" -eq 0 ]; then
        echo
        echo "No device or emulator connected: models were downloaded to $MODELS_DIR but not copied."
        echo "Connect a device (or start an emulator), then run ./scripts/push_models.sh"
        return
    fi

    # Folders created by adb belong to the "shell" user: open them up so the app can read
    # them (errors are ignored for folders the app already created itself).
    local app_dir="/sdcard/Android/data/$APP_ID"
    "$adb" shell "mkdir -p $DEVICE_MODELS_DIR; chmod 777 $app_dir $app_dir/files $DEVICE_MODELS_DIR 2>/dev/null; true"
    for file in "$@"; do
        echo "Copying $file to the device ($DEVICE_MODELS_DIR)..."
        "$adb" push "$MODELS_DIR/$file" "$DEVICE_MODELS_DIR/$file"
    done
    echo "Done. Models are available to the app."
}
