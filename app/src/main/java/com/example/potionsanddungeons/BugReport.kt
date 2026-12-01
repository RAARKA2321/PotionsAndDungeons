package com.example.potionsanddungeons

import java.net.URLEncoder

internal fun bugReportUrl(version: String, platform: UpdateTarget?): String {
    val platformName = when (platform) {
        UpdateTarget.ANDROID -> "Android"
        UpdateTarget.WINDOWS -> "Windows"
        null -> "Укажи платформу"
    }
    val description = """
        **Версия игры:** $version
        **Платформа:** $platformName

        ### Что произошло?
        <!-- Кратко опиши ошибку. Можно приложить скриншот. -->

        ### Как повторить?
        <!-- Укажи режим игры и шаги до ошибки. -->

        ### Что должно было произойти?
    """.trimIndent()
    return "$GAME_REPOSITORY_URL/issues/new?body=${URLEncoder.encode(description, Charsets.UTF_8.name())}"
}
