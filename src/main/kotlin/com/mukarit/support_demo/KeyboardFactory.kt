package com.mukarit.support_demo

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

    // ============================================
    // LANGUAGE SELECTION (Inline)
    // ============================================

    fun languageSelectionKeyboard(): InlineKeyboardMarkup {
        val keyboard = InlineKeyboardMarkup()
        val rows = mutableListOf<List<InlineKeyboardButton>>()

        // Row 1: UZ, RU, EN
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

    // ============================================
    // USER MAIN MENU (Reply Keyboard)
    // ============================================

    fun userMainKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true
        keyboard.oneTimeKeyboard = false

        val rows = mutableListOf<KeyboardRow>()

        // Row 1: Yordam so'rash
        val row1 = KeyboardRow()
        row1.add(KeyboardButton(messageSourceService.getMessage("user.menu.support", lang)))
        rows.add(row1)

        // Row 2: Tarix | Sozlamalar
        val row2 = KeyboardRow()
        row2.add(KeyboardButton(messageSourceService.getMessage("user.menu.history", lang)))
        row2.add(KeyboardButton(messageSourceService.getMessage("user.menu.settings", lang)))
        rows.add(row2)

        keyboard.keyboard = rows
        return keyboard
    }

    // ============================================
    // USER ACTIVE CHAT KEYBOARD
    // ============================================

    fun activeChatKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true

        val rows = mutableListOf<KeyboardRow>()

        // Row 1: Suhbatni yakunlash
        val row1 = KeyboardRow()
        row1.add(KeyboardButton(
            messageSourceService.getMessage("session.close.button", lang)
                ?: "❌ Suhbatni yakunlash"
        ))
        rows.add(row1)

        keyboard.keyboard = rows
        return keyboard
    }

    // ============================================
    // OPERATOR MAIN MENU
    // ============================================

    fun operatorMainKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true

        val rows = mutableListOf<KeyboardRow>()

        // Row 1: Online | Offline
        val row1 = KeyboardRow()
        row1.add(KeyboardButton(messageSourceService.getMessage("operator.menu.online", lang)))
        row1.add(KeyboardButton(messageSourceService.getMessage("operator.menu.offline", lang)))
        rows.add(row1)

        // Row 2: Tanaffus | Tillar
        val row2 = KeyboardRow()
        row2.add(KeyboardButton(messageSourceService.getMessage("operator.menu.break", lang)))
        row2.add(KeyboardButton(messageSourceService.getMessage("operator.menu.languages", lang)))
        rows.add(row2)

        // Row 3: Statistika
        val row3 = KeyboardRow()
        row3.add(KeyboardButton(messageSourceService.getMessage("operator.menu.stats", lang)))
        rows.add(row3)

        keyboard.keyboard = rows
        return keyboard
    }

    // ============================================
    // OPERATOR ONLINE KEYBOARD
    // ============================================

    fun operatorOnlineKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true

        val rows = mutableListOf<KeyboardRow>()

        // Row 1: Tanaffus | Offline
        val row1 = KeyboardRow()
        row1.add(KeyboardButton("☕ " + messageSourceService.getMessage("operator.menu.break", lang)))
        row1.add(KeyboardButton("🔴 " + messageSourceService.getMessage("operator.menu.offline", lang)))
        rows.add(row1)

        keyboard.keyboard = rows
        return keyboard
    }

    // ============================================
    // OPERATOR BREAK KEYBOARD
    // ============================================

    fun operatorBreakKeyboard(lang: Lang): InlineKeyboardMarkup {
        val keyboard = InlineKeyboardMarkup()
        val rows = mutableListOf<List<InlineKeyboardButton>>()

        val row = listOf(
            InlineKeyboardButton.builder()
                .text("✅ " + messageSourceService.getMessage("operator.break.end", lang, "Qaytish"))
                .callbackData("end_break")
                .build()
        )

        rows.add(row)
        keyboard.keyboard = rows

        return keyboard
    }

    // ============================================
    // ADMIN MAIN MENU
    // ============================================

    fun adminMainKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true

        val rows = mutableListOf<KeyboardRow>()

        // Row 1: Operatorlar | Sessionlar
        val row1 = KeyboardRow()
        row1.add(KeyboardButton(messageSourceService.getMessage("admin.menu.operators", lang)))
        row1.add(KeyboardButton(messageSourceService.getMessage("admin.menu.sessions", lang)))
        rows.add(row1)

        // Row 2: Statistika | Userlar
        val row2 = KeyboardRow()
        row2.add(KeyboardButton(messageSourceService.getMessage("admin.menu.stats", lang)))
        row2.add(KeyboardButton(messageSourceService.getMessage("admin.menu.users", lang)))
        rows.add(row2)

        keyboard.keyboard = rows
        return keyboard
    }

    // ============================================
    // RATING KEYBOARD (Inline)
    // ============================================

    fun ratingKeyboard(sessionId: Long): InlineKeyboardMarkup {
        val keyboard = InlineKeyboardMarkup()
        val rows = mutableListOf<List<InlineKeyboardButton>>()

        // Row 1: ⭐ 1-5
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

    // ============================================
    // OPERATOR LANGUAGE SELECTION (Inline)
    // ============================================

    fun operatorLanguageSelectionKeyboard(selectedLanguages: Set<Lang>): InlineKeyboardMarkup {
        val keyboard = InlineKeyboardMarkup()
        val rows = mutableListOf<List<InlineKeyboardButton>>()

        // Row 1: UZ, RU, EN (checkmark if selected)
        val row = listOf(
            InlineKeyboardButton.builder()
                .text(if (Lang.UZ in selectedLanguages) "✅ 🇺🇿 UZ" else "🇺🇿 UZ")
                .callbackData("op_lang_uz")
                .build(),
            InlineKeyboardButton.builder()
                .text(if (Lang.RU in selectedLanguages) "✅ 🇷🇺 RU" else "🇷🇺 RU")
                .callbackData("op_lang_ru")
                .build(),
            InlineKeyboardButton.builder()
                .text(if (Lang.EN in selectedLanguages) "✅ 🇬🇧 EN" else "🇬🇧 EN")
                .callbackData("op_lang_en")
                .build()
        )

        rows.add(row)

        // Row 2: Saqlash
        val row2 = listOf(
            InlineKeyboardButton.builder()
                .text("💾 Saqlash")
                .callbackData("op_lang_save")
                .build()
        )
        rows.add(row2)

        keyboard.keyboard = rows
        return keyboard
    }

    // ============================================
    // REQUEST CONTACT KEYBOARD
    // ============================================

    fun requestContactKeyboard(lang: Lang): ReplyKeyboardMarkup {
        val keyboard = ReplyKeyboardMarkup()
        keyboard.resizeKeyboard = true
        keyboard.oneTimeKeyboard = true

        val rows = mutableListOf<KeyboardRow>()

        // Row 1: Telefon raqamni yuborish
        val row1 = KeyboardRow()
        val button = KeyboardButton(
            messageSourceService.getMessage("contact.share.button", lang, "📱 Telefon raqamni yuborish")
        )
        button.requestContact = true
        row1.add(button)
        rows.add(row1)

        keyboard.keyboard = rows
        return keyboard
    }

    // ============================================
    // CLOSE SESSION CONFIRMATION (Inline)
    // ============================================

    fun closeSessionConfirmationKeyboard(sessionId: Long, lang: Lang): InlineKeyboardMarkup {
        val keyboard = InlineKeyboardMarkup()
        val rows = mutableListOf<List<InlineKeyboardButton>>()

        val row = listOf(
            InlineKeyboardButton.builder()
                .text("✅ " + messageSourceService.getMessage("session.confirm.yes", lang, "Ha"))
                .callbackData("close_session_$sessionId")
                .build(),
            InlineKeyboardButton.builder()
                .text("❌ " + messageSourceService.getMessage("session.confirm.no", lang, "Yo'q"))
                .callbackData("cancel")
                .build()
        )

        rows.add(row)
        keyboard.keyboard = rows

        return keyboard
    }
}