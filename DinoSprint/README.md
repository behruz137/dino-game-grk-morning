# Dino Sprint 🦖

Оригинальная 2D-игра для Android. Динозавр бежит по пустыне, перепрыгивает
кактусы, камни и брёвна, собирает янтарь. Скорость постепенно растёт.

- Android 6.0 (API 23) и новее, горизонтальный экран.
- Управление одним касанием: старт, прыжок, повтор. Кнопка паузы справа сверху.
- Янтарь приносит 30 дополнительных очков.
- Лучший результат хранится на устройстве.
- Интернет, регистрация, реклама и сторонние библиотеки во время игры не нужны.
- Графика рисуется с помощью Android Canvas; всё необходимое находится в исходниках.

## Получить APK через GitHub

1. Распакуйте архив и откройте папку `DinoSprint`.
2. На GitHub создайте новый пустой репозиторий, например `dino-sprint`.
   Не добавляйте README, .gitignore или лицензию при создании: они могут создать
   отдельный начальный коммит.
3. Откройте PowerShell или Git Bash в папке `DinoSprint`, где лежат
   `settings.gradle`, `app` и `.github`. Выполните команды:

   ```bash
   git init
   git add .
   git commit -m "Initial Dino Sprint game"
   git branch -M main
   git remote add origin https://github.com/YOUR-USERNAME/dino-sprint.git
   git push -u origin main
   ```

   Замените `YOUR-USERNAME` на ваш логин GitHub, а имя репозитория — на ваше.
   Если Git попросит авторизоваться, выполните обычный вход в GitHub.

4. Откройте вкладку **Actions** своего репозитория. Workflow
   **Build Dino Sprint APK** запускается после отправки файлов.
   Если Actions выключены, сначала включите их в настройках репозитория.
   Можно также выбрать workflow и нажать **Run workflow**.
5. Дождитесь зелёной отметки успешной сборки. Откройте её.
6. Внизу страницы, в разделе **Artifacts**, скачайте **DinoSprint-APK**.
7. Распакуйте скачанный архив — внутри будет `DinoSprint.apk`.
   Это тестовая Android-сборка (debug APK). Для установки используйте
   Android-устройство, на котором вам разрешена установка собственных приложений.

**Важно:** команда `git add .` добавляет скрытую папку `.github` с workflow.
Если загрузить только папку `app`, автоматической сборки не будет. В корне
репозитория должны быть `settings.gradle`, `build.gradle`, `app/`,
`.github/workflows/build-apk.yml`.

## Сборка и тестирование

Workflow использует Java 17, Gradle 8.9, Android Gradle Plugin 8.7.3,
Android SDK 35 и Build Tools 35.0.0. Gradle автоматически настраивается
через GitHub Actions; бинарный Gradle Wrapper для этого не требуется.

Для локальной сборки установите JDK 17, Gradle 8.9 и Android SDK
(платформа 35, Build Tools 35.0.0), настройте ANDROID_HOME и выполните:

```bash
gradle --no-daemon assembleDebug
```

APK будет в `app/build/outputs/apk/debug/app-debug.apk`.

Логику игры можно проверить без Android SDK на Java 17:

```bash
bash tests/run-tests.sh
```

Тест проверяет старт, прыжок, возвращение на землю, запрет второго прыжка
в воздухе, начисление очков, паузу, столкновение, перезапуск, янтарь и
70-секундный забег с ускорением.

## Структура проекта

```text
DinoSprint/
├── .github/workflows/build-apk.yml
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/dinosprint/game/
│       │   ├── MainActivity.java
│       │   ├── GameEngine.java
│       │   └── RunnerView.java
│       └── res/
├── tests/
├── .gitattributes
├── .gitignore
├── build.gradle
├── gradle.properties
├── settings.gradle
└── README.md
```

Проверена чистая Java-логика, но Android SDK отсутствовал в текущей среде,
поэтому сборку APK и запуск на реальном телефоне необходимо проверить
в GitHub Actions и на устройстве. Debug APK подходит для тестирования.
Для публичного релиза потребуется отдельная подписанная release-сборка.
