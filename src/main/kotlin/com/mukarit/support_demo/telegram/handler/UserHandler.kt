package com.mukarit.support_demo.telegram.handler

import com.mukarit.support_demo.dto.CreateSessionRequest
import com.mukarit.support_demo.enums.Lang
import com.mukarit.support_demo.service.MessageSourceService
import com.mukarit.support_demo.service.SessionService
import com.mukarit.support_demo.service.UserService
import com.mukarit.support_demo.telegram.keyboard.KeyboardFactory
import org.springframework.stereotype.Component
import org.telegram.telegrambots.meta.api.methods.send.SendMessage

@Component
class UserHandler(
    private val userService: UserService,
    private val sessionService: SessionService,
    private val messageSourceService: MessageSourceService,
    private val keyboardFactory: KeyboardFactory,
    private val sessionHandler: SessionHandler,
    private val uiHandler: UIHandler
) {

    fun handleUserMessage(chatId: Long, text: String) {
        val lang = userService.getUserInfo(chatId).language
        when (text) {
            messageSourceService.getMessage("user.menu.support", lang) -> {
                requestSupport(chatId, lang)
            }
            messageSourceService.getMessage("user.menu.history", lang) -> {
                val history = sessionService.getUserSessionHistory(chatId)
                if (history.isEmpty()) {
                    uiHandler.sendMessage(chatId, messageSourceService.getMessage("session.history.empty", lang))
                }
                else {
                    val historyText = history.joinToString("\n\n") {
                        messageSourceService.getMessage("session.history.item", lang, it.id, it.status, it.operatorName ?: "N/A", it.rating ?: "N/A")
                    }
                    uiHandler.sendMessage(chatId, historyText)
                }
            }
            messageSourceService.getMessage("user.menu.settings", lang) -> {
                val msg = SendMessage.builder()
                    .chatId(chatId.toString())
                    .text(messageSourceService.getMessage("start.select.language", lang))
                    .replyMarkup(keyboardFactory.languageSelectionKeyboard())
                    .build()
                uiHandler.execute(msg)
            }
            else -> {
                uiHandler.sendMessage(chatId, messageSourceService.getMessage("message.unknown.command", lang))
            }
        }
    }

    fun handleRating(chatId: Long, data: String, messageId: Int) {
        val parts = data.split("_")
        if (parts.size != 3) return
        val sessionId = parts[1].toLong()
        val rating = parts[2].toInt()

        try {
            sessionService.rateOperator(sessionId, rating, "No feedback via buttons")
            val lang = userService.getUserInfo(chatId).language
            uiHandler.sendMessage(chatId, messageSourceService.getMessage("session.thanks", lang, rating))

            val editMarkup = org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup.builder()
                .chatId(chatId.toString())
                .messageId(messageId)
                .replyMarkup(null)
                .build()
            uiHandler.execute(editMarkup)
        }
        catch (e: Exception) {
            val lang = userService.getUserInfo(chatId).language
            uiHandler.sendMessage(chatId, messageSourceService.getMessage("message.error", lang, e.message ?: ""))
        }
    }

    private fun requestSupport(chatId: Long, lang: Lang) {
        try {
            sessionService.createSession(CreateSessionRequest(chatId, lang))
            val matchedSession = sessionService.matchmakeAndAssign()

            if (matchedSession != null) {
                sessionHandler.notifyUsersOfConnection(matchedSession)
            }
            else {
                val message = messageSourceService.getMessage("session.wait", lang)
                val waitingMessage = SendMessage.builder()
                    .chatId(chatId.toString())
                    .text(message)
                    .replyMarkup(keyboardFactory.activeChatKeyboard(lang))
                    .build()
                uiHandler.execute(waitingMessage)
            }
        }
        catch (e: IllegalStateException) {
            uiHandler.sendMessage(chatId, messageSourceService.getMessage("message.error", lang, e.message ?: ""))
        }
    }
}
