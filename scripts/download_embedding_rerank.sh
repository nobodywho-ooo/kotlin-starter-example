#!/usr/bin/env bash
# Download the embedding and reranker models and copy them to the connected
# Android device / emulator.

source "$(dirname "$0")/common.sh"

download "https://huggingface.co/CompendiumLabs/bge-small-en-v1.5-gguf/resolve/main/bge-small-en-v1.5-q8_0.gguf" \
    "embedding-model.gguf" "embedding model"
download "https://huggingface.co/gpustack/bge-reranker-v2-m3-GGUF/resolve/main/bge-reranker-v2-m3-Q8_0.gguf" \
    "reranker-model.gguf" "reranker model"

push "embedding-model.gguf" "reranker-model.gguf"
