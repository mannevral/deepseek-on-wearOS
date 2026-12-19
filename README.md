# DeepSeek для Wear OS

Компактный клиент web-версии DeepSeek (chat.deepseek.com) с входом в аккаунт — без API-ключей.
Чистый Java, ноль зависимостей, R8 + shrinkResources → APK порядка 50–100 КБ.

## Сборка через GitHub Actions (без ПК)
1. Загрузите содержимое папки в репозиторий GitHub (включая `.github/workflows/build.yml`).
2. Вкладка **Actions → Build APK → Run workflow**.
3. Скачайте артефакт `builds` → `DeepSeekWear.apk`.

## Локально
Откройте в Android Studio и выполните `Build > Build APK` (variant `release`).

## Установка на часы
`adb connect <ip-часов>:<порт>` → `adb install DeepSeekWear.apk`
(Отладка по Wi-Fi: Настройки часов → Для разработчиков).

## Использование
- Первый запуск: войдите по телефону/e-mail и паролю — сессия сохраняется.
- Вход через Google в WebView блокируется Google, используйте пароль.
- Крона/безель — прокрутка, свайп вправо/назад — шаг назад.
- Нужны часы с Wear OS 3+ и установленным WebView.
- Ширина вёрстки настраивается константой `VIEW_W` в `MainActivity.java`.
