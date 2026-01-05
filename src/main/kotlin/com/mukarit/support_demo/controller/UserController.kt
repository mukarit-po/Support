package com.mukarit.support_demo.controller

import com.mukarit.support_demo.dto.SessionResponse
import com.mukarit.support_demo.dto.UserRegisterRequest
import com.mukarit.support_demo.dto.UserResponse
import com.mukarit.support_demo.service.SessionService
import com.mukarit.support_demo.service.UserService
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/users")
class UserController(
    private val userService: UserService,
    private val sessionService: SessionService
) {

    @PostMapping("/register")
    fun register(@RequestBody request: UserRegisterRequest): UserResponse {
        return userService.registerUser(request)
    }

    @GetMapping("/{chatId}")
    fun getUserInfo(@PathVariable chatId: Long): UserResponse {
        return userService.getUserInfo(chatId)
    }

    @GetMapping("/{chatId}/sessions")
    fun getUserSessions(@PathVariable chatId: Long): List<SessionResponse> {
        return sessionService.getUserSessionHistory(chatId)
    }

    @GetMapping("/{chatId}/active-session")
    fun getUserActiveSession(@PathVariable chatId: Long): SessionResponse? {
        return sessionService.getUserActiveSession(chatId)
    }

    @GetMapping("/all")
    fun getAllUsers(): List<UserResponse> {
        return userService.getAllUsers()
    }
}
