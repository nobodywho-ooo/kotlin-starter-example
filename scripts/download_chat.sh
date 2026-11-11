#!/usr/bin/env bash
# Download the chat model and copy it to the connected Android device / emulator.

source "$(dirname "$0")/common.sh"

download "https://huggingface.co/NobodyWho/Qwen_Qwen3-0.6B-GGUF/resolve/main/Qwen_Qwen3-0.6B-Q4_K_M.gguf" \
    "chat-model.gguf" "chat model"

push "chat-model.gguf"
