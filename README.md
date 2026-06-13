# VocaFlow Android

VocaFlow는 카드 스와이프와 타이핑 퀴즈로 영어 단어를 반복 학습하는 Android 앱입니다.

이 폴더는 기존 iPhone용 Swift/UIKit 프로젝트를 Android 네이티브 앱으로 옮기는 작업 공간입니다. 현재 Android 앱은 외부 UI 라이브러리 없이 Java `Activity`, 동적 View 구성, `SharedPreferences` 저장소로 구현되어 Android Studio에서 바로 열 수 있는 구조를 갖습니다.

## 주요 기능

- 빠른 학습 단어장을 선택하고 다음 미완료 세션부터 학습
- 카드 학습: 카드를 탭해 뜻/발음/예문 확인, 위로 스와이프 또는 버튼으로 외움 처리, 아래로 스와이프 또는 버튼으로 다시 보기 처리
- 다시 보기 단어는 같은 세션 큐에 다시 삽입
- 마지막 카드 동작 되돌리기
- 타이핑 퀴즈: 뜻을 직접 입력하고 정답/오답/모르겠음에 따라 학습 상태 기록
- 세션 완료 기록과 연속 학습일 표시
- D-day 이름과 목표일 설정
- CSV 단어장 가져오기
- 단어장 목록, 단어 목록, 빠른 학습 단어장 지정, 커스텀 단어장 이름 변경/삭제
- 학습 기록 초기화

## Android 프로젝트 구조

```text
settings.gradle
build.gradle
app/
  build.gradle
  src/main/
    AndroidManifest.xml
    java/com/vocaflow/android/MainActivity.java
    res/
legacy-ios/
  SwipeWordStudy/
  SwipeWordStudy.xcodeproj/
```

`legacy-ios`에는 마이그레이션 참고용 iPhone 원본 프로젝트가 보관되어 있습니다. Android 앱의 실행 프로젝트는 루트의 Gradle 설정과 `app/` 모듈입니다.

## CSV 형식

```csv
term,meaning,reading,example,exampleMeaning
apple,사과,apple,I eat an apple.,나는 사과를 먹는다.
study,공부하다,study,I study English every day.,나는 매일 영어를 공부한다.
```

필수 컬럼은 `term`, `meaning`, `reading`입니다. `example`, `exampleMeaning`은 선택입니다.

## 개발 환경

- Android Studio
- Android Gradle Plugin 8.7.3
- Compile SDK 35
- Min SDK 23
- Java

## 검증

Android Studio 또는 JDK/Android SDK가 설정된 터미널에서 다음 명령으로 확인합니다.

```powershell
.\scripts\verify-android-project.ps1
gradle testDebugUnitTest
gradle assembleDebug
```

`testDebugUnitTest`는 CSV 파서와 복습 큐 삽입 로직을 검증합니다.

JDK/Gradle이 아직 없는 PC에서는 다음 명령으로 프로젝트 구조와 XML 리소스만 먼저 확인할 수 있습니다.

```powershell
.\scripts\verify-android-project.ps1 -SkipGradle
```

PowerShell 실행 정책으로 막히면 다음처럼 한 번만 우회해서 실행합니다.

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-project.ps1 -SkipGradle
```

Android Studio 밖에서 빌드할 때는 `local.properties.example`을 `local.properties`로 복사한 뒤 `sdk.dir`을 실제 Android SDK 경로로 바꿉니다.

현재 작업 환경에는 Java/Gradle/Android SDK 경로가 설정되어 있지 않아 로컬 빌드는 수행하지 못했습니다. Android Studio에서 이 폴더를 열면 Gradle Sync 후 빌드할 수 있도록 프로젝트 파일을 구성했습니다.
