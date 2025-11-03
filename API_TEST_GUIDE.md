# API 모델 테스트 가이드

## 🧪 API 테스트 스크립트

플러그인을 사용하기 전에 API가 제대로 작동하는지 테스트해보세요.

### 1. Claude API 테스트

```bash
# Claude 모델 테스트 (어떤 모델이 작동하는지 확인)
./test_claude_api.sh YOUR_CLAUDE_API_KEY
```

**예상 결과:**
- ✅ SUCCESS: 사용 가능한 모델
- ❌ FAILED: 사용 불가능한 모델

**일반적으로 작동하는 모델:**
- `claude-2.1` - 가장 안정적
- `claude-2.0`
- `claude-instant-1.2`

**⚠️ 주의:** Claude 3 모델들 (`claude-3-opus-20240229` 등)은 API 계정 권한에 따라 다를 수 있습니다.

### 2. OpenAI API 테스트

```bash
# OpenAI 사용 가능한 모델 목록 조회
./test_openai_api.sh YOUR_OPENAI_API_KEY
```

**예상 결과:**
- `gpt-4o`
- `gpt-4o-mini`
- `gpt-4-turbo`
- `gpt-3.5-turbo`
- 기타 GPT 모델들

### 3. Gemini API 테스트

```bash
# Gemini 사용 가능한 모델 목록 조회
./test_gemini_api.sh YOUR_GEMINI_API_KEY
```

**예상 결과:**
- `gemini-1.5-flash`
- `gemini-1.5-flash-8b`
- `gemini-1.5-pro`
- `gemini-pro`

## 🔍 문제 해결

### Claude 404 에러 발생 시

1. 테스트 스크립트 실행:
   ```bash
   ./test_claude_api.sh YOUR_API_KEY
   ```

2. 성공한 모델 확인

3. Settings에서 성공한 모델 선택:
   - **Settings** → **Tools** → **AutoCommitter**
   - **AI/LLM Settings** → **Model** 드롭다운
   - 테스트에서 성공한 모델 선택

### 권장 설정

**가장 안정적인 조합:**

1. **OpenAI** (권장):
   - Model: `gpt-4o-mini`
   - 빠르고 저렴함

2. **Gemini** (무료):
   - Model: `gemini-1.5-flash`
   - 무료 할당량 많음

3. **Claude** (테스트 필요):
   - Model: `claude-2.1`
   - 가장 안정적

## 📝 테스트 결과 예시

```bash
$ ./test_claude_api.sh sk-ant-xxx...

Testing Claude API models...
==============================
Testing claude-3-5-sonnet-20241022... ❌ FAILED (HTTP 404)
Testing claude-3-5-sonnet-latest... ❌ FAILED (HTTP 404)
Testing claude-3-opus-20240229... ❌ FAILED (HTTP 404)
Testing claude-2.1... ✅ SUCCESS
Testing claude-2.0... ✅ SUCCESS
Testing claude-instant-1.2... ✅ SUCCESS
==============================
Test completed!
```

위 결과에서는 `claude-2.1`, `claude-2.0`, `claude-instant-1.2`만 사용 가능합니다.

## 💡 팁

- API 테스트는 소량의 토큰만 사용하므로 비용이 거의 들지 않습니다
- 테스트 후 작동하는 모델만 선택하여 사용하세요
- Claude API는 계정 권한에 따라 사용 가능한 모델이 다릅니다
- OpenAI와 Gemini는 대부분 안정적으로 작동합니다