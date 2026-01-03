package com.mukarit.support_demo.telegram.handler

import com.mukarit.support_demo.dto.BlockUserRequest
import com.mukarit.support_demo.dto.SetOperatorRequest
import com.mukarit.support_demo.enums.AdminState
import com.mukarit.support_demo.service.MessageSourceService
import com.mukarit.support_demo.service.OperatorService
import com.mukarit.support_demo.service.SessionService
import com.mukarit.support_demo.service.UserService
import com.mukarit.support_demo.telegram.keyboard.KeyboardFactory
import org.springframework.stereotype.Component
import org.telegram.telegrambots.meta.api.methods.send.SendMessage

@Component
class AdminHandler(
    private val userService: UserService,
    private val operatorService: OperatorService,
    private val sessionService: SessionService,
    private val messageSourceService: MessageSourceService,
    private val keyboardFactory: KeyboardFactory,
    private val uiHandler: UIHandler
) {
    private val adminStates = mutableMapOf<Long, AdminState>()

    fun handleAdminMessage(chatId: Long, text: String) {
        val lang = userService.getUserInfo(chatId).language
        val state = adminStates[chatId]
        if (state != null) {
            handleAdminStateInput(chatId, text, state)
            return
        }

        when (text) {
            messageSourceService.getMessage("admin.menu.stats", lang) -> showStatistics(chatId)
            messageSourceService.getMessage("admin.menu.operator", lang) -> showAdminOperatorPanel(chatId)
            messageSourceService.getMessage("admin.menu.user", lang) -> showAdminUserPanel(chatId)
            messageSourceService.getMessage("admin.menu.sessions", lang) -> listActiveSessions(chatId)
            messageSourceService.getMessage("admin.menu.broadcast", lang) -> promptForBroadcast(chatId)
            messageSourceService.getMessage("admin.operator.new", lang) -> promptToSetOperator(chatId)
            messageSourceService.getMessage("admin.operator.remove", lang) -> promptToRemoveOperator(chatId)
            messageSourceService.getMessage("admin.operator.list", lang) -> listOperators(chatId)
            messageSourceService.getMessage("admin.user.block", lang) -> promptToBlockUser(chatId)
            messageSourceService.getMessage("admin.user.unblock", lang) -> promptToUnblockUser(chatId)
            messageSourceService.getMessage("admin.user.list", lang) -> listUsers(chatId)
            messageSourceService.getMessage("admin.user.blocklist", lang) -> listBlockedUsers(chatId)
            messageSourceService.getMessage("menu.back", lang) -> showAdminPanel(chatId)
            messageSourceService.getMessage("admin.menu.search", lang) -> promptToSearchById(chatId)
            else -> showAdminPanel(chatId)
        }
    }

    private fun handleAdminStateInput(chatId: Long, text: String, state: AdminState) {
        val lang = userService.getUserInfo(chatId).language
        try {
            if (state == AdminState.WAITING_FOR_BROADCAST_MESSAGE) {
                val allUsers = userService.getActiveUsers()
                var successCount = 0
                for (u in allUsers) {
                    try {
                        val userLang = u.language
                        uiHandler.sendMessage(u.chatId, messageSourceService.getMessage("admin.broadcast.prefix", userLang, text))
                        successCount++
                    } catch (e: Exception) {
                    }
                }
                uiHandler.sendMessage(chatId, messageSourceService.getMessage("admin.broadcast.success", lang, successCount))
                adminStates.remove(chatId)
                return
            }

            val targetChatId = text.toLong()
            when (state) {
                AdminState.WAITING_FOR_OPERATOR_TO_SET -> {
                    userService.setAsOperator(SetOperatorRequest(targetChatId, setOf(lang)))
                    uiHandler.sendMessage(chatId, messageSourceService.getMessage("admin.operator.success.new", lang, targetChatId))
                }
                AdminState.WAITING_FOR_OPERATOR_TO_REMOVE -> {
                    userService.removeOperator(targetChatId)
                    uiHandler.sendMessage(chatId, messageSourceService.getMessage("admin.operator.success.remove", lang, targetChatId))
                }
                AdminState.WAITING_FOR_USER_TO_BLOCK -> {
                    userService.blockUser(BlockUserRequest(targetChatId, "Blocked by admin"))
                    uiHandler.sendMessage(chatId, messageSourceService.getMessage("admin.user.success.block", lang, targetChatId))
                }
                AdminState.WAITING_FOR_USER_TO_UNBLOCK -> {
                    userService.unblockUser(targetChatId)
                    uiHandler.sendMessage(chatId, messageSourceService.getMessage("admin.user.success.unblock", lang, targetChatId))
                }
                AdminState.WAITING_FOR_SEARCH_USER -> {
                    val userInfo = userService.getUserInfo(targetChatId)
                    uiHandler.sendMessage(
                        chatId,
                        messageSourceService.getMessage("admin.user.info", lang, userInfo.name, userInfo.chatId, userInfo.status, userInfo.role)
                    )
                }
                else -> {}
            }
        } catch (e: Exception) {
            uiHandler.sendMessage(chatId, messageSourceService.getMessage("message.error", lang, e.message ?: ""))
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
        uiHandler.execute(message)
    }

    private fun showAdminOperatorPanel(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        val message = SendMessage.builder()
            .chatId(chatId.toString())
            .text(messageSourceService.getMessage("admin.operator.welcome", lang))
            .replyMarkup(keyboardFactory.adminOperatorMainKeyboard(lang))
            .build()
        uiHandler.execute(message)
    }

    private fun showAdminUserPanel(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        val message = SendMessage.builder()
            .chatId(chatId.toString())
            .text(messageSourceService.getMessage("admin.user.welcome", lang))
            .replyMarkup(keyboardFactory.adminUserMainKeyboard(lang))
            .build()
        uiHandler.execute(message)
    }

    private fun showStatistics(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        val stats = userService.getStatistics()
        val sessionStats = sessionService.getSessionStatistics()
        val message = messageSourceService.getMessage(
            "admin.stats", lang,
            stats.totalUsers, stats.activeUsers, stats.blockedUsers, stats.totalOperators,
            sessionStats.totalSessions, sessionStats.activeSessions, sessionStats.waitingSessions
        )
        uiHandler.sendMessage(chatId, message)
    }

    private fun listOperators(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        val operators = operatorService.getAllOperators()
        val message = if (operators.isEmpty()) {
            messageSourceService.getMessage("admin.operator.list.empty", lang)
        } else {
            val title = messageSourceService.getMessage("admin.operator.list.title", lang)
            val items = operators.joinToString("\n") {
                messageSourceService.getMessage("admin.operator.list.item", lang, it.name, it.chatId, it.status)
            }
            "$title\n$items"
        }
        uiHandler.sendMessage(chatId, message)
    }

    private fun listUsers(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        val users = userService.getActiveUsers()
        val message = if (users.isEmpty()) {
            messageSourceService.getMessage("admin.user.list.empty", lang)
        } else {
            val title = messageSourceService.getMessage("admin.user.list.title", lang)
            val items = users.joinToString("\n") {
                messageSourceService.getMessage("admin.user.list.item", lang, it.name, it.chatId, it.status)
            }
            "$title\n$items"
        }
        uiHandler.sendMessage(chatId, message)
    }

    private fun listBlockedUsers(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        val users = userService.getBlockedUsers()
        val message = if (users.isEmpty()) {
            messageSourceService.getMessage("admin.user.blocklist.empty", lang)
        } else {
            val title = messageSourceService.getMessage("admin.user.blocklist.title", lang)
            val items = users.joinToString("\n") {
                messageSourceService.getMessage("admin.user.list.item", lang, it.name, it.chatId, it.status)
            }
            "$title\n$items"
        }
        uiHandler.sendMessage(chatId, message)
    }

    private fun listActiveSessions(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        val sessions = sessionService.getActiveSessions()
        val message = if (sessions.isEmpty()) {
            messageSourceService.getMessage("admin.session.list.empty", lang)
        } else {
            val title = messageSourceService.getMessage("admin.session.list.title", lang)
            val items = sessions.joinToString("\n") {
                messageSourceService.getMessage("admin.session.list.item", lang, it.id, it.userName, it.operatorName ?: "None")
            }
            "$title\n$items"
        }
        uiHandler.sendMessage(chatId, message)
    }

    private fun promptToSetOperator(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        adminStates[chatId] = AdminState.WAITING_FOR_OPERATOR_TO_SET
        uiHandler.sendMessage(chatId, messageSourceService.getMessage("admin.operator.prompt.new", lang))
    }

    private fun promptToRemoveOperator(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        adminStates[chatId] = AdminState.WAITING_FOR_OPERATOR_TO_REMOVE
        uiHandler.sendMessage(chatId, messageSourceService.getMessage("admin.operator.prompt.remove", lang))
    }

    private fun promptToBlockUser(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        adminStates[chatId] = AdminState.WAITING_FOR_USER_TO_BLOCK
        uiHandler.sendMessage(chatId, messageSourceService.getMessage("admin.user.prompt.block", lang))
    }

    private fun promptToUnblockUser(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        adminStates[chatId] = AdminState.WAITING_FOR_USER_TO_UNBLOCK
        uiHandler.sendMessage(chatId, messageSourceService.getMessage("admin.user.prompt.unblock", lang))
    }

    private fun promptToSearchById(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        adminStates[chatId] = AdminState.WAITING_FOR_SEARCH_USER
        uiHandler.sendMessage(chatId, messageSourceService.getMessage("admin.search.prompt", lang))
    }

    private fun promptForBroadcast(chatId: Long) {
        val lang = userService.getUserInfo(chatId).language
        adminStates[chatId] = AdminState.WAITING_FOR_BROADCAST_MESSAGE
        uiHandler.sendMessage(chatId, messageSourceService.getMessage("admin.broadcast.prompt", lang))
    }
}
