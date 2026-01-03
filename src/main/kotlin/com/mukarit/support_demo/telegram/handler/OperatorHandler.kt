package com.mukarit.support_demo.telegram.handler

import com.mukarit.support_demo.enums.Lang
import com.mukarit.support_demo.enums.Role
import com.mukarit.support_demo.service.MessageSourceService
import com.mukarit.support_demo.service.OperatorService
import com.mukarit.support_demo.service.SessionService
import com.mukarit.support_demo.service.UserService
import com.mukarit.support_demo.telegram.keyboard.KeyboardFactory
import org.springframework.stereotype.Component
import org.telegram.telegrambots.meta.api.methods.send.SendMessage

@Component
class OperatorHandler(
    private val userService: UserService,
    private val operatorService: OperatorService,
    private val sessionService: SessionService,
    private val messageSourceService: MessageSourceService,
    private val keyboardFactory: KeyboardFactory,
    private val sessionHandler: SessionHandler,
    private val uiHandler: UIHandler
) {

    fun handleOperatorMessage(chatId: Long, text: String) {
        val lang = userService.getUserInfo(chatId).language
        try {
            when (text) {
                messageSourceService.getMessage("operator.menu.online", lang) -> {
                    operatorService.goOnline(chatId)
                    uiHandler.sendMessage(chatId, messageSourceService.getMessage("operator.status.online", lang))

                    val matchedSession = sessionService.matchmakeAndAssign()
                    if (matchedSession != null) {
                        sessionHandler.notifyUsersOfConnection(matchedSession)
                    } else {
                        val message = SendMessage.builder()
                            .chatId(chatId.toString())
                            .text(messageSourceService.getMessage("operator.no.waiting.users", lang))
                            .replyMarkup(keyboardFactory.operatorOnlineKeyboard(lang))
                            .build()
                        uiHandler.execute(message)
                    }
                }
                messageSourceService.getMessage("operator.menu.offline", lang) -> {
                    operatorService.goOffline(chatId)
                    val message = SendMessage.builder()
                        .chatId(chatId.toString())
                        .text(messageSourceService.getMessage("operator.status.offline", lang))
                        .replyMarkup(keyboardFactory.operatorOfflineKeyboard(lang))
                        .build()
                    uiHandler.execute(message)
                }
                messageSourceService.getMessage("operator.menu.break", lang) -> {
                    operatorService.startBreak(chatId)
                    val message = SendMessage.builder()
                        .chatId(chatId.toString())
                        .text(messageSourceService.getMessage("operator.status.break", lang))
                        .replyMarkup(keyboardFactory.operatorOfflineKeyboard(lang))
                        .build()
                    uiHandler.execute(message)
                }
                messageSourceService.getMessage("operator.menu.languages", lang) -> {
                    val operator = operatorService.getOperatorInfo(chatId)
                    val msg = SendMessage.builder()
                        .chatId(chatId.toString())
                        .text(messageSourceService.getMessage("operator.menu.languages", lang))
                        .replyMarkup(keyboardFactory.operatorLanguageSelectionKeyboard(operator.supportedLanguages))
                        .build()
                    uiHandler.execute(msg)
                }
                messageSourceService.getMessage("operator.menu.stats", lang) -> {
                    val stats = operatorService.getOperatorStatistics(chatId)
                    val message = messageSourceService.getMessage(
                        "operator.stats", lang,
                        stats.totalSessions, stats.closedSessions, String.format("%.2f", stats.rating), stats.status
                    )
                    uiHandler.sendMessage(chatId, message)
                }
                else -> {
                    uiHandler.sendMessage(chatId, messageSourceService.getMessage("message.unknown.command", lang))
                }
            }
        } catch (e: IllegalStateException) {
            uiHandler.sendMessage(chatId, messageSourceService.getMessage("message.error", lang, e.message ?: ""))
        }
    }

    fun handleEndBreak(chatId: Long) {
        try {
            operatorService.goOnline(chatId)
            val lang = userService.getUserInfo(chatId).language
            uiHandler.sendMessage(chatId, messageSourceService.getMessage("operator.status.end.break", lang))
            uiHandler.welcomeUser(chatId, lang, Role.OPERATOR)

            val matched = sessionService.matchmakeAndAssign()
            if (matched != null) {
                sessionHandler.notifyUsersOfConnection(matched)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun handleToggleOperatorLanguage(chatId: Long, messageId: Int, data: String) {
        val langStr = data.substringAfter("toggle_lang_")
        if (langStr == "save") {
            val lang = userService.getUserInfo(chatId).language
            uiHandler.sendMessage(chatId, messageSourceService.getMessage("settings.language.updated", lang))

            val editMarkup = org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup.builder()
                .chatId(chatId.toString())
                .messageId(messageId)
                .replyMarkup(null)
                .build()
            uiHandler.execute(editMarkup)
            return
        }
        val language = Lang.valueOf(langStr)

        try {
            val operator = operatorService.getOperatorInfo(chatId)
            if (operator.supportedLanguages.contains(language)) {
                operatorService.removeLanguage(chatId, language)
            } else {
                operatorService.addLanguage(chatId, language)
            }

            val updatedOperator = operatorService.getOperatorInfo(chatId)

            val editMarkup = org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup.builder()
                .chatId(chatId.toString())
                .messageId(messageId)
                .replyMarkup(keyboardFactory.operatorLanguageSelectionKeyboard(updatedOperator.supportedLanguages))
                .build()

            uiHandler.execute(editMarkup)
        } catch (e: Exception) {
            val lang = userService.getUserInfo(chatId).language
            uiHandler.sendMessage(chatId, messageSourceService.getMessage("message.error", lang, e.message ?: ""))
        }
    }
}
