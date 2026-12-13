# RikkaHub 프로젝트 메모

## 개요
- 네이티브 Android LLM 채팅 클라이언트 (Kotlin + Jetpack Compose, Material 3 Expressive).
- 원본은 중국어 기반 앱이며, 한국어는 기계 번역본이 있어 어색한 표현/오타가 존재함.
- 저장소: https://github.com/rikkahub/rikkahub (클론 위치: `/Users/rlarhsid/Documents/Opencode/rikkahub`, 브랜치 `master`).

## 구조
- Gradle 멀티모듈: `app`(본체), `ai`, `common`, `document`, `material3`, `ui`, `search`, `speech`, `web`, `workspace`, `terminal`.
- 문자열 리소스: `app/src/main/res/values*/strings.xml` (기본 영어 `values/`, 중국어 `values-zh/`, 한국어 `values-ko-rKR/`).
  - `ui`, `oauth`, `search` 모듈도 각자 `values-ko-rKR/strings.xml` 보유.
- 빌드: `./gradlew assembleGithubDebug` 등. (현재 빌드는 하지 말라는 요청 상태.)

## 한국어 번역 검수 (2026-12-13 수행)
`app/src/main/res/values-ko-rKR/strings.xml` 을 영어(`values/`)·중국어(`values-zh/`)와 비교해 수정함.

### 오타
- `즐겨찌기 추가` → `즐겨찾기 추가`
- `가져와졌습니다` → `가져왔습니다`, `가져와지지` → `가져오지지`
- `주사 위치` → `주입 위치` (Injection Position)
- `러북` → `로어북`

### 용어 통일 (전체 치환)
- `공급자`/`공급업체`/`제공자` → `제공업체` (기존 다수결 용어)
- `작업 공간`/`작업공간` → `워크스페이스`
- `애셋` → `에셋`, `레퍼런스` → `참조`
- `긁어오기` → `스크래핑`
- `롤북` → `로어북`
- `Token`(대문자) → `토큰`
- `보조 앱`/`도우미`/`비서` → `어시스턴트`
- `다음 분기` → `다음 브랜치`, `세부정보`/`세부 정보` → `상세`
- `엔드포인팅` → `종료 감지`, `스크린 시간` → `화면 시간`, `Web 서버` → `웹 서버`

### 어색한 기계 번역 수정
- `assistant_page_top_p_warning`, `rikkahub_provider_description`, `permission_local_network_desc`, `export_image_warning`, `setting_asr_configure_step_itn_desc`, `safe_mode_enter_app`, `chat_message_tool_list_memory`, `stats_page_heatmap_more`(더보기→많음) 등.

### 누락 번역 추가
- `assistant_page_local_tools_phone_use_service_stopped`, `assistant_page_local_tools_phone_use_restart_service` (영어에만 존재했음).

### 검수 방법
- Python 스크립트로 XML well-formed 여부, 키별 플레이스홀더(`%s`/`%1$d` 등) 일치, EN-ONLY/KO-ONLY 키를 자동 점검 → 모두 통과.

### 최종 검수 패스 (권한 페이지 추가 후 재검수)
전체 1997개 키 재점검: 키 일치(EN=KO=1997), 중복 없음, 플레이스홀더 일치, 이중 이스케이프 없음, 빈 번역 없음, 연속 중복 단어 없음. KO==EN 37개는 브랜드명/기술용어/플레이스홀더로 전부 의도된 그대로.
신규 문구에서 발견·수정한 것:
- `보고`→`확인하고`(permissions_desc), godmode_desc에 "다만" 추가해 문장 부자연스러움 해소
- `요청 안 함`→`요청하지 않음`, `사용자에게 질문`→`사용자에게 질문하기`
- `화면 시간 도구에서`→`도구가`(주어 명확화)
- `폰 유즈`→`휴대폰 사용`(기존 툴 제목 표기에 통일; 기존 파일은 제목 "휴대폰 사용"과 설명 "Phone Use 도구"가 혼용됨)
- `승인 승인` 중복 오타 2건(godmode_desc, no_tool_approvals) 수정

## 알려진 업스트림 버그 (미수정, 한국어 외 언어에도 존재)
- `setting_page_interaction_notification_settings`의 영어 원본이 `Interaction &amp;amp; Notifications`로 이중 이스케이프되어 UI에 `&amp;`로 표시됨. 한국어는 `&amp;`로 고쳤으나 영어는 그대로임.

## 권한 페이지 + GODMODE (2026-12-13 수행, 미커밋)
설정에서 모든 권한(승인/미승인)을 보고, 맨 아래 GODMODE 토글로 도구 승인을 자동 승인하는 기능 추가.

### 변경 파일
- `data/datastore/Settings.kt`: `godMode: Boolean = false` 필드 추가 (@Serializable 기본값이라 마이그레이션 불필요).
- `RouteActivity.kt`: `Screen.SettingPermission` data object + NavHost `entry` + import 추가.
- `ui/pages/setting/SettingPage.kt`: generalSettings CardGroup에 "권한" 진입 항목 추가 (아이콘 `HugeIcons.Shield01`).
- `ui/pages/setting/SettingPermissionPage.kt` (신규): 권한 페이지 본체.
- `data/ai/tools/ChatToolFactory.kt`: `createTools`에서 `settings.godMode`가 true면 각 툴의 `needsApproval`을 `{ false }`로 감쌈. 단 `ask_user`는 제외(답변을 기다려야 하므로).
- `res/values/strings.xml`, `res/values-ko-rKR/strings.xml`: `setting_page_permissions*`, `setting_permission_page_*` 키 30개 추가.

### 페이지 구성 (CardGroup 섹션)
1. 시스템 권한: 카메라/마이크/알림(API33+)/로컬 네트워크(API37+) — `PermissionTypes.kt`의 기존 상수 재사용, 상태 배지(허용됨/거부됨/요청 안 함), 탭 시 요청.
2. 특수 권한: 사용 액세스(`hasUsageStatsPermission`), 오버레이(`Settings.canDrawOverlays`), 접근성(`isPhoneUseCheckedInSystem`, PhoneUse 지원 시만), 캘린더(READ/WRITE), 모든 파일 접근(`Environment.isExternalStorageManager`, 워크스페이스 있을 때만). 시스템 설정 페이지로 이동, `LifecycleResumeEffect`로 복귀 시 새로고침.
3. 도구 승인: 워크스페이스 툴(오버라이드 반영해 승인 필요한 것만, 워크스페이스 이름은 표시 안 함), MCP 툴(`needsApproval=true`인 것), `calendar_create`. GODMODE 켜지면 전부 "자동 승인" 배지. (초기엔 `ask_user`도 있었으나 사용 요청으로 목록에서 제거 — 단 GODMODE의 자동 승인 제외 동작은 유지.)
4. GODMODE 토글: 페이지 최하단, `switchItem`으로 `vm.updateSettings { it.copy(godMode = it) }`.

### GODMODE 동작 원리
- `AgentLoop.requestApprovals()`가 툴의 `needsApproval`을 호출해 Pending으로 표시 → `ChatToolFactory.createTools`에서 GODMODE면 `needsApproval={ false }`로 감싸면 Pending이 안 되고 즉시 실행됨.
- `ask_user`는 `needsApproval={ true }` 유지 → 계속 Pending → 사용자가 답변(`ToolApprovalState.Answered`)해야 진행. GODMODE로 자동 승인하면 `execute`가 에러를 던지므로 반드시 제외. (단, 권한 페이지의 도구 승인 목록과 GODMODE 설명에서는 ask_user를 표시하지 않음 — 사용 요청으로 제거.)

### 빌드/설치 시 필요한 로컬 셋업 (저장소에 없음)
- `local.properties`: `sdk.dir=/Users/rlarhsid/Library/Android/sdk` (없으면 빌드 실패).
- `app/google-services.json`: 구글 서비스 플러그인이 요구. 더미 생성함. 디버그 빌드는 패키지명 접미사 `.debug`를 쓰므로 `me.rerere.rikkahub`와 `me.rerere.rikkahub.debug` 두 클라이언트 항목 필요.
- 설치: `adb install -r app/build/outputs/apk/github/debug/app-github-arm64-v8a-debug.apk`. 설치 기기(모두 arm64): Samsung A024/Metroid, Galaxy S24 Ultra/SM-S928N(시리얼 `R3CX10TK72K`, 2026-12-13 설치). S24 Ultra에는 릴리스 버전(`me.rerere.rikkahub`)도 함께 설치되어 있음.

### 깃허브 레포 (2026-12-13 생성) — 공개 포크
- 최종: **공개 포크** https://github.com/creveld/rikkahub (계정 `creveld`, 기본 브랜치 `master`, `fork=true`, `parent=rikkahub/rikkahub`). 원본 포크 목록에도 뜸.
- 리모트: `origin` = 내 포크(creveld/rikkahub), `upstream` = 원본(rikkahub/rikkahub). `master`는 `origin/master` 추적.
- 원본 업데이트 병합: `git fetch upstream && git merge upstream/master` (또는 GitHub의 Sync fork 버튼).
- push 커밋: `2e73f8f6` (권한 페이지 + GODMODE + 번역 검수 + 디버그 배너 제거). 원본 HEAD `077924ae`의 직계 자식이라 fast-forward로 올라감.

#### 비공개 ↔ 포크 링크 트레이드오프 (중요)
- 공개 레포를 포크하면 기본이 공개 포크. 이를 비공개로 바꾸면(`gh repo edit --visibility private --accept-visibility-change-consequences`) GitHub이 포크 네트워크에서 **분리**시킴(`isFork=false`, `parent=null`). 즉 공개 원본의 포크는 비공개와 포크 링크를 동시 보유 불가.
- 사용자는 최종적으로 **공개 포크**를 선택함. 비공개로 바꿨다가 다시 삭제·재포크해 공개 포크로 되돌림.

#### 인증 과정 (계정 문제)
- 기존 계정 `rlarhsid`는 정지(suspended)되어 사용 불가 → 로그아웃. 새 계정 `creveld`로 디바이스 코드 방식 로그인.
- 필요 스코프를 순차 추가 인증: `workflow`(워크플로우 파일 push용), `delete_repo`(임시 레포 삭제용). `gh auth setup-git`으로 git HTTPS 인증 구성.
- 이름 충돌로 포크가 `rikkahub-1`로 생겼다가 정리 과정 중 삭제됨. 최종적으로 `creveld/rikkahub` 하나만 남음.

### 후속 수정 (2026-12-13, 사용 요청)
- 앱 최상단 디버그 배너(`[开发模式]`, `BuildConfig.DEBUG` 블록) 제거 — `RouteActivity.kt`.
- 권한 페이지 도구 승인 목록에서 "사용자에게 질문하기"(ask_user) 항목 제거, GODMODE 설명에서 "다만 사용자에게 하는 질문은..." 문장 제거(EN/KO). 미사용 문자열 `setting_permission_page_ask_user`와 `Chat01` import도 정리.
- 워크스페이스 도구 항목의 워크스페이스 이름(subtitle) 제거.
- `SettingPermissionPage.kt` 컴파일 버그 수정: GODMODE 토글 `onCheckedChange` 람다의 `it`가 내부 `updateSettings` 람다의 `Settings`로 섀도잉되어 타입 불일치 → `{ checked -> ... it.copy(godMode = checked) }`로 수정.

### 검증
- 양쪽 strings.xml XML well-formed, 키 중복 없음, 페이지가 참조하는 키 모두 EN/KO에 존재. 최종 검수 패스서 신규 문구의 오타("승인 승인" 2건)·표기 불일치("폰 유즈"→"휴대폰 사용")·부자연스러운 표현 수정.
- 사용 아이콘이 hugeicons 라이브러리에서 `HugeIcons.*` 확장 프로퍼티로 존재함을 javap로 확인.
- 빌드 성공(`assembleGithubDebug`) 후 `adb install -r`로 Samsung A024에 설치 완료. 컴파일 오류 1건(람다 `it` 섀도잉)을 빌드가 잡아 수정함.
