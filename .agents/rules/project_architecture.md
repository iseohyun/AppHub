# AppHub 프로젝트 결정 사항

결정일: 2026-12-18

| 항목 | 결정 |
| :--- | :--- |
| 앱 이름 · 패키지 | 「앱 허브」 · `com.iseohyun.hub`, minSdk 26 |
| 화면 | Kotlin + Jetpack Compose(Material 3), 화면 글은 한국어. 네이티브 앱용 Common GUI가 없어 TakeYourMark와 같은 카드 모양을 따른다 |
| 외부 라이브러리 | 더하지 않는다. 네트워크는 `HttpURLConnection`, JSON은 `org.json` |
| 목록 위치 | `https://iseohyun.com/apps/apps.json` (`C:\git\html\apps\apps.json`) |
| APK 위치 | 각 앱 저장소의 GitHub Releases, 파일 이름 `<저장소>-<versionName>.apk`, 태그 `v<versionName>` |
| 무결성 | 목록의 SHA-256과 받은 APK가 다르면 설치하지 않는다. https 아닌 주소로 넘어가면 멈춘다 |
| 서명 | 모든 앱이 같은 릴리스 키. 값은 사용자 `~/.gradle/gradle.properties`의 `ISEOHYUN_RELEASE_*`, 키 파일은 `%USERPROFILE%\.android-release\` (저장소 밖) |
| 버전 | `versionCode`는 배포마다 1씩 올리고, `versionName`은 SemVer. 웹앱용 캐시 버스팅 체계는 해당 없음 |
| 배포 순서 | assembleRelease → `tools/publish-apk.ps1` → `gh release create` → html 저장소에서 apps.json 커밋 · 푸시. 푸시와 Release 생성은 사용자가 요청할 때만 |
