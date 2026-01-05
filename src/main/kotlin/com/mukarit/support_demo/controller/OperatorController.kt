package com.mukarit.support_demo.controller

import com.mukarit.support_demo.dto.OperatorResponse
import com.mukarit.support_demo.dto.OperatorStatsResponse
import com.mukarit.support_demo.enums.Lang
import com.mukarit.support_demo.service.OperatorService
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/operators")
class OperatorController(
    private val operatorService: OperatorService
) {

    @GetMapping("/{chatId}")
    fun getOperatorInfo(@PathVariable chatId: Long): OperatorResponse {
        return operatorService.getOperatorInfo(chatId)
    }

    @PostMapping("/{chatId}/online")
    fun goOnline(@PathVariable chatId: Long): OperatorResponse {
        return operatorService.goOnline(chatId)
    }

    @PostMapping("/{chatId}/offline")
    fun goOffline(@PathVariable chatId: Long): OperatorResponse {
        return operatorService.goOffline(chatId)
    }

    @PostMapping("/{chatId}/break")
    fun startBreak(@PathVariable chatId: Long): OperatorResponse {
        return operatorService.startBreak(chatId)
    }

    @PostMapping("/{chatId}/break/end")
    fun endBreak(@PathVariable chatId: Long): OperatorResponse {
        return operatorService.endBreak(chatId)
    }

    @PutMapping("/{chatId}/languages")
    fun updateLanguages(
        @PathVariable chatId: Long,
        @RequestBody languages: Set<Lang>
    ): OperatorResponse {
        return operatorService.updateSupportedLanguages(chatId, languages)
    }

    @PostMapping("/{chatId}/languages/{language}")
    fun addLanguage(
        @PathVariable chatId: Long,
        @PathVariable language: Lang
    ): OperatorResponse {
        return operatorService.addLanguage(chatId, language)
    }

    @DeleteMapping("/{chatId}/languages/{language}")
    fun removeLanguage(
        @PathVariable chatId: Long,
        @PathVariable language: Lang
    ): OperatorResponse {
        return operatorService.removeLanguage(chatId, language)
    }

    @GetMapping("/{chatId}/statistics")
    fun getStatistics(@PathVariable chatId: Long): OperatorStatsResponse {
        return operatorService.getOperatorStatistics(chatId)
    }

    @GetMapping("/all")
    fun getAllOperators(): List<OperatorResponse> {
        return operatorService.getAllOperators()
    }

    @GetMapping("/online")
    fun getOnlineOperators(): List<OperatorResponse> {
        return operatorService.getOnlineOperators()
    }
}
