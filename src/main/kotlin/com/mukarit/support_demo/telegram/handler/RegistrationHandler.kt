package com.mukarit.support_demo.telegram.handler

import com.mukarit.support_demo.dto.UserRegisterRequest
import com.mukarit.support_demo.enums.Lang
import com.mukarit.support_demo.enums.RegistrationState
import com.mukarit.support_demo.enums.Role
import com.mukarit.support_demo.service.MessageSourceService
import com.mukarit.support_demo.service.UserService
import com.mukarit.support_demo.telegram.keyboard.KeyboardFactory
import org.springframework.stereotype.Component
import org.telegram.telegrambots.meta.api.methods.send.SendMessage
import org.telegram.telegrambots.meta.api.objects.User as TelegramUser

data class RegistrationData(
    val state: RegistrationState,
    val language: Lang? = null,
    val name: String? = null
)

@Component
class RegistrationHandler(
    private val userService: UserService,
    private val messageSourceService: MessageSourceService,
    private val keyboardFactory: KeyboardFactory,
    private val uiHandler: UIHandler
) {
    private val registrationStates = mutableMapOf<Long, RegistrationData>()

    fun isRegistering(chatId: Long): Boolean = registrationStates.containsKey(chatId)

    fun startRegistration(chatId: Long, telegramUser: TelegramUser) {
        registrationStates[chatId] = RegistrationData(state = RegistrationState.SELECTING_LANGUAGE)

        val welcomeMessage = messageSourceService.getMessage("start.welcome", Lang.UZ, telegramUser.firstName)
        val selectLanguageMessage = messageSourceService.getMessage("start.select.language", Lang.UZ)

        val message = SendMessage.builder()
            .chatId(chatId.toString())
            .text("$welcomeMessage\n\n$selectLanguageMessage")
            .replyMarkup(keyboardFactory.languageSelectionKeyboard())
            .build()

        uiHandler.execute(message)
    }

    fun handleLanguageSelection(chatId: Long, callbackData: String, onComplete: (Lang) -> Unit) {
        val language = when (callbackData) {
            "lang_uz" -> Lang.UZ
            "lang_ru" -> Lang.RU
            "lang_en" -> Lang.EN
            else -> return
        }

        val registrationData = registrationStates[chatId]
        if (registrationData == null || registrationData.state != RegistrationState.SELECTING_LANGUAGE) {
            onComplete(language)
            return
        }

        registrationStates[chatId] = registrationData.copy(
            state = RegistrationState.ENTERING_NAME,
            language = language
        )

        val enterNameMessage = messageSourceService.getMessage("registration.enter.name", language)
        uiHandler.sendMessage(chatId, enterNameMessage)
    }

    fun handleRegistrationMessage(chatId: Long, text: String, onComplete: (Lang, Role) -> Unit) {
        val registrationData = registrationStates[chatId] ?: return

        when (registrationData.state) {
            RegistrationState.ENTERING_NAME -> {
                if (text.isBlank() || text.length < 2 || text.length > 100) {
                    val language = registrationData.language ?: Lang.UZ
                    val enterNameMessage = messageSourceService.getMessage("registration.enter.name", language)
                    uiHandler.sendMessage(chatId, enterNameMessage)
                    return
                }

                registrationStates[chatId] = registrationData.copy(
                    state = RegistrationState.ENTERING_PHONE,
                    name = text.trim()
                )

                val language = registrationData.language ?: Lang.UZ
                val enterPhoneMessage = messageSourceService.getMessage("registration.enter.phone", language)

                val message = SendMessage.builder()
                    .chatId(chatId.toString())
                    .text(enterPhoneMessage)
                    .replyMarkup(keyboardFactory.requestContactKeyboard(language))
                    .build()

                uiHandler.execute(message)
            }

            RegistrationState.ENTERING_PHONE -> {
                val phoneNumber = text.trim()
                if (isValidPhoneNumber(phoneNumber)) {
                    completeRegistration(chatId, registrationData, phoneNumber, onComplete)
                }
                else {
                    val language = registrationData.language ?: Lang.UZ
                    val invalidPhoneMessage = messageSourceService.getMessage("registration.phone.invalid", language)
                    uiHandler.sendMessage(chatId, invalidPhoneMessage)
                }
            }
            else -> {}
        }
    }

    fun handleContact(chatId: Long, phoneNumber: String?, onComplete: (Lang, Role) -> Unit) {
        val registrationData = registrationStates[chatId] ?: return

        if (registrationData.state == RegistrationState.ENTERING_PHONE) {
            if (phoneNumber.isNullOrBlank()) {
                val language = registrationData.language ?: Lang.UZ
                val invalidPhoneMessage = messageSourceService.getMessage("registration.phone.invalid", language)
                uiHandler.sendMessage(chatId, invalidPhoneMessage)
                return
            }
            completeRegistration(chatId, registrationData, phoneNumber, onComplete)
        }
    }

    private fun completeRegistration(chatId: Long, registrationData: RegistrationData, phoneNumber: String, onComplete: (Lang, Role) -> Unit) {
        val language = registrationData.language ?: Lang.UZ
        val name = registrationData.name

        if (name.isNullOrBlank()) {
            uiHandler.sendMessage(chatId, messageSourceService.getMessage("message.error", language, "Name is missing"))
            registrationStates.remove(chatId)
            return
        }

        try {
            val request = UserRegisterRequest(
                chatId = chatId,
                name = name.trim(),
                phoneNumber = phoneNumber.trim(),
                language = language
            )

            val userResponse = userService.registerUser(request)
            registrationStates.remove(chatId)

            val registrationCompleteMessage =
                messageSourceService.getMessage("registration.complete", language, userResponse.name)

            uiHandler.sendMessage(chatId, registrationCompleteMessage)
            onComplete(language, userResponse.role)
        } catch (e: Exception) {
            e.printStackTrace()
            uiHandler.sendMessage(chatId, messageSourceService.getMessage("message.error", language, e.message ?: ""))
            registrationStates.remove(chatId)
        }
    }

    fun clearRegistration(chatId: Long) {
        registrationStates.remove(chatId)
    }

    private fun isValidPhoneNumber(phone: String): Boolean {
        if (phone.isBlank()) return false
        val cleaned = phone.replace(Regex("[\\s\\-()]"), "")
        return cleaned.matches(Regex("(\\+?\\d{7,15})"))
    }
}
