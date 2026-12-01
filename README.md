# FCC Chat

App Android (Kotlin + Jetpack Compose) de chat que fala direto com provedores de IA
compatíveis com a API OpenAI (NVIDIA NIM, OpenRouter, Groq, Gemini, Cerebras etc.),
sem servidor intermediário. Você cola suas próprias chaves de API.

Inspirado no projeto Free Claude Code (https://github.com/Alishahryar1/free-claude-code,
AGPL-3.0): catálogo de provedores, várias chaves por provedor, fallback automático
entre chaves e provedores. Reimplementação própria em Kotlin.

Build: o workflow `.github/workflows/build.yml` gera o APK debug (aba Actions > artifact).
