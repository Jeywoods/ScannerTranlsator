# ScannerTranslator — правила проекта

## Kotlin: константы и companion object

- Все константы (`const val`, неизменяемые `private val`, `Regex`, `MediaType` и т. п.)
  размещать на верхнем уровне файла, а не внутри класса или `companion object`.
- Не складывать константы в `companion object` класса.
- `companion object` оставлять только для публичной точки входа
  (например, `factory()` у ViewModel) или когда этого требует API.
  Констант внутри `companion object` быть не должно.
- Константы размещать в начале файла после imports, до классов,
  а не в конце файла и не внутри класса.
- Если `companion object` существует только ради констант — удалить его
  и вынести значения наверх.

Пример:

```kotlin
private const val TIMEOUT_MS = 25_000L

class TranslationClient {
    companion object {
        fun create(): TranslationClient = TranslationClient()
    }
}
```
