package com.mukarit.support_demo.service

import com.mukarit.support_demo.dto.ChatHistoryResponse
import com.mukarit.support_demo.dto.MessageResponse
import com.mukarit.support_demo.dto.MessageStatsResponse
import com.mukarit.support_demo.dto.SendMessageRequest
import com.mukarit.support_demo.entity.Message
import com.mukarit.support_demo.enums.MessageType
import com.mukarit.support_demo.enums.Role
import com.mukarit.support_demo.enums.SenderType
import com.mukarit.support_demo.enums.SessionStatus
import com.mukarit.support_demo.repository.MessageRepository
import com.mukarit.support_demo.repository.OperatorRepository
import com.mukarit.support_demo.repository.SessionRepository
import com.mukarit.support_demo.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Service
open class MessageService(
    private val messageRepository: MessageRepository,
    private val sessionRepository: SessionRepository,
    private val userRepository: UserRepository,
    private val operatorRepository: OperatorRepository
) {

    @Transactional
    open fun sendMessage(request: SendMessageRequest): MessageResponse {
        val session = sessionRepository.findById(request.sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: ${request.sessionId}") }

        if (session.chatStatus != SessionStatus.ACTIVE) {
            throw IllegalStateException("Session is not active. Status: ${session.chatStatus}")
        }

        val sender = userRepository.findByChatId(request.senderChatId)
            ?: throw IllegalArgumentException("User not found: ${request.senderChatId}")

        val isUser = session.user.chatId == request.senderChatId
        val isOperator = session.operator?.user?.chatId == request.senderChatId

        if (!isUser && !isOperator) {
            throw IllegalStateException("Sender is not part of this session")
        }

        val senderType = if (isOperator) SenderType.OPERATOR else SenderType.USER

        val message = Message(
            sender = sender,
            senderType = senderType,
            session = session,
            text = request.text,
            messageType = request.messageType,
            telegramMessageId = request.telegramMessageId,
            forwardedMessageId = request.forwardedMessageId,
            replyTo = request.replyTo
        )

        val saved = messageRepository.save(message)

        return MessageResponse.from(saved, sender.name)
    }

    fun sendTextMessage(
        sessionId: Long,
        senderChatId: Long,
        text: String
    ): MessageResponse {
        val request = SendMessageRequest(
            sessionId = sessionId,
            senderChatId = senderChatId,
            text = text,
            messageType = MessageType.TEXT,
            fileId = null
        )
        return sendMessage(request)
    }

    fun sendPhoto(
        sessionId: Long,
        senderChatId: Long,
        fileId: String,
        caption: String? = null
    ): MessageResponse {
        val request = SendMessageRequest(
            sessionId = sessionId,
            senderChatId = senderChatId,
            text = caption,
            messageType = MessageType.PHOTO,
            fileId = fileId,
        )
        return sendMessage(request)
    }

    fun sendDocument(
        sessionId: Long,
        senderChatId: Long,
        fileId: String,
        fileName: String? = null
    ): MessageResponse {
        val request = SendMessageRequest(
            sessionId = sessionId,
            senderChatId = senderChatId,
            text = fileName,
            fileId = fileId,
            messageType = MessageType.DOCUMENT
        )
        return sendMessage(request)
    }

    fun sendVoice(
        sessionId: Long,
        senderChatId: Long,
        fileId: String
    ): MessageResponse {
        val request = SendMessageRequest(
            sessionId = sessionId,
            senderChatId = senderChatId,
            fileId = fileId,
            messageType = MessageType.VOICE,
            text = null
        )
        return sendMessage(request)
    }

    fun sendVideo(
        sessionId: Long,
        senderChatId: Long,
        fileId: String,
        caption: String? = null
    ): MessageResponse {
        val request = SendMessageRequest(
            sessionId = sessionId,
            senderChatId = senderChatId,
            text = caption,
            fileId = fileId,
            messageType = MessageType.VIDEO
        )
        return sendMessage(request)
    }

    fun sendSticker(
        sessionId: Long,
        senderChatId: Long,
        fileId: String
    ): MessageResponse {
        val request = SendMessageRequest(
            sessionId = sessionId,
            senderChatId = senderChatId,
            text = null,
            fileId = fileId,
            messageType = MessageType.STICKER
        )
        return sendMessage(request)
    }


    fun getChatHistory(sessionId: Long): ChatHistoryResponse {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        val messages = messageRepository.findBySessionOrderByCreatedDateAsc(session)
            .map { message ->
                MessageResponse.from(message, message.sender.name)
            }

        return ChatHistoryResponse(
            sessionId = sessionId,
            userChatId = session.user.chatId,
            userName = session.user.name,
            operatorChatId = session.operator?.user?.chatId,
            operatorName = session.operator?.user?.name,
            sessionStatus = session.chatStatus,
            startTime = session.createdDate,
            endTime = session.closedAt,
            messages = messages
        )
    }

    fun getRecentMessages(sessionId: Long, limit: Int = 50): List<MessageResponse> {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        return messageRepository.findBySessionOrderByCreatedDateDesc(session)
            .take(limit)
            .reversed()
            .map { message ->
                MessageResponse.from(message, message.sender.name)
            }
    }

    fun getMessagesCount(sessionId: Long): Int {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        return messageRepository.countBySession(session)
    }

    fun getMessageById(messageId: Long): MessageResponse {
        val message = messageRepository.findById(messageId)
            .orElseThrow { IllegalArgumentException("Message not found: $messageId") }

        return MessageResponse.from(message, message.sender.name)
    }


    fun searchMessages(sessionId: Long, searchText: String): List<MessageResponse> {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        return messageRepository.findBySessionAndTextContainingIgnoreCase(session, searchText)
            .map { message ->
                MessageResponse.from(message, message.sender.name)
            }
    }

    fun getPhotos(sessionId: Long): List<MessageResponse> {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        return messageRepository.findBySessionAndMessageType(session, MessageType.PHOTO)
            .map { message ->
                MessageResponse.from(message, message.sender.name)
            }
    }

    fun getDocuments(sessionId: Long): List<MessageResponse> {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        return messageRepository.findBySessionAndMessageType(session, MessageType.DOCUMENT)
            .map { message ->
                MessageResponse.from(message, message.sender.name)
            }
    }

    fun getMessageCountBySender(sessionId: Long, senderType: SenderType): Int {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        return messageRepository.countBySessionAndSenderType(session, senderType)
    }

    fun getSessionMessageStats(sessionId: Long): MessageStatsResponse {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        val totalMessages = messageRepository.countBySession(session)
        val userMessages = messageRepository.countBySessionAndSenderType(session, SenderType.USER)
        val operatorMessages = messageRepository.countBySessionAndSenderType(session, SenderType.OPERATOR)
        val photoCount = messageRepository.countBySessionAndMessageType(session, MessageType.PHOTO)
        val documentCount = messageRepository.countBySessionAndMessageType(session, MessageType.DOCUMENT)
        val voiceCount = messageRepository.countBySessionAndMessageType(session, MessageType.VOICE)

        val firstMessage = messageRepository.findFirstBySessionOrderByCreatedDateAsc(session)
        val lastMessage = messageRepository.findFirstBySessionOrderByCreatedDateDesc(session)

        return MessageStatsResponse(
            sessionId = sessionId,
            totalMessages = totalMessages,
            userMessages = userMessages,
            operatorMessages = operatorMessages,
            photoCount = photoCount,
            documentCount = documentCount,
            voiceCount = voiceCount,
            firstMessageTime = firstMessage?.createdDate,
            lastMessageTime = lastMessage?.createdDate
        )
    }

    fun getOperatorTotalMessages(operatorChatId: Long): Long {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        return messageRepository.countBySenderAndSenderType(operator.user, SenderType.OPERATOR)
    }


    fun deleteMessage(messageId: Long, deletedBy: Long): MessageResponse {
        val message = messageRepository.findById(messageId)
            .orElseThrow { IllegalArgumentException("Message not found: $messageId") }

        val sender = userRepository.findByChatId(deletedBy)
        val isAdmin = sender?.role == Role.ADMIN
        val isSender = message.sender.chatId == deletedBy

        if (!isSender && !isAdmin) {
            throw IllegalStateException("You can only delete your own messages")
        }

        message.deleted = true
        val deleted = messageRepository.save(message)

        return MessageResponse.from(deleted, deleted.sender.name)
    }

    fun exportChatAsText(sessionId: Long): String {
        val chatHistory = getChatHistory(sessionId)

        val sb = StringBuilder()
        sb.appendLine("=".repeat(50))
        sb.appendLine("CHAT HISTORY")
        sb.appendLine("=".repeat(50))
        sb.appendLine("Session ID: ${chatHistory.sessionId}")
        sb.appendLine("User: ${chatHistory.userName} (${chatHistory.userChatId})")
        sb.appendLine("Operator: ${chatHistory.operatorName ?: "N/A"} (${chatHistory.operatorChatId ?: "N/A"})")
        sb.appendLine("Status: ${chatHistory.sessionStatus}")
        sb.appendLine("Start: ${chatHistory.startTime}")
        sb.appendLine("End: ${chatHistory.endTime ?: "Active"}")
        sb.appendLine("Messages: ${chatHistory.messages.size}")
        sb.appendLine("=".repeat(50))
        sb.appendLine()

        chatHistory.messages.forEach { message ->
            val senderLabel = if (message.senderType == SenderType.USER) "USER" else "OPERATOR"
            val time = message.sentAt?.format(DateTimeFormatter.ofPattern("HH:mm:ss")) ?: "00:00:00"

            sb.appendLine("[$time] $senderLabel (${message.senderName}):")

            when (message.messageType) {
                MessageType.TEXT -> sb.appendLine("  ${message.text}")
                MessageType.PHOTO -> sb.appendLine("  [Photo] ${message.text ?: ""}")
                MessageType.DOCUMENT -> sb.appendLine("  [Document] ${message.text ?: ""}")
                MessageType.VOICE -> sb.appendLine("  [Voice Message]")
                MessageType.VIDEO -> sb.appendLine("  [Video] ${message.text ?: ""}")
                MessageType.STICKER -> sb.appendLine("  [Sticker]")
            }

            sb.appendLine()
        }

        return sb.toString()
    }
}