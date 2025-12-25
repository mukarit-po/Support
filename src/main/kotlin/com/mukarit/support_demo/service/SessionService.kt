package com.mukarit.support_demo.service

import com.mukarit.support_demo.CreateSessionRequest
import com.mukarit.support_demo.Lang
import com.mukarit.support_demo.MessageRepository
import com.mukarit.support_demo.Operator
import com.mukarit.support_demo.OperatorRepository
import com.mukarit.support_demo.OperatorStatus
import com.mukarit.support_demo.Session
import com.mukarit.support_demo.SessionRepository
import com.mukarit.support_demo.SessionResponse
import com.mukarit.support_demo.SessionStatisticsResponse
import com.mukarit.support_demo.SessionStatus
import com.mukarit.support_demo.UserRepository
import com.mukarit.support_demo.UserStatus
import org.springframework.stereotype.Service
import java.time.LocalDateTime

@Service
class SessionService(
    private val sessionRepository: SessionRepository,
    private val userRepository: UserRepository,
    private val operatorRepository: OperatorRepository,
    private val messageRepository: MessageRepository
) {

    fun createSession(request: CreateSessionRequest): SessionResponse {
        val user = userRepository.findByChatId(request.userChatId)
            ?: throw IllegalArgumentException("User not found: ${request.userChatId}")

        if (user.userStatus == UserStatus.BLOCKED) {
            throw IllegalStateException("User is blocked")
        }

        val existingSession = sessionRepository.findByUserAndChatStatus(user, SessionStatus.ACTIVE)
        if (existingSession != null) {
            throw IllegalStateException("User already has an active session")
        }

        val session = Session(
            user = user,
            operator = null,
            chatStatus = SessionStatus.WAITING,
            ratingForOperator = 0.0,
            waitingSince = LocalDateTime.now(),
            operatorAssignedAt = null,
            closedAt = null,
            closedBy = null,
            userFeedback = null
        )

        val saved = sessionRepository.save(session)

        try {
            assignOperatorToSession(saved.id!!, request.userLanguage)
        } catch (e: Exception) {
            println("No available operator: ${e.message}")
        }

        return SessionResponse.from(saved, 0)
    }

    fun assignOperatorToSession(sessionId: Long, userLanguage: Lang): SessionResponse {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        if (session.chatStatus != SessionStatus.WAITING) {
            throw IllegalStateException("Session is not in WAITING state")
        }

        val operator = findAvailableOperator(userLanguage)
            ?: throw IllegalStateException("No available operators for language: $userLanguage")

        session.operator = operator
        session.chatStatus = SessionStatus.ACTIVE
        session.operatorAssignedAt = LocalDateTime.now()

        operator.operatorStatus = OperatorStatus.BUSY
        operator.numberOfSessions += 1
        operatorRepository.save(operator)

        val updated = sessionRepository.save(session)

        return SessionResponse.from(updated, 0)
    }

    private fun findAvailableOperator(language: Lang): Operator? {
        val availableOperators = operatorRepository
            .findByOperatorStatusAndSupportedLanguagesContaining(
                OperatorStatus.ONLINE,
                language
            )

        if (availableOperators.isEmpty()) {
            return null
        }

        return availableOperators.randomOrNull()
    }

    fun closeSession(sessionId: Long, closedBy: Long): SessionResponse {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        if (session.chatStatus == SessionStatus.CLOSED) {
            throw IllegalStateException("Session already closed")
        }

        session.chatStatus = SessionStatus.CLOSED
        session.closedAt = LocalDateTime.now()
        session.closedBy = closedBy

        session.operator?.let { operator ->
            operator.operatorStatus = OperatorStatus.ONLINE
            operatorRepository.save(operator)
        }

        val closed = sessionRepository.save(session)

        val messagesCount = messageRepository.countBySession(closed)

        return SessionResponse.from(closed, messagesCount)
    }

    fun forceCloseSession(sessionId: Long, adminChatId: Long): SessionResponse {

        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        session.chatStatus = SessionStatus.CLOSED
        session.closedAt = LocalDateTime.now()
        session.closedBy = adminChatId


        session.operator?.let { operator ->
            operator.operatorStatus = OperatorStatus.ONLINE
            operatorRepository.save(operator)
        }

        val closed = sessionRepository.save(session)

        val messagesCount = messageRepository.countBySession(closed)
        return SessionResponse.from(closed, messagesCount)
    }

    fun reassignOperator(
        sessionId: Long,
        newOperatorChatId: Long
    ): SessionResponse {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        if (session.chatStatus != SessionStatus.ACTIVE) {
            throw IllegalStateException("Can only reassign active sessions")
        }

        val newOperator = operatorRepository.findByUserChatId(newOperatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $newOperatorChatId")

        if (newOperator.operatorStatus == OperatorStatus.OFFLINE) {
            throw IllegalStateException("Operator is offline")
        }

        val oldOperator = session.operator
        oldOperator?.let {
            it.operatorStatus = OperatorStatus.ONLINE
            operatorRepository.save(it)
        }

        newOperator.operatorStatus = OperatorStatus.BUSY
        newOperator.numberOfSessions += 1
        operatorRepository.save(newOperator)

        session.operator = newOperator
        val updated = sessionRepository.save(session)

        val messagesCount = messageRepository.countBySession(updated)
        return SessionResponse.from(updated, messagesCount)
    }

    fun rateOperator(sessionId: Long, rating: Int, feedback: String): SessionResponse {
        if (rating !in 1..5) {
            throw IllegalArgumentException("Rating must be between 1 and 5")
        }

        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        if (session.chatStatus != SessionStatus.CLOSED) {
            throw IllegalStateException("Can only rate closed sessions")
        }

        session.ratingForOperator?.let {
            if (it > 0) {
                throw IllegalStateException("Session already rated")
            }
        }

        session.ratingForOperator = rating.toDouble()

        session.operator?.let { operator ->
            val totalSessions = operator.numberOfSessions
            val currentRating = operator.rating

            val newRating = ((currentRating * (totalSessions - 1)) + rating) / totalSessions
            operator.rating = newRating

            operatorRepository.save(operator)
        }
        session.userFeedback = feedback
        val rated = sessionRepository.save(session)

        val messagesCount = messageRepository.countBySession(rated)
        return SessionResponse.from(rated, messagesCount)
    }


    fun getSessionInfo(sessionId: Long): SessionResponse {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        val messagesCount = messageRepository.countBySession(session)

        return SessionResponse.from(session, messagesCount)
    }

    fun getUserActiveSession(userChatId: Long): SessionResponse? {
        val user = userRepository.findByChatId(userChatId) ?: return null

        val session = sessionRepository.findByUserAndChatStatus(user, SessionStatus.ACTIVE)
            ?: return null

        val messagesCount = messageRepository.countBySession(session)

        return SessionResponse.from(session, messagesCount)
    }

    fun getOperatorActiveSession(operatorChatId: Long): SessionResponse? {
        val operator = operatorRepository.findByUserChatId(operatorChatId) ?: return null

        val session = sessionRepository.findByOperatorAndChatStatus(operator, SessionStatus.ACTIVE)
            ?: return null

        val messagesCount = messageRepository.countBySession(session)

        return SessionResponse.from(session, messagesCount)
    }

    fun getUserSessionHistory(userChatId: Long): List<SessionResponse> {
        val user = userRepository.findByChatId(userChatId)
            ?: throw IllegalArgumentException("User not found: $userChatId")

        return sessionRepository.findByUserOrderByStartedAtDesc(user)
            .map { session ->
                val messagesCount = messageRepository.countBySession(session)
                SessionResponse.from(session, messagesCount)
            }
    }

    fun getOperatorSessionHistory(operatorChatId: Long): List<SessionResponse> {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        return sessionRepository.findByOperatorOrderByStartedAtDesc(operator)
            .map { session ->
                val messagesCount = messageRepository.countBySession(session)
                SessionResponse.from(session, messagesCount)
            }
    }


    fun getActiveSessions(): List<SessionResponse> {
        return sessionRepository.findByChatStatus(SessionStatus.ACTIVE)
            .map { session ->
                val messagesCount = messageRepository.countBySession(session)
                SessionResponse.from(session, messagesCount)
            }
    }

    fun getWaitingSessions(): List<SessionResponse> {
        return sessionRepository.findByChatStatus(SessionStatus.WAITING)
            .map { session ->
                val messagesCount = messageRepository.countBySession(session)
                SessionResponse.from(session, messagesCount)
            }
    }

    fun getTodaySessionsCount(): Long {
        val startOfDay = LocalDateTime.now().toLocalDate().atStartOfDay()
        return sessionRepository.countByStartedAtAfter(startOfDay)
    }

    fun getSessionStatistics(): SessionStatisticsResponse {
        val totalSessions = sessionRepository.count()
        val activeSessions = sessionRepository.countByChatStatus(SessionStatus.ACTIVE)
        val waitingSessions = sessionRepository.countByChatStatus(SessionStatus.WAITING)
        val todaySessions = getTodaySessionsCount()

        return SessionStatisticsResponse(
            totalSessions = totalSessions,
            activeSessions = activeSessions,
            waitingSessions = waitingSessions,
            todaySessions = todaySessions
        )
    }
}