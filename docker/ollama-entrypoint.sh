#!/bin/sh

OLLAMA_CHAT_MODEL="${OLLAMA_CHAT_MODEL:-qwen3:8b}"

ollama serve &
OLLAMA_PID=$!

echo "Waiting for Ollama..."

until ollama list >/dev/null 2>&1; do
    sleep 1
done

echo "Ollama is ready."

ollama pull "$OLLAMA_CHAT_MODEL"

echo "Model $OLLAMA_CHAT_MODEL is ready."

wait $OLLAMA_PID
