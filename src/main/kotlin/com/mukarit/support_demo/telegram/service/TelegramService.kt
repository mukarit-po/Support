package com.mukarit.support_demo.telegram.service

import com.mukarit.support_demo.enums.Lang
import com.mukarit.support_demo.enums.Role
import com.mukarit.support_demo.enums.UserStatus
import com.mukarit.support_demo.service.MessageSourceService
import com.mukarit.support_demo.service.SessionService
import com.mukarit.support_demo.service.UserService
import com.mukarit.support_demo.telegram.handler.*
import org.springframework.stereotype.Service
import org.telegram.telegrambots.meta.api.objects.Update
import org.telegram.telegrambots.meta.api.objects.User as TelegramUser

@Service
open class TelegramService(
    private val userService: UserService,
    private val sessionService: SessionService,
    private val messageSourceService: MessageSourceService,
    private val registrationHandler: RegistrationHandler,
    private val sessionHandler: SessionHandler,
    private val userHandler: UserHandler,
    private val operatorHandler: OperatorHandler,
    private val adminHandler: AdminHandler,
    private val uiHandler: UIHandler
) {
    private val logger = org.slf4j.LoggerFactory.getLogger(TelegramService::class.java)

    fun handle(update: Update) {
        try {
            when {
                update.hasCallbackQuery() -> handleCallbackQuery(update)
                update.hasEditedMessage() -> handleEditedMessage(update)
                update.hasMessage() && update.message.hasContact() -> handleContact(update)
                update.hasMessage() -> handleMessage(update)
            }
        } catch (e: Exception) {
            logger.error("Error handling update: ${e.message}", e)
            val chatId = update.message?.chatId ?: update.callbackQuery?.message?.chatId ?: update.editedMessage?.chatId
            if (chatId != null) {
                val language = try {
                    if (userService.isUserExists(chatId)) {
                        userService.getUserInfo(chatId).language
                    } else {
                        Lang.UZ
                    }
                } catch (_: Exception) {
                    Lang.UZ
                }
                uiHandler.sendMessage(chatId, messageSourceService.getMessage("message.error", language, e.message ?: ""))
            }
        }
    }

    private fun handleEditedMessage(update: Update) {
        val editedMessage = update.editedMessage ?: return
        val chatId = editedMessage.chatId

        val activeUserSession = sessionService.getUserActiveSession(chatId)
        if (activeUserSession != null) {
            sessionHandler.handleEditedMessage(chatId, update, activeUserSession)
            return
        }

        val activeOperatorSession = sessionService.getOperatorActiveSession(chatId)
        if (activeOperatorSession != null) {
            sessionHandler.handleEditedMessage(chatId, update, activeOperatorSession)
            return
        }
    }

    private fun handleCallbackQuery(update: Update) {
        val callbackQuery = update.callbackQuery ?: return
        val chatId = callbackQuery.message.chatId
        val data = callbackQuery.data ?: return

        when {
            data.startsWith("lang_") -> {
                registrationHandler.handleLanguageSelection(chatId, data) { language ->
                    if (userService.isUserExists(chatId)) {
                        userService.updateLanguage(chatId, language)
                        uiHandler.sendMessage(chatId, messageSourceService.getMessage("settings.language.updated", language))
                        val userInfo = userService.getUserInfo(chatId)
                        uiHandler.welcomeUser(chatId, language, userInfo.role)
                    }
                }
            }
            data.startsWith("rate_") -> userHandler.handleRating(chatId, data, callbackQuery.message.messageId)
            data == "end_break" -> operatorHandler.handleEndBreak(chatId)
            data.startsWith("toggle_lang_") -> {
                val messageId = callbackQuery.message.messageId
                operatorHandler.handleToggleOperatorLanguage(chatId, messageId, data)
            }
        }

        try {
            uiHandler.execute(
                org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery.builder()
                    .callbackQueryId(callbackQuery.id)
                    .build()
            )
        } catch (e: Exception) {
            logger.error("Error answering callback query: ${e.message}", e)
        }
    }

    private fun handleMessage(update: Update) {
        val message = update.message ?: return
        val chatId = message.chatId
        val text = if (message.hasText()) message.text else null
        val user = message.from ?: return

        if (registrationHandler.isRegistering(chatId) && text != null) {
            registrationHandler.handleRegistrationMessage(chatId, text) { language, role ->
                uiHandler.welcomeUser(chatId, language, role)
            }
            return
        }

        if (text == "/start") {
            handleStartCommand(chatId, user)
            return
        }

        val userInfo = try {
            userService.getUserInfo(chatId)
        } catch (e: Exception) {
            registrationHandler.startRegistration(chatId, user)
            return
        }

        val activeUserSession = sessionService.getUserActiveSession(chatId)
        if (activeUserSession != null) {
            sessionHandler.handleUserSessionMessage(chatId, update, activeUserSession)
            return
        }

        val activeOperatorSession = sessionService.getOperatorActiveSession(chatId)
        if (activeOperatorSession != null) {
            sessionHandler.handleOperatorSessionMessage(chatId, update, activeOperatorSession)
            return
        }

        // If no active session and no text, just return.
        // This prevents unknown commands from being processed for non-text messages outside a session.
        if (text == null) return

        when (userInfo.role) {
            Role.ADMIN -> adminHandler.handleAdminMessage(chatId, text)
            Role.OPERATOR -> operatorHandler.handleOperatorMessage(chatId, text)
            Role.USER -> userHandler.handleUserMessage(chatId, text)
        }
    }

    private fun handleContact(update: Update) {
        val message = update.message ?: return
        val chatId = message.chatId
        val contact = message.contact ?: return

        registrationHandler.handleContact(chatId, contact.phoneNumber) { language, role ->
            uiHandler.welcomeUser(chatId, language, role)
        }
    }

    private fun handleStartCommand(chatId: Long, user: TelegramUser) {
        registrationHandler.clearRegistration(chatId)

        if (userService.isUserExists(chatId)) {
            val userInfo = userService.getUserInfo(chatId)
            if (userInfo.status == UserStatus.BLOCKED) {
                uiHandler.sendMessage(chatId, messageSourceService.getMessage("start.blocked", userInfo.language))
                return
            }
            uiHandler.welcomeUser(chatId, userInfo.language, userInfo.role)
        } else {
            registrationHandler.startRegistration(chatId, user)
        }
    }
}
