# ByeDPI Network Check (Android)

Небольшое Android-приложение для диагностики подключения к YouTube и Discord.

## Возможности
- DNS-проверка youtube.com, www.youtube.com, googlevideo.com и discord.com.
- HTTPS-проверка YouTube и Discord.
- Отображение IP-адреса, HTTP-кода и времени ответа.
- Русский интерфейс, Android 8.0+ (API 26+).

## Получить APK
1. Открой вкладку **Actions** этого репозитория.
2. Выбери **Build Android APK** и запусти **Run workflow** (или дождись автоматического запуска после push).
3. Открой завершённый запуск.
4. Внизу страницы в **Artifacts** скачай **ByeDPI-Client-debug**.
5. Распакуй архив — внутри будет `app-debug.apk`.

Сборка выполняется GitHub Actions на Java 17 и Gradle 8.11.1.

## Важно
Это диагностическое приложение. Оно не является VPN, не создаёт туннель, не меняет DNS-настройки телефона и не обходит фильтрацию трафика. Оно лишь показывает результаты стандартных DNS- и HTTPS-проверок.
