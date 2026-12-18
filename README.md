# 앱 허브 (AppHub)

내 안드로이드 앱들을 Play 스토어 없이 설치 · 업데이트하는 허브 앱입니다. 허브 하나만 APK로 직접 설치하면, 나머지 앱은 허브에서 받습니다.

- 패키지: `com.iseohyun.hub` · minSdk 26 (Android 8.0)
- 목록: `https://iseohyun.com/apps/apps.json` (홈페이지 저장소 `C:\git\html`의 `apps/apps.json`)
- APK: 각 앱 저장소의 GitHub Releases

## 동작

| 화면 | 하는 일 |
| :--- | :--- |
| 열 때 · ↻ | 목록을 받고, 폰에 깔린 버전과 비교해 「설치 / 업데이트 / 열기 / 준비 중」을 보여 줍니다. 받지 못하면 마지막으로 받은 목록을 씁니다. |
| 설치 · 업데이트 | APK를 받아 목록의 SHA-256 지문과 맞는지 확인한 뒤 안드로이드 설치기로 넘깁니다. 지문이 다르면 설치하지 않습니다. |
| 설치 허용 | 처음에 「이 출처의 앱 설치 허용」을 켜는 카드가 보입니다. |
| 업데이트 확인 창 | 처음 설치는 늘 사용자가 누릅니다. 허브가 설치한 앱의 업데이트는 Android 12 이상에서 확인 창 없이 진행될 수 있습니다. |
| 허브 자신 | 목록에 허브도 있어서 스스로 업데이트합니다. |

## apps.json 형식

```json
{
  "schema": 1,
  "apps": [
    {
      "packageName": "com.iseohyun.takeyourmark",
      "name": "Take Your Mark",
      "description": "한두 줄 설명",
      "icon": "🏊",
      "versionCode": 2,
      "versionName": "1.1.0",
      "apkUrl": "https://github.com/iseohyun/TakeYourMark/releases/download/v1.1.0/TakeYourMark-1.1.0.apk",
      "sha256": "소문자 16진수 64자",
      "minSdk": 24
    }
  ]
}
```

`apkUrl` 또는 `sha256`이 비어 있으면 「준비 중」으로 보이고 설치 단추가 없습니다.

## 서명 키 (모든 앱 공통)

모든 앱을 **같은 릴리스 키**로 서명해야 업데이트가 이어집니다. 키가 다르면 「서명이 달라 업데이트할 수 없음」이 나오고, 지웠다 다시 깔아야 합니다. 키를 잃어버리면 이미 깔린 앱을 업데이트할 방법이 없으니 꼭 따로 백업하세요.

1. 키 만들기 (한 번만, 비밀번호는 직접 정해 입력):

   ```powershell
   New-Item -ItemType Directory -Force "$env:USERPROFILE\.android-release"
   ```

   ```powershell
   & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$env:USERPROFILE\.android-release\iseohyun-release.jks" -alias iseohyun -keyalg RSA -keysize 4096 -validity 36500
   ```

2. `%USERPROFILE%\.gradle\gradle.properties`에 넣기 (저장소에는 넣지 않음):

   ```properties
   ISEOHYUN_RELEASE_STORE_FILE=C:/Users/<사용자>/.android-release/iseohyun-release.jks
   ISEOHYUN_RELEASE_STORE_PASSWORD=...
   ISEOHYUN_RELEASE_KEY_ALIAS=iseohyun
   ISEOHYUN_RELEASE_KEY_PASSWORD=...
   ```

이 값이 없으면 릴리스 빌드는 서명 없이 만들어지고, 아래 스크립트가 거절합니다.

## 앱 하나를 배포하는 순서

1. 그 앱의 `app/build.gradle.kts`에서 `versionCode`를 올리고 `versionName`을 고칩니다.
2. 릴리스 빌드: 그 프로젝트 폴더에서 `.\gradlew.bat assembleRelease`
3. 목록 고치기:

   ```powershell
   pwsh -File C:\git\AppHub\tools\publish-apk.ps1 -Project C:\git\TakeYourMark -Repo iseohyun/TakeYourMark
   ```

   새 앱이면 `-Name "앱 이름" -Description "설명" -Icon "🎯"`를 더합니다.
4. 스크립트가 보여 주는 `gh release create …`로 APK를 올립니다.
5. 홈페이지 저장소에서 `apps/apps.json`을 커밋 · 푸시합니다. (APK가 먼저 올라가 있어야 합니다)

## 처음 폰에 허브 심기

허브의 GitHub Release에 올린 APK 주소를 폰 브라우저로 열어 설치합니다. 브라우저에 「이 출처 허용」을 한 번 켜야 합니다. 그 뒤부터는 허브에서 모든 앱을 받습니다.

## 새 앱을 목록에 더할 때

- 패키지 이름은 `com.iseohyun.<앱>`으로 정합니다. 배포한 뒤에는 바꿀 수 없습니다.
- 위의 서명 설정 블록(`ISEOHYUN_RELEASE_*`)을 그 앱의 `app/build.gradle.kts`에 똑같이 넣습니다.
- 허브 앱은 고칠 필요가 없습니다. `apps.json`에 한 줄이 더해지면 됩니다.
