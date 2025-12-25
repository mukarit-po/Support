package com.mukarit.support_demo

import java.util.Locale

enum class Role {
    USER, OPERATOR, ADMIN
}

enum class UserStatus {
    ACTIVE, INACTIVE, BLOCKED
}

enum class Lang(val code: String) {
    UZ("uz"),
    RU("ru"),
    EN("en");

    fun toLocale(): Locale = Locale(code)
}

enum class OperatorStatus {
    ACTIVE, ONLINE, BUSY, BREAK, OFFLINE
}

enum class SessionStatus {
    ACTIVE, WAITING, CLOSED
}

enum class AdminActionType {
    SET_OPERATOR,
    REMOVE_OPERATOR,
    BLOCK_USER,
    UNBLOCK_USER,
    DELETE_USER,
    SET_OPERATOR_OFFLINE,
    FORCE_BREAK_END,
    SEND_BROADCAST,
    SEND_BROADCAST_TO_OPERATOR,
    SEND_BROADCAST_TO_USER
}

enum class MessageType {
    TEXT, VOICE, VIDEO, AUDIO, DOCUMENT, PHOTO
}

enum class SenderType {
    OPERATOR, USER
}