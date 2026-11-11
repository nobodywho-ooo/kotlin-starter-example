#!/usr/bin/env bash
# Download a multimodal (vision + hearing) chat model with its projection model,
# and copy them to the connected Android device / emulator.
# Note: this replaces the chat model downloaded by download_chat.sh.

source "$(dirname "$0")/common.sh"

download "https://huggingface.co/unsloth/gemma-4-E2B-it-GGUF/resolve/main/gemma-4-E2B-it-Q3_K_M.gguf" \
    "chat-model.gguf" "chat model"
download "https://huggingface.co/unsloth/gemma-4-E2B-it-GGUF/resolve/main/mmproj-BF16.gguf" \
    "projection-model.gguf" "projection model"

push "chat-model.gguf" "projection-model.gguf"
