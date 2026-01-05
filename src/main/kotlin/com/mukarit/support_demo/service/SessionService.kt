package com.mukarit.support_demo.service

import com.mukarit.support_demo.dto.CreateSessionRequest
import com.mukarit.support_demo.dto.SessionResponse
import com.mukarit.support_demo.dto.SessionStatisticsResponse
import com.mukarit.support_demo.entity.Operator
import com.mukarit.support_demo.entity.Session
import com.mukarit.support_demo.enums.Lang
import com.mukarit.support_demo.enums.OperatorStatus
import com.mukarit.support_demo.enums.SessionStatus
import com.mukarit.support_demo.enums.UserStatus
import com.mukarit.support_demo.repository.MessageRepository
import com.mukarit.support_demo.repository.OperatorRepository
import com.mukarit.support_demo.repository.SessionRepository
import com.mukarit.support_demo.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
open class SessionService(
    private val sessionRepository: SessionRepository,
    private val userRepository: UserRepository,
    private val operatorRepository: OperatorRepository,
    private val messageRepository: MessageRepository
) {

    @Transactional
    open fun createSession(request: CreateSessionRequest): Session {
        val user = userRepository.findByChatId(request.userChatId)
            ?: throw IllegalArgumentException("User not found: ${request.userChatId}")

        if (user.userStatus == UserStatus.BLOCKED) {
            throw IllegalStateException("User is blocked")
        }

        val existingSession = sessionRepository.findByUserAndChatStatus(user, SessionStatus.ACTIVE)
        if (existingSession != null) {
            throw IllegalStateException("User already has an active session")
        }
        val existingWaitingSession = sessionRepository.findByUserAndChatStatus(user, SessionStatus.WAITING)
        if (existingWaitingSession != null) {
            throw IllegalStateException("User already has a waiting session")
        }

        val session = Session(
            user = user,
            operator = null,
            chatStatus = SessionStatus.WAITING,
            waitingSince = LocalDateTime.now()
        )

        return sessionRepository.save(session)
    }

    @Transactional
    open fun matchmakeAndAssign(): Session? {
        val waitingSessions = sessionRepository.findByChatStatus(SessionStatus.WAITING)
            .sortedBy { it.createdDate }

        for (waitingSession in waitingSessions) {
            val userLanguage = waitingSession.user.language
            val availableOperator = findAvailableOperator(userLanguage)

            if (availableOperator != null) {
                waitingSession.operator = availableOperator
                waitingSession.chatStatus = SessionStatus.ACTIVE
                waitingSession.operatorAssignedAt = LocalDateTime.now()

                availableOperator.operatorStatus = OperatorStatus.BUSY
                availableOperator.numberOfSessions += 1

                operatorRepository.save(availableOperator)
                return sessionRepository.save(waitingSession)
            }
        }

        return null
    }

    private fun findAvailableOperator(language: Lang): Operator? {
        val availableOperators = operatorRepository
            .findAvailable(
                OperatorStatus.ONLINE,
                language
            )

        if (availableOperators.isEmpty()) {
            return null
        }
        return availableOperators.minByOrNull { it.numberOfSessions }
    }

    @Transactional
    open fun closeSession(sessionId: Long, closedBy: Long): SessionResponse {
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("Session not found: $sessionId") }

        if (session.chatStatus == SessionStatus.CLOSED) {
            throw IllegalStateException("Session already closed")
        }

        session.chatStatus = SessionStatus.CLOSED
        session.closedAt = LocalDateTime.now()
        session.closedBy = closedBy

        val hasOperator = session.operator != null

        session.operator?.let { operator ->
            operator.operatorStatus = OperatorStatus.ONLINE
            operatorRepository.save(operator)
        }

        val closed = sessionRepository.save(session)

        if (hasOperator) {
            matchmakeAndAssign()
        }

        val messagesCount = messageRepository.countBySession(closed)
        return SessionResponse.from(closed, messagesCount)
    }

    @Transactional
    open fun forceCloseSession(sessionId: Long, adminChatId: Long): SessionResponse {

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

        matchmakeAndAssign()

        val messagesCount = messageRepository.countBySession(closed)
        return SessionResponse.from(closed, messagesCount)
    }

    @Transactional
    open fun reassignOperator(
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

        matchmakeAndAssign()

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
            val totalRatedSessions = sessionRepository.countByOperatorAndRatingForOperatorIsNotNull(operator)
            val currentRating = operator.rating

            // If this is the first rating, totalRatedSessions will be 1 (after we saved it, but we haven't saved it yet)
            // Wait, we haven't saved the session yet, so countByOperatorAndRatingForOperatorIsNotNull will not include this one.
            
            val newRating = if (totalRatedSessions == 0L) {
                rating.toDouble()
            } else {
                ((currentRating * totalRatedSessions) + rating) / (totalRatedSessions + 1)
            }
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
            ?: sessionRepository.findByUserAndChatStatus(user, SessionStatus.WAITING)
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

        return sessionRepository.findByUserOrderByCreatedDateDesc(user)
            .map { session ->
                val messagesCount = messageRepository.countBySession(session)
                SessionResponse.from(session, messagesCount)
            }
    }

    fun getOperatorSessionHistory(operatorChatId: Long): List<SessionResponse> {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        return sessionRepository.findByOperatorOrderByCreatedDateDesc(operator)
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
        return sessionRepository.countByCreatedDateAfter(startOfDay)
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
