# PolyChatAndroid

Android app inspired by Polybuzz-style character chat apps, with **no ads and no built-in limits/subscriptions**.

## What it includes
- Character discovery (Explore) with search and tag filters
- Chats list
- Character creation/editing (name, tagline, persona, greeting, tags, avatar color)
- Local chat history (Room)
- OpenAI-compatible API settings (OpenAI, OpenRouter, LM Studio, Ollama-compatible endpoints, etc.)
- Typing indicator, regenerate last reply, clear chat, delete character

## Build
1. Open `PolyChatAndroid` in Android Studio.
2. Let Gradle sync.
3. Run on device/emulator (minSdk 26).

If Gradle wrapper jar is missing, use Android Studio's Gradle sync or generate a wrapper with a locally installed Gradle.

## API setup (in app Settings)
- **Base URL**: API base URL
- **API key**: provider key
- **Model**: model name

Examples:
- OpenAI: `https://api.openai.com/v1/` , model `gpt-4o-mini`
- OpenRouter: `https://openrouter.ai/api/v1/` , model `openai/gpt-4o-mini`
- Ollama (local): `http://10.0.2.2:11434/v1/` , model `llama3.1`

## Notes
- API settings are stored locally on device (DataStore).
- The app sends messages only to the API endpoint you configure.
- No ads, no paywall, no message limits are implemented by this app.
