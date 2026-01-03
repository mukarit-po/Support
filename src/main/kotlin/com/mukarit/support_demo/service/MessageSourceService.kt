package com.mukarit.support_demo.service

import com.mukarit.support_demo.enums.Lang
import org.springframework.context.MessageSource
import org.springframework.stereotype.Service
import java.util.Locale

@Service
class MessageSourceService(
    private val messageSource: MessageSource,
    private val userService: UserService
) {

    fun getMessage(key: String, locale: Locale, vararg args: Any?): String {
        return try {

            @Suppress("UNCHECKED_CAST")
            val argsArray = args as Array<out Any>
            messageSource.getMessage(key, argsArray, locale)
        } catch (e: Exception) {
            "??$key??"
        }
    }

    fun getMessage(key: String, lang: Lang, vararg args: Any?): String {
        val locale = when (lang) {
            Lang.UZ -> Locale("uz")
            Lang.RU -> Locale("ru")
            Lang.EN -> Locale.ENGLISH
        }
        return getMessage(key, locale, *args)
    }

    fun getMessageForUser(key: String, chatId: Long, vararg args: Any?): String {
        return try {
            val userInfo = userService.getUserInfo(chatId)
            getMessage(key, userInfo.language, *args)
        } catch (e: Exception) {
            getMessage(key, Lang.UZ, *args)
        }
    }
}