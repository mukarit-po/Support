package com.mukarit.support_demo

import com.mukarit.support_demo.service.MessageSourceService
import com.mukarit.support_demo.service.OperatorService
import com.mukarit.support_demo.service.SessionService
import com.mukarit.support_demo.service.UserService
import org.springframework.context.annotation.Lazy
import org.springframework.stereotype.Service
import org.telegram.telegrambots.meta.api.methods.send.SendMessage
import org.telegram.telegrambots.meta.api.objects.Update
import org.telegram.telegrambots.meta.api.objects.User as TelegramUser
import org.telegram.telegrambots.meta.bots.AbsSender
import org.telegram.telegrambots.meta.exceptions.TelegramApiException

/**
 * Registration state to track user registration progress
 */
private enum class RegistrationState {
    SELECTING_LANGUAGE,
    ENTERING_NAME,
    ENTERING_PHONE

}

private enum class AdminState {
    NONE,
    WAITING_FOR_OPERATOR_TO_SET,
    WAITING_FOR_OPERATOR_TO_REMOVE,
    WAITING_FOR_USER_TO_BLOCK,
    WAITING_FOR_USER_TO_UNBLOCK,
    WAITING_FOR_BROADCAST_MESSAGE
}

/**
 * Temporary data holder for registration process
 */
private data class RegistrationData(
    val state: RegistrationState,
    val language: Lang? = null,
    val name: String? = null
)

@Service
class TelegramService(
    private val userService: UserService,
    private val operatorService: OperatorService,
    private val sessionService: SessionService,
    private val messageSourceService: MessageSourceService,
    private val keyboardFactory: KeyboardFactory,
    @Lazy private val bot: AbsSender
) {
    // Store registration state for users in the registration process
    private val registrationStates = mutableMapOf<Long, RegistrationData>()
    private val adminStates = mutableMapOf<Long, AdminState>()


    /**
     * Main handler for all Telegram updates
     */
    fun handle(update: Update) {
        try {
            when {
                update.hasCallbackQuery() -> handleCallbackQuery(update)
                update.hasMessage() && update.message.hasContact() -> handleContact(update)
                update.hasMessage() && update.message.hasText() -> handleMessage(update)
                else -> {
                    // Handle other message types (photos, documents, etc.) if needed
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Log error and try to send error message to user
            try {
                val chatId = update.message?.chatId ?: update.callbackQuery?.message?.chatId
                if (chatId != null) {
                    // Try to get user's language, fallback to UZ
                    val language = try {
                        if (userService.isUserExists(chatId)) {
                            userService.getUserInfo(chatId).language
                        } else {
                            Lang.UZ
                        }
                    } catch (ex: Exception) {
                        Lang.UZ
                    }
                    sendMessage(chatId, messageSourceService.getMessage("message.error", language))
                }
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
        }
    }

    /**
     * Handle callback queries (inline keyboard button clicks)
     */
    private fun handleCallbackQuery(update: Update) {
        val callbackQuery = update.callbackQuery ?: return
        val chatId = callbackQuery.message.chatId
        val data = callbackQuery.data ?: return

        when {
            data.startsWith("lang_") -> handleLanguageSelection(chatId, data)
            else -> {
                // Handle other callback queries
            }
        }

        // Answer callback query to remove loading state
        try {
            bot.execute(
                org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery.builder()
                    .callbackQueryId(callbackQuery.id)
                    .build()
            )
        } catch (e: TelegramApiException) {
            e.printStackTrace()
        }
    }

    /**
     * Handle text messages
     */
    private fun handleMessage(update: Update) {
        val message = update.message ?: return
        val chatId = message.chatId
        val text = message.text ?: return
        val user = message.from ?: return

        val registrationData = registrationStates[chatId]
        val adminState = adminStates[chatId]

        val isAdmin = userService.isAdmin(chatId)

        when {
            text == "/start" -> handleStartCommand(chatId, user)
            registrationData != null -> handleRegistrationMessage(chatId, text, registrationData)
            isAdmin -> handleAdminMessage(chatId, text, adminState ?: AdminState.NONE)
            else -> {
                // Handle other commands/messages for registered users
                // This will be implemented later
            }
        }
    }

    private fun handleAdminMessage(chatId: Long, text: String, state: AdminState) {
        val lang = userService.getUserInfo(chatId).language
        if (state != AdminState.NONE) {
            handleAdminStateInput(chatId, text, state)
            return
        }
        when (text) {
            "/admin" -> showAdminPanel(chatId)
            messageSourceService.getMessage("admin.menu.stats", lang) -> showStatistics(chatId)
            messageSourceService.getMessage("admin.menu.operators", lang) -> listOperators(chatId)
            messageSourceService.getMessage("admin.menu.users", lang) -> listUsers(chatId)
            // Add more handlers for other admin keyboard buttons
            else -> {
                // Handle other admin commands or default behavior
                sendMessage(chatId, "Unknown command for admin.")
            }
        }
    }

    private fun handleAdminStateInput(chatId: Long, text: String, state: AdminState) {
        val lang = userService.getUserInfo(chatId).language
        try {
            when (state) {
                AdminState.WAITING_FOR_OPERATOR_TO_SET -> {
                    val targetChatId = text.toLong()
                    userService.setAsOperator(SetOperatorRequest(targetChatId, setOf(Lang.UZ))) // Default lang
                    sendMessage(chatId, "User $targetChatId is now an operator.")
                }

                AdminState.WAITING_FOR_OPERATOR_TO_REMOVE -> {
                    val targetChatId = text.toLong()
                    userService.removeOperator(targetChatId)
                    sendMessage(chatId, "User $targetChatId is no longer an operator.")
                }

                AdminState.WAITING_FOR_USER_TO_BLOCK -> {
                    val targetChatId = text.toLong()
                    userService.blockUser(BlockUserRequest(targetChatId, "Blocked by admin"))
                    sendMessage(chatId, "User $targetChatId has been blocked.")
                }

                AdminState.WAITING_FOR_USER_TO_UNBLOCK -> {
                    val targetChatId = text.toLong()
                    userService.unblockUser(targetChatId)
                    sendMessage(chatId, "User $targetChatId has been unblocked.")
                }

                AdminState.WAITING_FOR_BROADCAST_MESSAGE -> {
                    val users = userService.getActiveUsers()
                    users.forEach { user -> sendMessage(user.chatId, text) }
                    sendMessage(chatId, "Broadcast sent to ${users.size} users.")
                }

                else -> {}
            }
        } catch (e: Exception) {
            sendMessage(chatId, "Error: ${e.message}")
        } finally {
            adminStates.remove(chatId)
        }
    }

    private fun showAdminPanel(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        val message = SendMessage.builder()
            .chatId(chatId.toString())
            .text(messageSourceService.getMessage("admin.welcome", lang))
            .replyMarkup(keyboardFactory.adminMainKeyboard(lang))
            .build()
        bot.execute(message)
    }

    private fun showStatistics(chatId: Long) {
        val stats = userService.getStatistics()
        val sessionStats = sessionService.getSessionStatistics()
        val message = """
            📊 Statistics:
            - Total Users: ${stats.totalUsers}
            - Active Users: ${stats.activeUsers}
            - Blocked Users: ${stats.blockedUsers}
            - Total Operators: ${stats.totalOperators}
            - Total Sessions: ${sessionStats.totalSessions}
            - Active Sessions: ${sessionStats.activeSessions}
            - Waiting Sessions: ${sessionStats.waitingSessions}
        """.trimIndent()
        sendMessage(chatId, message)
    }

    private fun listOperators(chatId: Long) {
        val operators = operatorService.getAllOperators()
        val message = if (operators.isEmpty()) {
            "No operators found."
        } else {
            "Operators:" + operators.joinToString("") { "- ${it.name} (${it.chatId}) - ${it.status}" }
        }
        sendMessage(chatId, message)
    }

    private fun listUsers(chatId: Long) {
        val users = userService.getActiveUsers()
        val message = if (users.isEmpty()) {
            "No users found."
        } else {
            "Users:" + users.joinToString("") { "- ${it.name} (${it.chatId}) - ${it.status}" }
        }
        sendMessage(chatId, message)
    }

    private fun promptToSetOperator(chatId: Long) {
        adminStates[chatId] = AdminState.WAITING_FOR_OPERATOR_TO_SET
        sendMessage(chatId, "Enter the chat ID of the user to make an operator.")
    }

    private fun promptToRemoveOperator(chatId: Long) {
        adminStates[chatId] = AdminState.WAITING_FOR_OPERATOR_TO_REMOVE
        sendMessage(chatId, "Enter the chat ID of the operator to remove.")
    }

    private fun promptToBlockUser(chatId: Long) {
        adminStates[chatId] = AdminState.WAITING_FOR_USER_TO_BLOCK
        sendMessage(chatId, "Enter the chat ID of the user to block.")
    }

    private fun promptToUnblockUser(chatId: Long) {
        adminStates[chatId] = AdminState.WAITING_FOR_USER_TO_UNBLOCK
        sendMessage(chatId, "Enter the chat ID of the user to unblock.")
    }

    private fun promptForBroadcast(chatId: Long) {
        adminStates[chatId] = AdminState.WAITING_FOR_BROADCAST_MESSAGE
        sendMessage(chatId, "Enter the message to broadcast to all users.")
    }


    /**
     * Handle contact sharing (phone number)
     */
    private fun handleContact(update: Update) {
        val message = update.message ?: return
        val chatId = message.chatId
        val contact = message.contact ?: return
        val registrationData = registrationStates[chatId] ?: return

        if (registrationData.state == RegistrationState.ENTERING_PHONE) {
            val phoneNumber = contact.phoneNumber
            if (phoneNumber.isNullOrBlank()) {
                val language = registrationData.language ?: Lang.UZ
                val invalidPhoneMessage = messageSourceService.getMessage("registration.phone.invalid", language)
                sendMessage(chatId, invalidPhoneMessage)
                return
            }
            completeRegistration(chatId, registrationData, phoneNumber)
        }
    }

    /**
     * Handle /start command
     */
    private fun handleStartCommand(chatId: Long, telegramUser: TelegramUser) {
        // Clear any existing registration state if user sends /start again
        registrationStates.remove(chatId)

        // Check if user exists
        val userExists = userService.isUserExists(chatId)

        if (userExists) {
            // User already registered - check if blocked
            val userInfo = try {
                userService.getUserInfo(chatId)
            } catch (e: Exception) {
                null
            }

            if (userInfo != null && userInfo.status == UserStatus.BLOCKED) {
                val message = messageSourceService.getMessage("start.blocked", userInfo.language)
                sendMessage(chatId, message)
                return
            }

            // User exists and is active - show main menu
            // This will be implemented later for showing main menu
            val welcomeMessage =
                messageSourceService.getMessage("start.welcome", userInfo?.language ?: Lang.UZ, telegramUser.firstName ?: "User")
            sendMessage(chatId, welcomeMessage)
        } else {
            // New user - start registration
            startRegistration(chatId, telegramUser)
        }
    }

    /**
     * Start registration process - show language selection
     */
    private fun startRegistration(chatId: Long, telegramUser: TelegramUser) {
        registrationStates[chatId] = RegistrationData(state = RegistrationState.SELECTING_LANGUAGE)

        val welcomeMessage = messageSourceService.getMessage("start.welcome", Lang.UZ, telegramUser.firstName ?: "User")
        val selectLanguageMessage = messageSourceService.getMessage("start.select.language", Lang.UZ)

        val message = SendMessage.builder()
            .chatId(chatId.toString())
            .text("$welcomeMessage\n\n$selectLanguageMessage")
            .replyMarkup(keyboardFactory.languageSelectionKeyboard())
            .build()

        try {
            bot.execute(message)
        } catch (e: TelegramApiException) {
            e.printStackTrace()
        }
    }

    /**
     * Handle language selection callback
     */
    private fun handleLanguageSelection(chatId: Long, callbackData: String) {
        val language = when (callbackData) {
            "lang_uz" -> Lang.UZ
            "lang_ru" -> Lang.RU
            "lang_en" -> Lang.EN
            else -> return
        }

        val registrationData = registrationStates[chatId]
        if (registrationData == null || registrationData.state != RegistrationState.SELECTING_LANGUAGE) {
            return
        }

        // Update registration state
        registrationStates[chatId] = registrationData.copy(
            state = RegistrationState.ENTERING_NAME,
            language = language
        )

        // Ask for name
        val enterNameMessage = messageSourceService.getMessage("registration.enter.name", language)
        sendMessage(chatId, enterNameMessage)
    }

    /**
     * Handle text messages during registration
     */
    private fun handleRegistrationMessage(chatId: Long, text: String, registrationData: RegistrationData) {
        when (registrationData.state) {
            RegistrationState.ENTERING_NAME -> {
                // Validate name (not empty, reasonable length)
                if (text.isBlank() || text.length < 2 || text.length > 100) {
                    val language = registrationData.language ?: Lang.UZ
                    val enterNameMessage = messageSourceService.getMessage("registration.enter.name", language)
                    sendMessage(chatId, enterNameMessage)
                    return
                }

                // Update state to ask for phone
                registrationStates[chatId] = registrationData.copy(
                    state = RegistrationState.ENTERING_PHONE,
                    name = text.trim()
                )

                // Ask for phone number with contact button
                val language = registrationData.language ?: Lang.UZ
                val enterPhoneMessage = messageSourceService.getMessage("registration.enter.phone", language)

                val message = SendMessage.builder()
                    .chatId(chatId.toString())
                    .text(enterPhoneMessage)
                    .replyMarkup(keyboardFactory.requestContactKeyboard(language))
                    .build()

                try {
                    bot.execute(message)
                } catch (e: TelegramApiException) {
                    e.printStackTrace()
                }
            }

            RegistrationState.ENTERING_PHONE -> {
                // User might have typed phone number instead of sharing contact
                val phoneNumber = text.trim()
                if (isValidPhoneNumber(phoneNumber)) {
                    completeRegistration(chatId, registrationData, phoneNumber)
                } else {
                    val language = registrationData.language ?: Lang.UZ
                    val invalidPhoneMessage = messageSourceService.getMessage("registration.phone.invalid", language)
                    sendMessage(chatId, invalidPhoneMessage)
                }
            }

            else -> {
                // Should not happen
            }
        }
    }

    /**
     * Complete registration and create user
     */
    private fun completeRegistration(chatId: Long, registrationData: RegistrationData, phoneNumber: String) {
        val language = registrationData.language ?: Lang.UZ
        val name = registrationData.name

        if (name.isNullOrBlank()) {
            // This should not happen, but handle it gracefully
            sendMessage(chatId, messageSourceService.getMessage("message.error", language))
            registrationStates.remove(chatId)
            return
        }

        // Normalize phone number (remove spaces, dashes, etc. but keep + if present)
        val normalizedPhone = phoneNumber.trim()

        try {
            // Register user
            val request = UserRegisterRequest(
                chatId = chatId,
                name = name.trim(),
                phoneNumber = normalizedPhone,
                language = language
            )

            val userResponse = userService.registerUser(request)

            // Remove registration state
            registrationStates.remove(chatId)

            // Send welcome message with main menu
            val welcomeMessage = messageSourceService.getMessage("registration.complete", language, userResponse.name)
            val keyboard = keyboardFactory.userMainKeyboard(language)

            val message = SendMessage.builder()
                .chatId(chatId.toString())
                .text(welcomeMessage)
                .replyMarkup(keyboard)
                .build()

            bot.execute(message)
        } catch (e: Exception) {
            e.printStackTrace()
            sendMessage(chatId, messageSourceService.getMessage("message.error", language))
            // Remove registration state on error so user can try again
            registrationStates.remove(chatId)
        }
    }

    /**
     * Validate phone number format
     */
    private fun isValidPhoneNumber(phone: String): Boolean {
        if (phone.isBlank()) return false
        // Remove common characters but keep digits
        val cleaned = phone.replace(Regex("[\\s\\-\\(\\)]"), "")
        // Allow phone numbers with or without + prefix, 7-15 digits
        // Pattern: optional + followed by 7-15 digits
        return cleaned.matches(Regex("(\\+?\\d{7,15})"))
    }

    /**
     * Helper method to send simple text message
     */
    private fun sendMessage(chatId: Long, text: String) {
        val message = SendMessage.builder()
            .chatId(chatId.toString())
            .text(text)
            .build()

        try {
            bot.execute(message)
        } catch (e: TelegramApiException) {
            e.printStackTrace()
        }
    }
}
