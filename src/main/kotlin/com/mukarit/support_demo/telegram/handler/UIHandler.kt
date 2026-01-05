package com.mukarit.support_demo.telegram.handler

import com.mukarit.support_demo.enums.Lang
import com.mukarit.support_demo.enums.OperatorStatus
import com.mukarit.support_demo.enums.Role
import com.mukarit.support_demo.service.MessageSourceService
import com.mukarit.support_demo.service.OperatorService
import com.mukarit.support_demo.service.UserService
import com.mukarit.support_demo.telegram.keyboard.KeyboardFactory
import org.springframework.context.annotation.Lazy
import org.springframework.stereotype.Component
import org.telegram.telegrambots.meta.api.methods.BotApiMethod
import org.telegram.telegrambots.meta.api.methods.send.SendDocument
import org.telegram.telegrambots.meta.api.methods.send.SendMessage
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto
import org.telegram.telegrambots.meta.api.methods.send.SendSticker
import org.telegram.telegrambots.meta.api.methods.send.SendVoice
import org.telegram.telegrambots.meta.api.objects.Message
import org.telegram.telegrambots.meta.bots.AbsSender
import org.telegram.telegrambots.meta.exceptions.TelegramApiException
import java.io.Serializable

@Component
class UIHandler(
    private val userService: UserService,
    private val operatorService: OperatorService,
    private val messageSourceService: MessageSourceService,
    private val keyboardFactory: KeyboardFactory,
    @Lazy private val bot: AbsSender
) {

    fun sendMessage(chatId: Long, text: String) {
        val message = SendMessage.builder()
            .chatId(chatId.toString())
            .text(text)
            .build()
        execute(message)
    }

    fun welcomeUser(chatId: Long, lang: Lang, role: Role) {
        val keyboard = when (role) {
            Role.USER -> keyboardFactory.userMainKeyboard(lang)
            Role.ADMIN -> keyboardFactory.adminMainKeyboard(lang)
            Role.OPERATOR -> {
                val operatorStatus = operatorService.getOperatorInfo(chatId).status
                when (operatorStatus) {
                    OperatorStatus.ONLINE -> keyboardFactory.operatorOnlineKeyboard(lang)
                    OperatorStatus.BUSY -> keyboardFactory.activeChatKeyboard(lang)
                    else -> keyboardFactory.operatorOfflineKeyboard(lang)
                }
            }
        }
        val name = userService.getUserInfo(chatId).name
        val message = SendMessage.builder()
            .chatId(chatId.toString())
            .text(messageSourceService.getMessage("start.welcome", lang, name))
            .replyMarkup(keyboard)
            .build()
        execute(message)
    }

    fun <T : Serializable?, Method : BotApiMethod<T>?> execute(method: Method): T? {
        return try {
            bot.execute(method)
        } catch (e: TelegramApiException) {
            e.printStackTrace()
            null
        }
    }

    fun execute(sendPhoto: SendPhoto): Message? {
        return try {
            bot.execute(sendPhoto)
        } catch (e: TelegramApiException) {
            e.printStackTrace()
            null
        }
    }

    fun execute(sendDocument: SendDocument): Message? {
        return try {
            bot.execute(sendDocument)
        } catch (e: TelegramApiException) {
            e.printStackTrace()
            null
        }
    }

    fun execute(sendVoice: SendVoice): Message? {
        return try {
            bot.execute(sendVoice)
        } catch (e: TelegramApiException) {
            e.printStackTrace()
            null
        }
    }

    fun execute(sendVideo: org.telegram.telegrambots.meta.api.methods.send.SendVideo): Message? {
        return try {
            bot.execute(sendVideo)
        } catch (e: TelegramApiException) {
            e.printStackTrace()
            null
        }
    }

    fun execute(sendSticker: SendSticker): Message? {
        return try {
            bot.execute(sendSticker)
        } catch (e: TelegramApiException) {
            e.printStackTrace()
            null
        }
    }
}
