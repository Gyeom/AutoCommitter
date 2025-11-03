#!/bin/bash

# Gemini API 모델 목록 조회 스크립트
# 사용법: ./test_gemini_api.sh YOUR_API_KEY

API_KEY=$1

if [ -z "$API_KEY" ]; then
    echo "Usage: ./test_gemini_api.sh YOUR_API_KEY"
    exit 1
fi

echo "Fetching Gemini models..."
echo "=============================="

# 모델 목록 가져오기
response=$(curl -s "https://generativelanguage.googleapis.com/v1beta/models?key=$API_KEY")

# 모델 이름만 추출
echo "$response" | grep -o '"name": "models/[^"]*"' | sed 's/"name": "models\/\(.*\)"/\1/' | sort | uniq

echo "=============================="