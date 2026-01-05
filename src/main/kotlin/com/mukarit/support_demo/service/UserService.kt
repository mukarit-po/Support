package com.mukarit.support_demo.service

import com.mukarit.support_demo.dto.*
import com.mukarit.support_demo.entity.Operator
import com.mukarit.support_demo.entity.User
import com.mukarit.support_demo.enums.Lang
import com.mukarit.support_demo.enums.OperatorStatus
import com.mukarit.support_demo.enums.Role
import com.mukarit.support_demo.enums.UserStatus
import com.mukarit.support_demo.repository.OperatorRepository
import com.mukarit.support_demo.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
open class UserService(
    private val userRepository: UserRepository,
    private val operatorRepository: OperatorRepository
) {

    @Transactional
    open fun registerUser(request: UserRegisterRequest): UserResponse {
        userRepository.findByChatId(request.chatId)?.let {
            return UserResponse.from(it)
        }

        val user = User(
            chatId = request.chatId,
            name = request.name,
            phoneNumber = request.phoneNumber,
            role = Role.USER,
            userStatus = UserStatus.ACTIVE,
            language = request.language
        )

        val saved = userRepository.save(user)
        return UserResponse.from(saved)
    }


    fun getUserInfo(chatId: Long): UserResponse {
        val user = userRepository.findByChatId(chatId)
            ?: throw IllegalArgumentException("User not found: $chatId")
        return UserResponse.from(user)
    }

    fun isUserExists(chatId: Long): Boolean {
        return userRepository.existsByChatId(chatId)
    }

    fun isUserExistsWithPhoneNumber(phoneNumber: String): Boolean {
        return userRepository.existsByPhoneNumber(phoneNumber)
    }


    fun blockUser(request: BlockUserRequest): UserResponse {
        val user = userRepository.findByChatId(request.chatId)
            ?: throw IllegalArgumentException("User not found: ${request.chatId}")

        if (user.userStatus == UserStatus.BLOCKED) {
            throw IllegalStateException("User already blocked. Reason: ${user.ifBlockedTheReason}")
        }

        user.userStatus = UserStatus.BLOCKED
        user.ifBlockedTheReason = request.reason
        val blocked = userRepository.save(user)

        return UserResponse.from(blocked)
    }

    fun unblockUser(chatId: Long): UserResponse {
        val user = userRepository.findByChatId(chatId)
            ?: throw IllegalArgumentException("User not found: $chatId")

        if (user.userStatus != UserStatus.BLOCKED) {
            throw IllegalStateException("User is not blocked")
        }

        user.userStatus = UserStatus.ACTIVE
        user.ifBlockedTheReason = null
        val unblocked = userRepository.save(user)

        return UserResponse.from(unblocked)
    }

    fun isUserBlocked(chatId: Long): Boolean {
        val user = userRepository.findByChatId(chatId) ?: return false
        return user.userStatus == UserStatus.BLOCKED
    }

    fun setAsOperator(request: SetOperatorRequest): OperatorResponse {
        val user = userRepository.findByChatId(request.userChatId)
            ?: throw IllegalArgumentException("User not found: ${request.userChatId}")

        if (user.role == Role.OPERATOR) {
            throw IllegalStateException("User is already an operator")
        }

        user.role = Role.OPERATOR
        userRepository.save(user)

        val operator = Operator(
            user = user,
            operatorStatus = OperatorStatus.OFFLINE,
            supportedLanguages = request.supportedLanguages.toMutableSet(),
            rating = 0.0,
            numberOfSessions = 0
        )

        val saved = operatorRepository.save(operator)



        return OperatorResponse.from(saved)
    }

    fun removeOperator(chatId: Long): UserResponse {
        val user = userRepository.findByChatId(chatId)
            ?: throw IllegalArgumentException("User not found: $chatId")

        if (user.role != Role.OPERATOR) {
            throw IllegalStateException("User is not an operator")
        }

        val operator = operatorRepository.findByUser(user)
        if (operator != null) {

            if (operator.operatorStatus == OperatorStatus.BUSY) {
                throw IllegalStateException("Operator has active sessions. Close them first.")
            }
            operatorRepository.delete(operator)
        }

        user.role = Role.USER
        val updated = userRepository.save(user)

        return UserResponse.from(updated)
    }

    fun getOperatorInfo(chatId: Long): OperatorResponse {
        val operator = operatorRepository.findByUserChatId(chatId)
            ?: throw IllegalArgumentException("Operator not found: $chatId")

        return OperatorResponse.from(operator)
    }

    fun getAllOperators(): List<OperatorResponse> {
        return operatorRepository.findAll()
            .map { OperatorResponse.from(it) }
    }

    fun getOnlineOperators(): List<OperatorResponse> {
        return operatorRepository.findByOperatorStatus(OperatorStatus.ONLINE)
            .map { OperatorResponse.from(it) }
    }

    fun isOperator(chatId: Long): Boolean {
        val user = userRepository.findByChatId(chatId) ?: return false
        return user.role == Role.OPERATOR
    }


    fun isAdmin(chatId: Long): Boolean {
        val user = userRepository.findByChatId(chatId) ?: return false
        return user.role == Role.ADMIN
    }

    fun setAsAdmin(chatId: Long): UserResponse {
        val user = userRepository.findByChatId(chatId)
            ?: throw IllegalArgumentException("User not found: $chatId")

        user.role = Role.ADMIN
        val updated = userRepository.save(user)

        return UserResponse.from(updated)
    }

    fun getStatistics(): StatisticsResponse {
        val totalUsers = userRepository.count()
        val totalOperators = userRepository.countByRole(Role.OPERATOR)
        val activeUsers = userRepository.countByUserStatus(UserStatus.ACTIVE)
        val blockedUsers = userRepository.countByUserStatus(UserStatus.BLOCKED)

        return StatisticsResponse(
            totalUsers = totalUsers,
            totalOperators = totalOperators,
            activeUsers = activeUsers,
            blockedUsers = blockedUsers
        )
    }

    fun getBlockedUsers(): List<UserResponse> {
        return userRepository.findByUserStatus(UserStatus.BLOCKED)
            .map { UserResponse.from(it) }
    }

    fun getActiveUsers(): List<UserResponse> {
        return userRepository.findByUserStatus(UserStatus.ACTIVE)
            .map { UserResponse.from(it) }
    }

    fun deleteUser(chatId: Long,): UserResponse {
        val user = userRepository.findByChatId(chatId)
            ?: throw IllegalArgumentException("User not found: $chatId")

        user.deleted = true
        val deleted = userRepository.save(user)

        return UserResponse.from(deleted)
    }

    fun updateLanguage(chatId: Long, lang: Lang): UserResponse {
        val user = userRepository.findByChatId(chatId)
            ?: throw IllegalArgumentException("User not found: $chatId")
        user.language = lang
        val updated = userRepository.save(user)
        return UserResponse.from(updated)
    }

    fun createWebUser(request: WebUserCreateRequest): UserResponse {
        if (userRepository.existsByPhoneNumber(request.phoneNumber)) {
            throw IllegalStateException("User with phone number ${request.phoneNumber} already exists")
        }

        val user = User(
            name = request.name,
            phoneNumber = request.phoneNumber,
            role = request.role,
            userStatus = UserStatus.ACTIVE,
            language = request.language
        )

        val saved = userRepository.save(user)
        return UserResponse.from(saved)
    }
}