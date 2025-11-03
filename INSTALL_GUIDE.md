# AutoCommitter 설치 가이드

## 🚀 빠른 설치

### 1. 플러그인 파일 위치
```
build/distributions/AutoCommitter-0.0.1.zip
```

### 2. IntelliJ IDEA에 설치하기

1. IntelliJ IDEA 열기
2. **Settings/Preferences** 열기 (⌘, on Mac / Ctrl+Alt+S on Windows/Linux)
3. **Plugins** 선택
4. 우측 상단 ⚙️ 아이콘 클릭
5. **Install Plugin from Disk...** 선택
6. `AutoCommitter-0.0.1.zip` 파일 선택
7. **OK** 클릭
8. IDE 재시작

## 📖 사용 방법

### 방법 1: VCS 메뉴 사용
1. **VCS** → **Generate Commit Message (AutoCommitter)** 클릭
2. 생성된 메시지 확인

### 방법 2: 단축키 사용
- **Alt + G**: 커밋 메시지 생성

### 방법 3: 커밋 다이얼로그에서 사용
1. 커밋 다이얼로그 열기 (⌘K on Mac / Ctrl+K on Windows/Linux)
2. **Alt + G** 단축키 누르기
3. 생성된 메시지 중 선택

## 🔧 설정

### 기본 설정
1. **Settings/Preferences** → **Tools** → **AutoCommitter**
2. 다음 옵션 설정 가능:
   - Enable/Disable 플러그인
   - 언어 선택 (English/Korean)
   - 커밋 컨벤션 스타일 (Conventional/Angular/Custom)
   - 이모지 프리픽스 사용 여부
   - 커밋 메시지 최대 길이

### 🤖 AI/LLM 설정
**Settings/Preferences** → **Tools** → **AutoCommitter** → **AI/LLM Settings**

1. **Enable AI** 체크박스 선택
2. **Provider** 선택:
   - OpenAI (GPT-4, GPT-3.5)
   - Claude (Claude 3 Sonnet)
   - Gemini (Gemini Pro)
3. **API Key** 입력
4. **Model** 선택 (선택사항)

#### 지원 모델:
- **OpenAI** (권장):
  - `gpt-4o`, `gpt-4o-mini` (최신)
  - `gpt-4-turbo`, `gpt-3.5-turbo` (안정적)
  - API에서 실시간 모델 목록 조회 가능

- **Claude**:
  - `claude-3-haiku-20240307` (현재 유일하게 작동하는 모델)
  - ⚠️ 다른 Claude 모델들은 API 키 권한에 따라 다름
  - ⚠️ 404 에러 발생 시 API 키 확인 필요

- **Gemini** (무료):
  - `gemini-1.5-flash` (최신, 빠름)
  - `gemini-1.5-pro`, `gemini-pro`
  - API에서 실시간 모델 목록 조회 가능

#### API 키 얻기:
- OpenAI: https://platform.openai.com/api-keys
- Claude: https://console.anthropic.com/
- Gemini: https://makersuite.google.com/app/apikey

## ❓ 문제 해결

### 버튼이 보이지 않는 경우
- **Alt + G** 단축키를 사용하거나
- **VCS** 메뉴에서 **Generate Commit Message (AutoCommitter)** 선택

### "No Git repository found" 오류
- 프로젝트가 Git 저장소인지 확인
- VCS → Enable Version Control Integration 확인

### 메시지가 생성되지 않는 경우
- Git에 변경사항이 있는지 확인
- `git status`로 변경 파일 확인

## 📝 테스트 모드

플러그인이 제대로 작동하는지 확인하려면:
1. 아무 프로젝트에서 **Alt + G** 누르기
2. "AutoCommitter is working!" 메시지가 나타나면 정상

## 🐛 버그 리포트

문제가 있으면 다음 정보와 함께 이슈를 생성해주세요:
- IntelliJ IDEA 버전
- 에러 메시지 (있는 경우)
- 재현 단계

GitHub Issues: https://github.com/Gyeom/AutoCommitter/issues