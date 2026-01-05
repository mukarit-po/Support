package com.mukarit.support_demo.enums

enum class Lang {
    UZ, RU, EN
}

enum class Role {
    USER, OPERATOR, ADMIN
}

enum class UserStatus {
    ACTIVE, BLOCKED
}

enum class OperatorStatus {
    ONLINE, OFFLINE, BUSY, BREAK
}

enum class SessionStatus {
    WAITING, ACTIVE, CLOSED
}

enum class MessageType {
    TEXT, PHOTO, DOCUMENT, VOICE, VIDEO
}

enum class SenderType {
    USER, OPERATOR
}

enum class AdminActionType {
    SET_OPERATOR, REMOVE_OPERATOR, BLOCK_USER, UNBLOCK_USER, BROADCAST, OTHER
}

enum class RegistrationState {
    SELECTING_LANGUAGE,
    ENTERING_NAME,
    ENTERING_PHONE
}

enum class AdminState {
    NONE,
    WAITING_FOR_OPERATOR_TO_SET,
    WAITING_FOR_OPERATOR_TO_REMOVE,
    WAITING_FOR_USER_TO_BLOCK,
    WAITING_FOR_USER_TO_UNBLOCK,
    WAITING_FOR_BROADCAST_MESSAGE,
    WAITING_FOR_SEARCH_USER
}
