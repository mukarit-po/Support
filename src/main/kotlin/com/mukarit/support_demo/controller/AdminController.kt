package com.mukarit.support_demo.controller

import com.mukarit.support_demo.dto.BlockUserRequest
import com.mukarit.support_demo.dto.OperatorResponse
import com.mukarit.support_demo.dto.SetOperatorRequest
import com.mukarit.support_demo.dto.StatisticsResponse
import com.mukarit.support_demo.dto.UserResponse
import com.mukarit.support_demo.dto.WebUserCreateRequest
import com.mukarit.support_demo.service.UserService
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/admin")
class AdminController(
    private val userService: UserService
) {

    @PostMapping("/users/web")
    fun createWebUser(@RequestBody request: WebUserCreateRequest): UserResponse {
        return userService.createWebUser(request)
    }

    @PostMapping("/operators")
    fun setOperator(@RequestBody request: SetOperatorRequest): OperatorResponse {
        return userService.setAsOperator(request)
    }

    @DeleteMapping("/operators/{chatId}")
    fun removeOperator(@PathVariable chatId: Long): UserResponse {
        return userService.removeOperator(chatId)
    }

    @PostMapping("/users/block")
    fun blockUser(@RequestBody request: BlockUserRequest): UserResponse {
        return userService.blockUser(request)
    }

    @PostMapping("/users/unblock/{chatId}")
    fun unblockUser(@PathVariable chatId: Long): UserResponse {
        return userService.unblockUser(chatId)
    }

    @GetMapping("/statistics")
    fun getStatistics(): StatisticsResponse {
        return userService.getStatistics()
    }

    @GetMapping("/users/blocked")
    fun getBlockedUsers(): List<UserResponse> {
        return userService.getBlockedUsers()
    }

    @GetMapping("/users/active")
    fun getActiveUsers(): List<UserResponse> {
        return userService.getActiveUsers()
    }

    @PostMapping("/users/admin/{chatId}")
    fun setAsAdmin(@PathVariable chatId: Long): UserResponse {
        return userService.setAsAdmin(chatId)
    }
}
