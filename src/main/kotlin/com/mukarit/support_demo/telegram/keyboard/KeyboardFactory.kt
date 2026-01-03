package com.mukarit.support_demo.telegram.keyboard

import com.mukarit.support_demo.enums.Lang
import com.mukarit.support_demo.service.MessageSourceService
import org.springframework.stereotype.Component
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardButton
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow

@Component
class KeyboardFactory(
    private val messageSourceService: MessageSourceService
) {

    fun languageSelectionKeyboard(): InlineKeyboardMarkup {
        val keyboard = InlineKeyboardMarkup()
        val rows = mutableListOf<List<InlineKeyboardButton>>()

        val row = listOf(
            InlineKeyboardButton.builder()
                .text("🇺🇿 O'zbekcha")
                .callbackData("lang_uz")
                .build(),
            InlineKeyboardButton.builder()
                .text("🇷🇺 Русский")
                .callbackData("lang_ru")
                .build(),
            InlineKeyboardButton.builder()
                .text("🇬🇧 English")
                .callbackData("lang_en")
                .build()
        )

        rows.add(row)
        keyboard.keyboard = rows

        return keyboard
    }

    fun userMainKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true
        keyboard.oneTimeKeyboard = false

        val rows = mutableListOf<KeyboardRow>()

        val row1 = KeyboardRow()
        row1.add(KeyboardButton(messageSourceService.getMessage("user.menu.support", lang)))
        rows.add(row1)

        val row2 = KeyboardRow()
        row2.add(KeyboardButton(messageSourceService.getMessage("user.menu.history", lang)))
        row2.add(KeyboardButton(messageSourceService.getMessage("user.menu.settings", lang)))
        rows.add(row2)

        keyboard.keyboard = rows
        return keyboard
    }

    fun activeChatKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true

        val rows = mutableListOf<KeyboardRow>()

        val row1 = KeyboardRow()
        row1.add(KeyboardButton(
            messageSourceService.getMessage("session.close.button", lang)
        ))
        rows.add(row1)

        keyboard.keyboard = rows
        return keyboard
    }

    fun operatorOfflineKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true

        val rows = mutableListOf<KeyboardRow>()

        val row1 = KeyboardRow()
        row1.add(KeyboardButton(messageSourceService.getMessage("operator.menu.online", lang)))
        rows.add(row1)

        val row2 = KeyboardRow()
        row2.add(KeyboardButton(messageSourceService.getMessage("operator.menu.languages", lang)))
        row2.add(KeyboardButton(messageSourceService.getMessage("operator.menu.stats", lang)))
        rows.add(row2)

        keyboard.keyboard = rows
        return keyboard
    }

    fun operatorOnlineKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true

        val rows = mutableListOf<KeyboardRow>()

        val row1 = KeyboardRow()
        row1.add(KeyboardButton(messageSourceService.getMessage("operator.menu.break", lang)))
        row1.add(KeyboardButton(messageSourceService.getMessage("operator.menu.offline", lang)))
        rows.add(row1)

        val row2 = KeyboardRow()
        row2.add(KeyboardButton(messageSourceService.getMessage("operator.menu.languages", lang)))
        row2.add(KeyboardButton(messageSourceService.getMessage("operator.menu.stats", lang)))
        rows.add(row2)

        keyboard.keyboard = rows
        return keyboard
    }

    fun operatorBreakKeyboard(lang: Lang): InlineKeyboardMarkup {
        val keyboard = InlineKeyboardMarkup()
        val rows = mutableListOf<List<InlineKeyboardButton>>()

        val row = listOf(
            InlineKeyboardButton.builder()
                .text(messageSourceService.getMessage("operator.break.end", lang))
                .callbackData("end_break")
                .build()
        )

        rows.add(row)
        keyboard.keyboard = rows

        return keyboard
    }

    fun adminMainKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true

        val rows = mutableListOf<KeyboardRow>()

        val row1 = KeyboardRow()
        row1.add(KeyboardButton(messageSourceService.getMessage("admin.menu.operator", lang)))
        row1.add(KeyboardButton(messageSourceService.getMessage("admin.menu.user", lang)))
        rows.add(row1)

        val row2 = KeyboardRow()
        row2.add(KeyboardButton(messageSourceService.getMessage("admin.menu.stats", lang)))
        row2.add(KeyboardButton(messageSourceService.getMessage("admin.menu.sessions", lang)))
        rows.add(row2)

        val row3 = KeyboardRow()
        row3.add(KeyboardButton(messageSourceService.getMessage("admin.menu.search", lang)))
        rows.add(row3)

        keyboard.keyboard = rows
        return keyboard
    }

    fun adminOperatorMainKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true

        val row1 = KeyboardRow()
        row1.add(KeyboardButton(messageSourceService.getMessage("admin.operator.new", lang)))
        row1.add(KeyboardButton(messageSourceService.getMessage("admin.operator.remove", lang)))

        val row2 = KeyboardRow()
        row2.add(KeyboardButton(messageSourceService.getMessage("admin.operator.list", lang)))
        row2.add(KeyboardButton(messageSourceService.getMessage("menu.back", lang)))
        keyboard.keyboard = listOf(row1, row2)
        return keyboard
    }

    fun adminUserMainKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true

        val row1 = KeyboardRow()
        row1.add(KeyboardButton(messageSourceService.getMessage("admin.user.block", lang)))
        row1.add(KeyboardButton(messageSourceService.getMessage("admin.user.unblock", lang)))

        val row2 = KeyboardRow()
        row2.add(KeyboardButton(messageSourceService.getMessage("admin.user.list", lang)))
        row2.add(KeyboardButton(messageSourceService.getMessage("admin.user.blocklist", lang)))

        val row3 = KeyboardRow()
        row3.add(KeyboardButton(messageSourceService.getMessage("menu.back", lang)))
        keyboard.keyboard = listOf(row1, row2, row3)
        return keyboard
    }

    fun ratingKeyboard(sessionId: Long): InlineKeyboardMarkup {
        val keyboard = InlineKeyboardMarkup()
        val rows = mutableListOf<List<InlineKeyboardButton>>()

        val row = listOf(
            InlineKeyboardButton.builder().text("⭐ 1").callbackData("rate_${sessionId}_1").build(),
            InlineKeyboardButton.builder().text("⭐ 2").callbackData("rate_${sessionId}_2").build(),
            InlineKeyboardButton.builder().text("⭐ 3").callbackData("rate_${sessionId}_3").build(),
            InlineKeyboardButton.builder().text("⭐ 4").callbackData("rate_${sessionId}_4").build(),
            InlineKeyboardButton.builder().text("⭐ 5").callbackData("rate_${sessionId}_5").build()
        )

        rows.add(row)
        keyboard.keyboard = rows

        return keyboard
    }

    fun operatorLanguageSelectionKeyboard(selectedLanguages: Set<Lang>): InlineKeyboardMarkup {
        val keyboard = InlineKeyboardMarkup()
        val rows = mutableListOf<List<InlineKeyboardButton>>()

        val row = listOf(
            InlineKeyboardButton.builder()
                .text(if (Lang.UZ in selectedLanguages) "✅ 🇺🇿 UZ" else "🇺🇿 UZ")
                .callbackData("toggle_lang_UZ")
                .build(),
            InlineKeyboardButton.builder()
                .text(if (Lang.RU in selectedLanguages) "✅ 🇷🇺 RU" else "🇷🇺 RU")
                .callbackData("toggle_lang_RU")
                .build(),
            InlineKeyboardButton.builder()
                .text(if (Lang.EN in selectedLanguages) "✅ 🇬🇧 EN" else "🇬🇧 EN")
                .callbackData("toggle_lang_EN")
                .build()
        )

        rows.add(row)

        val row2 = listOf(
            InlineKeyboardButton.builder()
                .text("💾 Saqlash")
                .callbackData("toggle_lang_save")
                .build()
        )
        rows.add(row2)

        keyboard.keyboard = rows
        return keyboard
    }

    fun requestContactKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true
        keyboard.oneTimeKeyboard = true

        val rows = mutableListOf<KeyboardRow>()

        val row1 = KeyboardRow()
        val button = KeyboardButton(
            messageSourceService.getMessage("contact.share.button", lang)
        )
        button.requestContact = true
        row1.add(button)
        rows.add(row1)

        keyboard.keyboard = rows
        return keyboard
    }

    fun closeSessionConfirmationKeyboard(sessionId: Long, lang: Lang): InlineKeyboardMarkup {
        val keyboard = InlineKeyboardMarkup()
        val rows = mutableListOf<List<InlineKeyboardButton>>()

        val row = listOf(
            InlineKeyboardButton.builder()
                .text(messageSourceService.getMessage("session.confirm.yes", lang))
                .callbackData("close_session_$sessionId")
                .build(),
            InlineKeyboardButton.builder()
                .text(messageSourceService.getMessage("session.confirm.no", lang))
                .callbackData("cancel")
                .build()
        )

        rows.add(row)
        keyboard.keyboard = rows

        return keyboard
    }
}
