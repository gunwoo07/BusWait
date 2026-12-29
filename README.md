# BusAlert13

서울 마을버스 **동작13 대방역 방면**에서 선택한 차량이 지정한 정류장에 정차하거나 그곳을 지나면 알람을 울리는 Android 앱입니다.

## 개발 동기

출근길에 정류장에서 버스를 기다리는 시간을 줄이고 싶었습니다. 버스를 놓치지 않으려고 일찍 나가면 정류장에서 오래 기다리게 되고, 출발 시간을 맞추려면 아침 준비를 하면서도 버스 위치를 몇 번씩 확인해야 했습니다.

그래서 집에서 정류장까지 걸리는 시간을 고려해, 탈 버스가 몇 정거장 앞에 왔을 때 알람을 받도록 만들었습니다. 출근 준비에 집중하다가 알람이 울리면 집을 나설 수 있도록 하는 게 목표였습니다.

## 개발 환경

- Kotlin, Jetpack Compose, Material 3
- JDK 21, Android SDK 36.1
- Android 8.0(API 26) 이상에서 실행

## 빌드 및 테스트

1. Android Studio에서 프로젝트를 엽니다.
2. 공공데이터포털에서 서울특별시 버스위치정보조회 서비스의 인증키를 발급받습니다.
3. 프로젝트 루트의 `local.properties`에 다음 줄을 추가합니다. 값에는 디코딩된 인증키를 따옴표 없이 입력합니다.

   ```properties
   BUS_SERVICE_KEY=YOUR_DECODED_SERVICE_KEY
   ```

4. Gradle 동기화 후 Android Studio에서 앱을 실행합니다. Windows PowerShell에서는 다음 명령으로 단위 테스트와 디버그 빌드를 실행할 수 있습니다.

   ```powershell
   .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
   ```

`local.properties`는 Git에서 제외됩니다. 빌드한 APK에는 인증키가 포함되므로 APK를 공유할 때 주의하세요.

## 개발 기록

[개발 로그 보기](./DEVLOG.md)
