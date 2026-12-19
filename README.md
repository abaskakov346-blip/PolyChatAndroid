# PolyChat (Android)

Android-приложение для чата с ИИ-персонажами (аналог Polybuzz/Poly.AI), **без рекламы и без ограничений**.

## Возможности
- Список персонажей и личные чаты
- Создание / редактирование / удаление своих персонажей
- Настройка имени, описания, характера, приветствия и системных инструкций
- История чатов сохраняется локально (Room)
- Подключение к любому **OpenAI-совместимому API** (OpenAI, OpenRouter, LM Studio, Ollama и др.)
- Без рекламы, без платных лимитов, без подписок

## Как собрать
1. Открой папку `PolyChatAndroid` в **Android Studio** (Hedgehog+ / Koala+).
2. Дождись синхронизации Gradle.
3. Запусти на устройстве или эмуляторе (minSdk 26).

Если Gradle wrapper jar отсутствует, Android Studio предложит использовать локальный Gradle или сгенерировать wrapper (Gradle > Wrapper).

Сборка из командной строки (если установлен Gradle):
```bash
gradle wrapper
./gradlew assembleDebug
```

## Настройка ИИ
В приложении открой **Настройки** (иконка шестерёнки) и укажи:
- **Base URL** — базовый URL API
- **API ключ** — ключ доступа
- **Модель** — имя модели

Примеры:
- OpenAI: `https://api.openai.com/v1/` , модель `gpt-4o-mini`
- OpenRouter: `https://openrouter.ai/api/v1/` , модель `openai/gpt-4o-mini`
- Ollama (на эмуляторе): `http://10.0.2.2:11434/v1/` , модель `llama3.1`

## Структура
- `app/src/main/java/com/polychat/app/` — UI (Jetpack Compose) и экраны
- `app/src/main/java/com/polychat/app/data/` — Room, DataStore, API-клиент, репозиторий
- `app/build.gradle.kts` — зависимости

## Примечания
- Ключ API хранится локально в DataStore на устройстве.
- Ответы генерируются выбранной вами моделью; приложение только отправляет запросы к указанному API.
