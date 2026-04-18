# if3210-ms1-tubes-2026
Template repository Tugas Besar MAD Milestone #1

## Build Requirements
- Android Studio Hedgehog+ (or compatible)
- JDK 11
- Android SDK (compileSdk 35)

```
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat :app:compileDebugKotlin --no-daemon
```
Use Gradle Wrapper:
`./gradlew assembleDebug` (macOS/Linux)
`gradlew.bat assembleDebug` (Windows)

