package com.mukarit.support_demo.dto

import com.mukarit.support_demo.entity.*
import com.mukarit.support_demo.enums.*

import java.time.LocalDateTime

data class UserRegisterRequest(
    val chatId: Long,
    val name: String,
    val phoneNumber: String,
    val language: Lang
)


data class BlockUserRequest(
    val chatId: Long,
    val reason: String?
)

data class UserResponse(
    val id: Long,
    val chatId: Long,
    val name: String,
    val role: Role,
    val status: UserStatus,
    val language: Lang
) {
    companion object {
        fun from(user: User) = UserResponse(
            id = user.id!!,
            chatId = user.chatId,
            name = user.name,
            role = user.role,
            status = user.userStatus,
            language = user.language
        )
    }
}

data class OperatorResponse(
    val id: Long,
    val name: String,
    val chatId: Long,
    val status: OperatorStatus,
    val supportedLanguages: Set<Lang>,
    val rating: Double,
    val numberOfSessions: Int
) {
    companion object {
        fun from(operator: Operator) = OperatorResponse(
            id = operator.id!!,
            name = operator.user.name,
            chatId = operator.user.chatId,
            status = operator.operatorStatus,
            supportedLanguages = operator.supportedLanguages,
            rating = operator.rating,
            numberOfSessions = operator.numberOfSessions
        )
    }
}

data class CreateSessionRequest(
    val userChatId: Long,
    val userLanguage: Lang
)

data class SessionResponse(
    val id: Long,
    val userChatId: Long,
    val userName: String,
    val operatorChatId: Long?,
    val operatorName: String?,
    val status: SessionStatus,
    val startTime: LocalDateTime?,
    val endTime: LocalDateTime?,
    val rating: Double?,
    val messagesCount: Int
) {
    companion object {
        fun from(session: Session, messagesCount: Int) = SessionResponse(
            id = session.id!!,
            userChatId = session.user.chatId,
            userName = session.user.name,
            operatorChatId = session.operator?.user?.chatId,
            operatorName = session.operator?.user?.name,
            status = session.chatStatus,
            startTime = session.createdDate,
            endTime = session.closedAt,
            rating = session.ratingForOperator,
            messagesCount = messagesCount
        )
    }
}

data class SessionStatisticsResponse(
    val totalSessions: Long,
    val activeSessions: Long,
    val waitingSessions: Long,
    val todaySessions: Long
)

data class ActiveSessionsResponse(
    val totalSessions: Int,
    val sessions: List<SessionResponse>
)

data class SendMessageRequest(
    var sessionId: Long,
    val senderChatId: Long,
    val text: String?,
    val fileId: String?,
    val messageType: MessageType = MessageType.TEXT,
    val telegramMessageId: Int? = null,
    val forwardedMessageId: Int? = null,
    val replyTo: Message? = null
)

data class MessageResponse(
    val id: Long,
    val senderChatId: Long,
    val senderName: String,
    val senderType: SenderType,
    val text: String?,
    val fileId: String?,
    val messageType: MessageType,
    val sentAt: LocalDateTime?
) {
    companion object {
        fun from(message: Message, senderName: String) = MessageResponse(
            id = message.id!!,
            senderChatId = message.sender.chatId,
            senderName = senderName,
            senderType = message.senderType,
            text = message.text,
            messageType = message.messageType,
            sentAt = message.createdDate,
            fileId = message.fileId
        )
    }
}

data class MessageStatsResponse(
    val sessionId: Long,
    val totalMessages: Int,
    val userMessages: Int,
    val operatorMessages: Int,
    val photoCount: Int,
    val documentCount: Int,
    val voiceCount: Int,
    val firstMessageTime: LocalDateTime?,
    val lastMessageTime: LocalDateTime?
)

data class ChatHistoryResponse(
    val sessionId: Long,
    val userChatId: Long,
    val userName: String,
    val operatorChatId: Long?,
    val operatorName: String?,
    val sessionStatus: SessionStatus,
    val startTime: LocalDateTime?,
    val endTime: LocalDateTime?,
    val messages: List<MessageResponse>
)

data class SetOperatorRequest(
    val userChatId: Long,
    val supportedLanguages: Set<Lang>
)

data class OperatorStatisticsResponse(
    val totalUsers: Long,
    val totalOperators: Long,
    val activeSessions: Int,
    val todaySessions: Int,
    val averageResponseTime: Long?
)

data class StatisticsResponse(
    val totalUsers: Long,
    val totalOperators: Long,
    val activeUsers: Long,
    val blockedUsers: Long
)

data class OperatorStatsResponse(
    val operatorId: Long,
    val operatorName: String,
    val totalSessions: Int,
    val rating: Double,
    val status: OperatorStatus,
    val closedSessions: Int,
    val hasActiveSession: Boolean,
    val supportedLanguages: Set<Lang>,
    val averageSessionDuration: Long?
)

data class WebUserCreateRequest(
    val name: String,
    val phoneNumber: String,
    val role: Role,
    val language: Lang
)