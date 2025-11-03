#!/bin/bash

# OpenAI API 모델 목록 조회 스크립트
# 사용법: ./test_openai_api.sh YOUR_API_KEY

API_KEY=$1

if [ -z "$API_KEY" ]; then
    echo "Usage: ./test_openai_api.sh YOUR_API_KEY"
    exit 1
fi

echo "Fetching OpenAI models..."
echo "=============================="

# 모든 모델 가져오기
response=$(curl -s https://api.openai.com/v1/models \
    -H "Authorization: Bearer $API_KEY")

# GPT 모델만 필터링하여 출력
echo "$response" | grep -o '"id":"[^"]*gpt[^"]*"' | sed 's/"id":"\(.*\)"/\1/' | sort | uniq

echo "=============================="