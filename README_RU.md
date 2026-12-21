# ByeDPI Client — диагностическая версия

Проект для Android 8.0+ (включая Android 16). Это диагностическое приложение, а не DPI-bypass/VPN-клиент.

## Что умеет
- Проверяет DNS-разрешение `youtube.com`, `www.youtube.com` и `googlevideo.com`.
- Проверяет HTTPS-доступность YouTube.
- Показывает HTTP-код и время ответа.
- Не требует root и не перехватывает трафик.

## Сборка APK
1. Установите Android Studio с Android SDK Platform 36.
2. Откройте папку проекта `ByeDPI_Client_Source`.
3. Дождитесь синхронизации Gradle.
4. Выберите **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. APK появится в `app/build/outputs/apk/debug/app-debug.apk`.

Для сборки требуется интернет, чтобы Gradle загрузил Android Gradle Plugin и Kotlin plugin.

## Ограничения
Приложение не изменяет DNS-сервер устройства, не создаёт VPN-туннель и не обходит блокировки. Проверки могут не сработать в сетях, где ограничен сам DNS или HTTPS.
