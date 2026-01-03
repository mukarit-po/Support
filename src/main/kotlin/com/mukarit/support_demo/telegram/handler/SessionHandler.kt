package com.mukarit.support_demo.telegram.handler

import com.mukarit.support_demo.dto.SendMessageRequest
import com.mukarit.support_demo.dto.SessionResponse
import com.mukarit.support_demo.entity.Session
import com.mukarit.support_demo.enums.Lang
import com.mukarit.support_demo.enums.MessageType
import com.mukarit.support_demo.enums.SenderType
import com.mukarit.support_demo.repository.MessageRepository
import com.mukarit.support_demo.repository.SessionRepository
import com.mukarit.support_demo.service.MessageService
import com.mukarit.support_demo.service.MessageSourceService
import com.mukarit.support_demo.service.SessionService
import com.mukarit.support_demo.service.UserService
import com.mukarit.support_demo.telegram.keyboard.KeyboardFactory
import org.springframework.stereotype.Component
import org.telegram.telegrambots.meta.api.methods.send.SendMessage
import org.telegram.telegrambots.meta.api.objects.Update
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@Component
class SessionHandler(
    private val userService: UserService,
    private val sessionService: SessionService,
    private val messageService: MessageService,
    private val messageSourceService: MessageSourceService,
    private val keyboardFactory: KeyboardFactory,
    private val uiHandler: UIHandler,
    private val sessionRepository: SessionRepository,
    private val messageRepository: MessageRepository
) {
    private val scheduler = Executors.newSingleThreadScheduledExecutor()

    fun handleUserSessionMessage(chatId: Long, update: Update, session: SessionResponse) {
        val user = userService.getUserInfo(chatId)
        val lang = user.language
        val message = update.message
        val text = if (message.hasText()) message.text else null
        val closeSessionText = messageSourceService.getMessage("session.close.button", lang)

        if (text == closeSessionText) {
            closeSession(session.id, chatId, lang)
        } else {
            val operatorChatId = session.operatorChatId ?: return
            forwardMessage(operatorChatId, update, session.id)
        }
    }

    fun handleOperatorSessionMessage(chatId: Long, update: Update, session: SessionResponse) {
        val lang = userService.getUserInfo(chatId).language
        val message = update.message
        val text = if (message.hasText()) message.text else null
        val closeSessionText = messageSourceService.getMessage("session.close.button", lang)

        if (text == closeSessionText) {
            closeSession(session.id, chatId, lang)
        } else {
            val userChatId = session.userChatId
            forwardMessage(userChatId, update, session.id)
        }
    }

    private fun forwardMessage(toChatId: Long, update: Update, sessionId: Long) {
        val message = update.message
        val senderChatId = message.chatId
        val session = sessionRepository.findById(sessionId).orElse(null) ?: return

        var replyToMessageId: Int? = null
        if (message.isReply) {
            val repliedToTelegramId = message.replyToMessage.messageId
            val originalMessage = messageRepository.findBySessionAndTelegramMessageId(session, repliedToTelegramId)
                ?: messageRepository.findBySessionAndForwardedMessageId(session, repliedToTelegramId)

            replyToMessageId = if (originalMessage?.senderChatId == toChatId) {
                originalMessage?.telegramMessageId
            } else {
                originalMessage?.forwardedMessageId
            }
        }

        try {
            when {
                message.hasText() -> {
                    val sendMsg = SendMessage.builder()
                        .chatId(toChatId.toString())
                        .text(message.text)
                        .replyToMessageId(replyToMessageId)
                        .build()
                    val result = uiHandler.execute(sendMsg)

                    val replyToEntity = if (message.isReply) {
                        messageRepository.findBySessionAndTelegramMessageId(session, message.replyToMessage.messageId)
                            ?: messageRepository.findBySessionAndForwardedMessageId(session, message.replyToMessage.messageId)
                    } else null

                    messageService.sendMessage(
                        SendMessageRequest(
                            sessionId = sessionId,
                            senderChatId = senderChatId,
                            text = message.text,
                            messageType = MessageType.TEXT,
                            sender = null,
                            senderType = SenderType.USER, 
                            fileId = null,
                            telegramMessageId = message.messageId,
                            forwardedMessageId = result?.messageId,
                            replyTo = replyToEntity
                        )
                    )
                }
                message.hasPhoto() -> {
                    val photo = message.photo.maxByOrNull { it.fileSize } ?: return
                    val sendPhoto = org.telegram.telegrambots.meta.api.methods.send.SendPhoto.builder()
                        .chatId(toChatId.toString())
                        .photo(org.telegram.telegrambots.meta.api.objects.InputFile(photo.fileId))
                        .caption(message.caption)
                        .replyToMessageId(replyToMessageId)
                        .build()
                    val result = uiHandler.execute(sendPhoto)

                    val replyToEntity = if (message.isReply) {
                        messageRepository.findBySessionAndTelegramMessageId(session, message.replyToMessage.messageId)
                            ?: messageRepository.findBySessionAndForwardedMessageId(session, message.replyToMessage.messageId)
                    } else null

                    messageService.sendMessage(
                        SendMessageRequest(
                            sessionId = sessionId,
                            senderChatId = senderChatId,
                            text = message.caption,
                            messageType = MessageType.PHOTO,
                            sender = null,
                            senderType = SenderType.USER,
                            fileId = photo.fileId,
                            telegramMessageId = message.messageId,
                            forwardedMessageId = result?.messageId,
                            replyTo = replyToEntity
                        )
                    )
                }
                message.hasDocument() -> {
                    val doc = message.document
                    val sendDoc = org.telegram.telegrambots.meta.api.methods.send.SendDocument.builder()
                        .chatId(toChatId.toString())
                        .document(org.telegram.telegrambots.meta.api.objects.InputFile(doc.fileId))
                        .caption(message.caption)
                        .replyToMessageId(replyToMessageId)
                        .build()
                    val result = uiHandler.execute(sendDoc)

                    val replyToEntity = if (message.isReply) {
                        messageRepository.findBySessionAndTelegramMessageId(session, message.replyToMessage.messageId)
                            ?: messageRepository.findBySessionAndForwardedMessageId(session, message.replyToMessage.messageId)
                    } else null

                    messageService.sendMessage(
                        SendMessageRequest(
                            sessionId = sessionId,
                            senderChatId = senderChatId,
                            text = message.caption,
                            messageType = MessageType.DOCUMENT,
                            sender = null,
                            senderType = SenderType.USER,
                            fileId = doc.fileId,
                            telegramMessageId = message.messageId,
                            forwardedMessageId = result?.messageId,
                            replyTo = replyToEntity
                        )
                    )
                }
                message.hasVoice() -> {
                    val voice = message.voice
                    val sendVoice = org.telegram.telegrambots.meta.api.methods.send.SendVoice.builder()
                        .chatId(toChatId.toString())
                        .voice(org.telegram.telegrambots.meta.api.objects.InputFile(voice.fileId))
                        .replyToMessageId(replyToMessageId)
                        .build()
                    val result = uiHandler.execute(sendVoice)

                    val replyToEntity = if (message.isReply) {
                        messageRepository.findBySessionAndTelegramMessageId(session, message.replyToMessage.messageId)
                            ?: messageRepository.findBySessionAndForwardedMessageId(session, message.replyToMessage.messageId)
                    } else null

                    messageService.sendMessage(
                        SendMessageRequest(
                            sessionId = sessionId,
                            senderChatId = senderChatId,
                            text = null,
                            messageType = MessageType.VOICE,
                            sender = null,
                            senderType = SenderType.USER,
                            fileId = voice.fileId,
                            telegramMessageId = message.messageId,
                            forwardedMessageId = result?.messageId,
                            replyTo = replyToEntity
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun handleEditedMessage(chatId: Long, update: Update, session: SessionResponse) {
        val editedMessage = update.editedMessage ?: return
        val sessionEntity = sessionRepository.findById(session.id).orElse(null) ?: return

        val originalMessage = messageRepository.findBySessionAndTelegramMessageId(sessionEntity, editedMessage.messageId) ?: return
        val forwardedMessageId = originalMessage.forwardedMessageId ?: return

        val toChatId = if (originalMessage.senderType == SenderType.USER) {
            sessionEntity.operator?.user?.chatId
        } else {
            sessionEntity.user.chatId
        } ?: return

        try {
            if (editedMessage.hasText()) {
                val editMessageText = org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText.builder()
                    .chatId(toChatId.toString())
                    .messageId(forwardedMessageId)
                    .text(editedMessage.text)
                    .build()
                uiHandler.execute(editMessageText)

                originalMessage.text = editedMessage.text
                messageRepository.save(originalMessage)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun closeSession(sessionId: Long, closerId: Long, lang: Lang) {
        val closedSession = sessionService.closeSession(sessionId, closerId)
        val userChatId = closedSession.userChatId
        val operatorChatId = closedSession.operatorChatId

        val userLang = userService.getUserInfo(userChatId).language
        val userMessage = SendMessage.builder()
            .chatId(userChatId.toString())
            .text(messageSourceService.getMessage("session.closed", userLang))
            .replyMarkup(keyboardFactory.userMainKeyboard(userLang))
            .build()
        uiHandler.execute(userMessage)

        if (operatorChatId != null) {
            val operatorLang = userService.getUserInfo(operatorChatId).language
            val operatorMessage = SendMessage.builder()
                .chatId(operatorChatId.toString())
                .text(messageSourceService.getMessage("session.closed", operatorLang))
                .replyMarkup(keyboardFactory.operatorOnlineKeyboard(operatorLang))
                .build()
            uiHandler.execute(operatorMessage)

            scheduler.schedule({
                val activeSession = sessionService.getUserActiveSession(userChatId)
                if (activeSession == null) {
                    val ratingMessage = SendMessage.builder()
                        .chatId(userChatId.toString())
                        .text(messageSourceService.getMessage("session.rate.operator", userLang))
                        .replyMarkup(keyboardFactory.ratingKeyboard(sessionId))
                        .build()
                    uiHandler.execute(ratingMessage)
                }
            }, 1, TimeUnit.MINUTES)

            val matchedSession = sessionService.matchmakeAndAssign()
            if (matchedSession != null) {
                notifyUsersOfConnection(matchedSession)
            }
        }
    }

    fun notifyUsersOfConnection(session: Session) {
        val user = session.user
        val operator = session.operator ?: return

        val userLang = user.language
        val operatorLang = operator.user.language
        val operatorName = operator.user.name
        val userName = user.name

        val userMessageText = messageSourceService.getMessage("session.started.user", userLang, operatorName)
        val userMessage = SendMessage.builder()
            .chatId(user.chatId.toString())
            .text(userMessageText)
            .replyMarkup(keyboardFactory.activeChatKeyboard(userLang))
            .build()
        uiHandler.execute(userMessage)

        val operatorMessageText = messageSourceService.getMessage("session.started.operator", operatorLang, userName)
        val operatorMessage = SendMessage.builder()
            .chatId(operator.user.chatId.toString())
            .text(operatorMessageText)
            .replyMarkup(keyboardFactory.activeChatKeyboard(operatorLang))
            .build()
        uiHandler.execute(operatorMessage)
    }
}
