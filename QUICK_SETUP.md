# 🚀 AutoCommitter 빠른 설정 가이드

## Claude API 설정 (테스트 완료)

### ✅ 작동 확인된 설정:
- **API Key**: `YOUR_CLAUDE_API_KEY_HERE`
- **Model**: `claude-3-haiku-20240307`

### 설정 방법:
1. IntelliJ IDEA 재시작
2. **Settings** → **Tools** → **AutoCommitter**
3. **AI/LLM Settings** 섹션에서:
   - ✅ **Enable AI-powered generation** 체크
   - **Provider**: Claude
   - **API Key**: 위 키 붙여넣기
   - **Model**: `claude-3-haiku-20240307` (자동 선택됨)
4. **Apply** → **OK**

### 사용 방법:
1. Git 변경사항 만들기
2. **Alt + G** 누르기
3. AI가 생성한 커밋 메시지 선택

## 테스트 결과:
```
✅ claude-3-haiku-20240307 - 작동 확인
❌ claude-3-opus-20240229 - 404 에러
❌ claude-3-sonnet-20240229 - 404 에러
❌ claude-2.1 - 404 에러
```

## 중요:
- 현재 API 키로는 `claude-3-haiku-20240307` 모델만 사용 가능
- 다른 모델 선택 시 404 에러 발생
- Haiku는 빠르고 효율적인 모델로 커밋 메시지 생성에 적합

## 문제 해결:
404 에러가 발생하면:
1. Model이 `claude-3-haiku-20240307`로 설정되어 있는지 확인
2. API Key가 정확히 입력되었는지 확인
3. IntelliJ 재시작

---
빌드: AutoCommitter-0.0.1.zip (4.4MB)
작동 확인: 2024년 11월 3일