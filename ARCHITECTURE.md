# AM Solution - 아키텍처 문서

## 개요
블록 코딩 기반 자산 관리 안드로이드 앱

## 핵심 기능
1. **블록 코딩 에디터** - Trigger/Condition/Action 블록으로 자산 관리 전략 구성
2. **AI 자연어 변환** - Claude API로 자연어 → 블록 코드 자동 변환
3. **백테스팅** - 과거 데이터 기반 전략 검증
4. **코드 마켓** - 커뮤니티 전략 공유 플랫폼

## 아키텍처

```
┌─────────────────────────────────────────────┐
│                   UI Layer                   │
│  HomeScreen │ BlockEditor │ Backtest │ Market │
└──────────────────┬──────────────────────────┘
                   │ ViewModel (HiltViewModel)
┌──────────────────▼──────────────────────────┐
│               Domain/Engine Layer            │
│  BlockEngine │ NLPService │ BacktestEngine   │
└──────────────────┬──────────────────────────┘
                   │ Repository Interface
┌──────────────────▼──────────────────────────┐
│               Data Layer                     │
│  AlgorithmRepository │ MarketRepository      │
│  FinanceDataProvider │ AccountDataProvider   │
└─────────────────────────────────────────────┘
```

## 블록 타입 구조

```
Block (sealed class)
├── TriggerBlock (TriggerKind)
│   ├── DEPOSIT_RECEIVED     - 입금 수신
│   ├── PRICE_PERCENT_DROP   - 가격 N% 하락
│   ├── PRICE_PERCENT_RISE   - 가격 N% 상승
│   ├── SCHEDULED_TIME       - 정기 실행
│   ├── MOVING_AVERAGE_CROSS - 이동평균선 교차
│   ├── PORTFOLIO_REBALANCE  - 포트폴리오 이탈
│   └── DIVIDEND_RECEIVED    - 배당금 수령
│
├── ConditionBlock (ConditionKind)
│   ├── ACCOUNT_BALANCE_COMPARISON    - 잔고 비교
│   ├── BALANCE_SUFFICIENT            - 잔고 충분 여부
│   ├── CURRENCY_BALANCE_SUFFICIENT   - 외화 잔고
│   ├── ASSET_ABOVE_MOVING_AVERAGE    - 이평선 위치
│   └── ASSET_HOLDING_CHECK           - 자산 보유 여부
│
└── ActionBlock (ActionKind)
    ├── TRANSFER_PERCENT_OF_DEPOSIT   - 입금액 비율 이체
    ├── TRANSFER_FIXED_AMOUNT         - 고정 금액 이체
    ├── BUY_ASSET_MARKET              - 시장가 매수
    ├── SELL_ASSET_MARKET             - 시장가 매도
    ├── EXCHANGE_CURRENCY             - 환전
    ├── SEND_NOTIFICATION             - 알림 발송
    └── LOG_ERROR                     - 오류 기록
```

## 블록 실행 흐름

```
TriggerEvent 발생
    └─► TriggerBlock 매칭 확인
            └─► children 순서대로 평가
                    ├─► ConditionBlock
                    │       ├─► IF 조건 평가
                    │       │       └─► true: children 실행
                    │       ├─► ELSE-IF 순서대로 평가
                    │       └─► ELSE: elseBranch 실행
                    └─► ActionBlock
                            └─► ActionExecutor.execute()
```

## NLP 변환 흐름

```
사용자 자연어 입력
    └─► NLPService.convertToBlocks()
            └─► Claude API (claude-sonnet-4-6)
                    ├─► System Prompt: 블록 타입 정의 + 변환 규칙
                    └─► 응답: JSON 블록 구조
                            └─► Block 모델로 파싱
                                    └─► BlockEditorScreen 렌더링
```

## 백테스팅 흐름

```
BacktestConfig (기간, 초기자본, 벤치마크)
    └─► BacktestEngine.runBacktest()
            ├─► HistoricalDataRepository.fetchHistoricalData()
            ├─► 날별 TriggerEvent 생성
            ├─► BlockEngine으로 시뮬레이션 실행 (dryRun=true)
            ├─► SimulatedPortfolio 업데이트
            └─► 통계 계산
                    ├─► 총/연 수익률
                    ├─► MDD (최대 낙폭)
                    ├─► 샤프/소르티노/칼마 비율
                    └─► 거래 통계
```

## API 연동 계획

| 기능 | 개발 | 실제 서비스 |
|------|------|------------|
| 자연어 변환 | Claude API | Claude API |
| 국내 주식 가격 | Mock | KIS Developers API |
| 해외 주식 가격 | Mock | Yahoo Finance / Alpha Vantage |
| 과거 데이터 | Mock (랜덤 시뮬레이션) | Alpha Vantage |
| 은행 계좌 연동 | Mock | 오픈뱅킹 API |
| 증권 계좌 연동 | Mock | 증권사 OpenAPI |
| 커뮤니티 백엔드 | Mock | Firebase / 자체 서버 |
| 실거래 실행 | Mock | 증권사 API |

## 확장 예정 블록 타입
- **Trigger**: 뉴스 감성 분석, RSI/MACD 기술적 지표, 환율 변동
- **Condition**: 포트폴리오 총 수익률 체크, 섹터별 비중 확인
- **Action**: 지정가 주문, OCO 주문, 목표가 알림

## 파일 구조
```
app/src/main/java/com/amsolution/
├── data/
│   ├── models/          # Block, Algorithm, BacktestResult 등
│   └── repository/      # Repository 인터페이스
├── di/                  # Hilt 의존성 주입 모듈
├── engine/
│   ├── block/           # BlockEngine, 실행 컨텍스트
│   ├── nlp/             # NLPService (Claude API)
│   └── backtest/        # BacktestEngine
├── ui/
│   ├── components/blocks/ # BlockCard 컴포넌트
│   ├── screens/
│   │   ├── home/        # 홈 화면
│   │   ├── editor/      # 블록 에디터
│   │   ├── backtest/    # 백테스트
│   │   └── market/      # 코드 마켓
│   └── theme/           # Material 3 테마
├── MainActivity.kt
└── AMSolutionApp.kt
```
