package com.mukarit.support_demo.controller

import com.mukarit.support_demo.dto.*
import com.mukarit.support_demo.entity.Session
import com.mukarit.support_demo.service.MessageService
import com.mukarit.support_demo.service.SessionService
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/sessions")
class SessionController(
    private val sessionService: SessionService,
    private val messageService: MessageService
) {

    @PostMapping
    fun createSession(@RequestBody request: CreateSessionRequest): Session {
        return sessionService.createSession(request)
    }

    @PostMapping("/{sessionId}/close")
    fun closeSession(
        @PathVariable sessionId: Long,
        @RequestParam closedBy: Long
    ): SessionResponse {
        return sessionService.closeSession(sessionId, closedBy)
    }

    @PostMapping("/{sessionId}/reassign")
    fun reassignOperator(
        @PathVariable sessionId: Long,
        @RequestParam newOperatorChatId: Long
    ): SessionResponse {
        return sessionService.reassignOperator(sessionId, newOperatorChatId)
    }

    @PostMapping("/{sessionId}/rate")
    fun rateOperator(
        @PathVariable sessionId: Long,
        @RequestParam rating: Int,
        @RequestParam(required = false, defaultValue = "") feedback: String
    ): SessionResponse {
        return sessionService.rateOperator(sessionId, rating, feedback)
    }

    @GetMapping("/{sessionId}")
    fun getSessionInfo(@PathVariable sessionId: Long): SessionResponse {
        return sessionService.getSessionInfo(sessionId)
    }

    @GetMapping("/{sessionId}/history")
    fun getChatHistory(@PathVariable sessionId: Long): ChatHistoryResponse {
        return messageService.getChatHistory(sessionId)
    }

    @GetMapping("/active")
    fun getActiveSessions(): List<SessionResponse> {
        return sessionService.getActiveSessions()
    }

    @GetMapping("/waiting")
    fun getWaitingSessions(): List<SessionResponse> {
        return sessionService.getWaitingSessions()
    }

    @GetMapping("/statistics")
    fun getSessionStatistics(): SessionStatisticsResponse {
        return sessionService.getSessionStatistics()
    }

    @PostMapping("/{sessionId}/messages")
    fun sendMessage(@PathVariable sessionId: Long, @RequestBody request: SendMessageRequest): MessageResponse {
        val updatedRequest = request.copy(sessionId = sessionId)
        return messageService.sendMessage(updatedRequest)
    }
}
