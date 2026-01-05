package com.mukarit.support_demo.service

import com.mukarit.support_demo.dto.OperatorResponse
import com.mukarit.support_demo.dto.OperatorStatsResponse
import com.mukarit.support_demo.entity.Operator
import com.mukarit.support_demo.enums.Lang
import com.mukarit.support_demo.enums.OperatorStatus
import com.mukarit.support_demo.enums.SessionStatus
import com.mukarit.support_demo.repository.OperatorRepository
import com.mukarit.support_demo.repository.SessionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.LocalDateTime

@Service
open class OperatorService(
    private val operatorRepository: OperatorRepository,
    private val sessionRepository: SessionRepository
) {


    @Transactional
    open fun updateSupportedLanguages(
        operatorChatId: Long,
        languages: Set<Lang>
    ): OperatorResponse {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        if (operator.operatorStatus == OperatorStatus.BUSY) {
            throw IllegalStateException("Cannot update languages while in active session")
        }

        if (languages.isEmpty()) {
            throw IllegalArgumentException("At least one language must be selected")
        }

        operator.supportedLanguages.clear()
        operator.supportedLanguages.addAll(languages)

        val updated = operatorRepository.save(operator)

        return OperatorResponse.from(updated)
    }

    fun addLanguage(operatorChatId: Long, language: Lang): OperatorResponse {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        if (operator.operatorStatus == OperatorStatus.BUSY) {
            throw IllegalStateException("Cannot add language while in active session")
        }

        if (operator.supportedLanguages.contains(language)) {
            throw IllegalStateException("Language already added: $language")
        }

        operator.supportedLanguages.add(language)
        val updated = operatorRepository.save(operator)

        return OperatorResponse.from(updated)
    }

    fun removeLanguage(operatorChatId: Long, language: Lang): OperatorResponse {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        if (operator.operatorStatus == OperatorStatus.BUSY) {
            throw IllegalStateException("Cannot remove language while in active session")
        }

        if (operator.supportedLanguages.size <= 1) {
            throw IllegalStateException("Cannot remove last language")
        }

        if (!operator.supportedLanguages.contains(language)) {
            throw IllegalStateException("Language not found: $language")
        }

        operator.supportedLanguages.remove(language)
        val updated = operatorRepository.save(operator)

        return OperatorResponse.from(updated)
    }


    @Transactional
    open fun goOnline(operatorChatId: Long): OperatorResponse {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        if (operator.operatorStatus == OperatorStatus.ONLINE) {
            throw IllegalStateException("Already online")
        }

        if (operator.operatorStatus == OperatorStatus.BUSY) {
            throw IllegalStateException("Cannot go online while in active session")
        }

        operator.operatorStatus = OperatorStatus.ONLINE
        val updated = operatorRepository.save(operator)

        return OperatorResponse.from(updated)
    }


    fun goOffline(operatorChatId: Long): OperatorResponse {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        val activeSession = sessionRepository.findByOperatorAndChatStatus(
            operator,
            SessionStatus.ACTIVE
        )

        if (activeSession != null) {
            throw IllegalStateException("Cannot go offline with active session. Close it first.")
        }

        operator.operatorStatus = OperatorStatus.OFFLINE
        val updated = operatorRepository.save(operator)

        return OperatorResponse.from(updated)
    }


    fun startBreak(operatorChatId: Long): OperatorResponse {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        if (operator.operatorStatus == OperatorStatus.BUSY) {
            throw IllegalStateException("Cannot take break with active session")
        }

        if (operator.operatorStatus == OperatorStatus.BREAK) {
            throw IllegalStateException("Already on break")
        }

        operator.operatorStatus = OperatorStatus.BREAK
        val updated = operatorRepository.save(operator)

        return OperatorResponse.from(updated)
    }

    fun endBreak(operatorChatId: Long): OperatorResponse {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        if (operator.operatorStatus != OperatorStatus.BREAK) {
            throw IllegalStateException("Not on break")
        }

        operator.operatorStatus = OperatorStatus.ONLINE
        val updated = operatorRepository.save(operator)

        return OperatorResponse.from(updated)
    }


    fun forceOffline(operatorChatId: Long): OperatorResponse {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        val activeSession = sessionRepository.findByOperatorAndChatStatus(
            operator,
            SessionStatus.ACTIVE
        )

        if (activeSession != null) {
            activeSession.chatStatus = SessionStatus.CLOSED
            activeSession.closedAt = LocalDateTime.now()
            sessionRepository.save(activeSession)
        }

        operator.operatorStatus = OperatorStatus.OFFLINE
        val updated = operatorRepository.save(operator)

        return OperatorResponse.from(updated)
    }

    fun getOperatorInfo(operatorChatId: Long): OperatorResponse {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        return OperatorResponse.from(operator)
    }

    fun getOperatorStatistics(operatorChatId: Long): OperatorStatsResponse {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        val totalSessions = operator.numberOfSessions
        val closedSessions = sessionRepository.findAllByOperatorAndChatStatus(
            operator,
            SessionStatus.CLOSED
        ).size

        val activeSession = sessionRepository.findByOperatorAndChatStatus(
            operator,
            SessionStatus.ACTIVE
        )

        val averageDuration = calculateAverageDuration(operator)

        return OperatorStatsResponse(
            operatorId = operator.id!!,
            operatorName = operator.user.name,
            totalSessions = totalSessions,
            closedSessions = closedSessions,
            hasActiveSession = activeSession != null,
            rating = operator.rating,
            status = operator.operatorStatus,
            supportedLanguages = operator.supportedLanguages,
            averageSessionDuration = averageDuration
        )
    }

    private fun calculateAverageDuration(operator: Operator): Long? {
        val closedSessions = sessionRepository.findAllByOperatorAndChatStatus(
            operator,
            SessionStatus.CLOSED
        )

        if (closedSessions.isEmpty()) return null

        val totalDuration = closedSessions
            .mapNotNull { session ->
                session.closedAt?.let { end ->
                    Duration.between(session.createdDate!!, end).toMinutes()
                }
            }
            .sum()

        return if (closedSessions.isNotEmpty()) {
            totalDuration / closedSessions.size
        } else null
    }


    fun getAllOperators(): List<OperatorResponse> {
        return operatorRepository.findAll()
            .map { OperatorResponse.from(it) }
    }


    fun getOnlineOperators(): List<OperatorResponse> {
        return operatorRepository.findByOperatorStatus(OperatorStatus.ONLINE)
            .map { OperatorResponse.from(it) }
    }

    fun getBusyOperators(): List<OperatorResponse> {
        return operatorRepository.findByOperatorStatus(OperatorStatus.BUSY)
            .map { OperatorResponse.from(it) }
    }

    fun getOfflineOperators(): List<OperatorResponse> {
        return operatorRepository.findByOperatorStatus(OperatorStatus.OFFLINE)
            .map { OperatorResponse.from(it) }
    }

    fun getOperatorsOnBreak(): List<OperatorResponse> {
        return operatorRepository.findByOperatorStatus(OperatorStatus.BREAK)
            .map { OperatorResponse.from(it) }
    }


    fun getOperatorsByLanguage(language: Lang): List<OperatorResponse> {
        return operatorRepository.findBySupportedLanguagesContaining(language)
            .map { OperatorResponse.from(it) }
    }


    fun isOperatorAvailable(operatorChatId: Long): Boolean {
        val operator = operatorRepository.findByUserChatId(operatorChatId) ?: return false
        return operator.operatorStatus == OperatorStatus.ONLINE
    }

    fun hasActiveSession(operatorChatId: Long): Boolean {
        val operator = operatorRepository.findByUserChatId(operatorChatId) ?: return false
        return operator.operatorStatus == OperatorStatus.BUSY
    }


    fun countAvailableOperators(language: Lang): Int {
        return operatorRepository.findAvailable(
            OperatorStatus.ONLINE,
            language
        ).size
    }


    fun getTopOperators(limit: Int = 10): List<OperatorResponse> {
        return operatorRepository.findAll()
            .sortedByDescending { it.rating }
            .take(limit)
            .map { OperatorResponse.from(it) }
    }

    fun getOperatorRating(operatorChatId: Long): Double {
        val operator = operatorRepository.findByUserChatId(operatorChatId)
            ?: throw IllegalArgumentException("Operator not found: $operatorChatId")

        return operator.rating
    }
}