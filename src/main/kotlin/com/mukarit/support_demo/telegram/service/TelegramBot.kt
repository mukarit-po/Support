package com.mukarit.support_demo.telegram.service

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Lazy
import org.springframework.stereotype.Component
import org.telegram.telegrambots.bots.TelegramLongPollingBot
import org.telegram.telegrambots.meta.api.objects.Update

@Component
class TelegramBot(
    @Value("\${telegram.bot.token}") private val botToken: String,
    @Lazy private val telegramService: TelegramService
) : TelegramLongPollingBot() {

    override fun getBotToken(): String = botToken

    override fun getBotUsername(): String = "mytestvuebot"

    override fun onUpdateReceived(update: Update) {
        telegramService.handle(update)
    }
}
