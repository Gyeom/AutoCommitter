#!/bin/bash

# Claude API 테스트 스크립트
# 사용법: ./test_claude_api.sh YOUR_API_KEY

API_KEY=$1

if [ -z "$API_KEY" ]; then
    echo "Usage: ./test_claude_api.sh YOUR_API_KEY"
    exit 1
fi

echo "Testing Claude API models..."
echo "=============================="

# 테스트할 모델 목록
models=(
    "claude-3-5-sonnet-20241022"
    "claude-3-5-sonnet-latest"
    "claude-3-opus-20240229"
    "claude-3-opus-latest"
    "claude-3-sonnet-20240229"
    "claude-3-sonnet-latest"
    "claude-3-haiku-20240307"
    "claude-3-haiku-latest"
    "claude-2.1"
    "claude-2.0"
    "claude-instant-1.2"
)

for model in "${models[@]}"; do
    echo -n "Testing $model... "

    response=$(curl -s -o /dev/null -w "%{http_code}" https://api.anthropic.com/v1/messages \
        -H "x-api-key: $API_KEY" \
        -H "anthropic-version: 2023-06-01" \
        -H "Content-Type: application/json" \
        -d '{
            "model": "'$model'",
            "messages": [{"role": "user", "content": "Hi"}],
            "max_tokens": 1
        }')

    if [ "$response" = "200" ]; then
        echo "✅ SUCCESS"
    else
        echo "❌ FAILED (HTTP $response)"
    fi

    # 짧은 딜레이 추가 (rate limiting 방지)
    sleep 0.5
done

echo "=============================="
echo "Test completed!"