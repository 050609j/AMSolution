# AM Solution - 실행 방법

## 필수 환경

| 항목 | 버전 |
|------|------|
| Android Studio | Ladybug (2024.2.1) 이상 권장 |
| JDK | 17 이상 |
| Android SDK | API 26 (Android 8.0) 이상 |
| Gradle | 8.5 (자동 다운로드) |

---

## 1단계: Android Studio 설치

1. [Android Studio 다운로드](https://developer.android.com/studio) 접속
2. 운영체제에 맞는 버전 설치
3. 설치 완료 후 **SDK Manager**에서 다음 항목 설치:
   - Android SDK Platform 35 (Android 15)
   - Android Emulator
   - Android SDK Build-Tools 35

---

## 2단계: 프로젝트 열기

```bash
# 프로젝트 경로로 이동
cd /home/user/AMSolution

# 또는 Android Studio에서:
# File → Open → AMSolution 폴더 선택
```

Android Studio에서 열면 자동으로 Gradle sync가 시작됩니다.

> ⚠️ 처음 열 때 의존성 다운로드로 5~10분 소요될 수 있습니다.

---

## 3단계: API 키 설정

프로젝트 루트에 `local.properties` 파일을 생성합니다:

```properties
# local.properties (이 파일은 .gitignore에 포함 - 절대 커밋하지 마세요)

# Anthropic Claude API 키 (자연어 변환 기능에 필요)
# https://console.anthropic.com 에서 발급
ANTHROPIC_API_KEY=sk-ant-api03-xxxxxxxx

# 금융 데이터 API 키 (실시간 주가 조회에 필요)
# https://www.alphavantage.co 에서 무료 발급
FINANCE_API_KEY=your_alpha_vantage_key

# Android SDK 경로 (자동 생성되므로 보통 수정 불필요)
sdk.dir=/Users/yourname/Library/Android/sdk
```

> 💡 API 키 없이도 Mock 데이터로 앱의 모든 화면을 확인할 수 있습니다.
> 자연어 변환 기능만 실제 키가 필요합니다.

---

## 4단계: 에뮬레이터 실행

### 방법 A: Android Studio 에뮬레이터 (추천)

1. Android Studio 우측 상단 **Device Manager** 클릭
2. **Create Device** → **Phone** → **Pixel 8** 선택
3. **System Image**: API 35 (Android 15) 선택 후 다운로드
4. 에뮬레이터 생성 완료 후 ▶ 버튼으로 실행

### 방법 B: 실제 Android 기기

1. Android 기기에서 **개발자 옵션** 활성화:
   - 설정 → 휴대전화 정보 → 빌드 번호를 7번 탭
2. **USB 디버깅** 활성화
3. USB 케이블로 PC에 연결
4. Android Studio 상단 기기 선택 드롭다운에서 기기 선택

---

## 5단계: 빌드 및 실행

```
Android Studio 상단: ▶ Run 버튼 클릭
또는 단축키: Shift + F10 (Windows/Linux), Ctrl + R (macOS)
```

### 커맨드라인으로 빌드하기

```bash
# 프로젝트 루트에서 (gradlew 필요)
chmod +x gradlew

# Debug APK 빌드
./gradlew assembleDebug

# 빌드된 APK 위치:
# app/build/outputs/apk/debug/app-debug.apk

# 연결된 기기에 직접 설치
./gradlew installDebug
```

---

## 앱 화면 구성

```
🏠 홈 화면
├── 포트폴리오 총 자산 요약
├── 실행 중인 알고리즘 목록
└── 내 알고리즘 목록

🧩 블록 에디터 (Scratch 스타일)
├── [왼쪽] 블록 팔레트
│   ├── 트리거 탭 (파란색 블록)
│   ├── 조건 탭 (보라색 블록)
│   └── 액션 탭 (초록색 블록)
└── [오른쪽] 캔버스
    ├── 격자 배경
    ├── 퍼즐 모양 블록 스택
    └── AI 자연어 변환 버튼 (✨)

📊 백테스트
├── 기간 설정 (1년/3년/5년)
├── 초기 자본 설정
├── 벤치마크 선택 (KOSPI/S&P500/NASDAQ)
└── 결과: 수익률, MDD, 샤프비율, 거래통계

🛒 코드 마켓
├── 기간별 수익률 정렬 필터
├── 추천 템플릿 (DCA, 리밸런싱 등)
└── 커뮤니티 전략 목록
```

---

## 트러블슈팅

### Gradle Sync 실패
```
File → Invalidate Caches → Invalidate and Restart
```

### 에뮬레이터가 느린 경우
- BIOS에서 가상화(VT-x / AMD-V) 활성화
- Android Studio → Settings → AVD Manager → 해당 기기 → Edit → RAM 늘리기 (최소 2GB)

### 빌드 오류: "SDK not found"
- `local.properties`에 `sdk.dir` 경로 확인
- macOS 기본: `/Users/[이름]/Library/Android/sdk`
- Windows 기본: `C:\Users\[이름]\AppData\Local\Android\Sdk`

### API 관련 오류
- `local.properties`에 API 키가 올바르게 설정됐는지 확인
- API 키 없이도 Mock 데이터로 동작 가능 (자연어 변환 제외)

---

## 개발 현황

| 기능 | 상태 |
|------|------|
| 블록 코딩 엔진 | ✅ 완료 |
| Scratch 스타일 UI | ✅ 완료 |
| AI 자연어 변환 | ✅ 완료 (API 키 필요) |
| 백테스팅 엔진 | ✅ 완료 |
| 코드 마켓 UI | ✅ 완료 |
| 실제 금융 API 연동 | 🔧 개발 예정 |
| Room DB (로컬 저장) | 🔧 개발 예정 |
| 실거래 실행 | 🔧 개발 예정 |
| Firebase 백엔드 | 🔧 개발 예정 |
