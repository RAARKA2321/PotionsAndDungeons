$ErrorActionPreference = 'Stop'
function Connect-ReportBot {
    $secret = Read-Host 'Вставьте токен нового бота от @BotFather (ввод скрыт)' -AsSecureString
    try {
        $token = ([System.Net.NetworkCredential]::new('', $secret)).Password.Trim()
        if ($token -notmatch '^[0-9]+:[a-zA-Z0-9_-]+$') { throw 'token' }
        $api = "https://api.telegram.org/bot$token"
        $bot = (Invoke-RestMethod -Method Post -Uri "$api/getMe" -TimeoutSec 15).result
        $code = 'start-' + [guid]::NewGuid().ToString('N').Substring(0,10)
        Write-Host "Откройте личный чат с @$($bot.username), нажмите Старт и отправьте сообщение"
        Write-Host $code -ForegroundColor Cyan
        Start-Process "https://t.me/$($bot.username)"
        [void](Read-Host 'После отправки нажмите Enter')
        $updates = (Invoke-RestMethod -Method Post -Uri "$api/getUpdates" -TimeoutSec 15).result
        $ids = @($updates | Where-Object {
            $_.message.chat.type -eq 'private' -and $_.message.text -ceq $code
        } | ForEach-Object { [string]$_.message.chat.id } | Sort-Object -Unique)
        if ($ids.Count -ne 1) {
            Write-Host 'Не найден однозначный ответ. Проверьте код и повторите с новым ботом без webhook.'
            return
        }
        $id = $ids[0]
        Write-Host "TELEGRAM_CHAT_ID = $id"
        Write-Host 'В Render добавьте TELEGRAM_CHAT_ID (число выше) и TELEGRAM_BOT_TOKEN (токен от @BotFather).'
        Write-Host 'Сохраните настройки и запустите сборку последнего коммита relay-hosting.'
    } catch {
        Write-Host 'Проверьте токен и доступ к Telegram Bot API. Используйте отдельного бота без webhook.'
    } finally {
        $token = $null
        $api = $null
        $secret.Dispose()
    }
}
Connect-ReportBot
[void](Read-Host 'Enter для закрытия')
