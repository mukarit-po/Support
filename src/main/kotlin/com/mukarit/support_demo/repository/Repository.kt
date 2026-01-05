package com.mukarit.support_demo.repository

import com.mukarit.support_demo.entity.*
import com.mukarit.support_demo.enums.*

import jakarta.persistence.EntityManager
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.domain.Specification
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.support.JpaEntityInformation
import org.springframework.data.jpa.repository.support.SimpleJpaRepository
import org.springframework.data.repository.NoRepositoryBean
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param


@NoRepositoryBean
interface BaseRepository<T : BaseEntity> : JpaRepository<T, Long>, JpaSpecificationExecutor<T> {
    fun findByIdAndDeletedFalse(id: Long): T?
    fun trash(id: Long): T?
    fun trashList(ids: List<Long>): List<T?>
    fun findAllNotDeleted(): List<T>
    fun findAllNotDeleted(pageable: Pageable): Page<T>
}


open class BaseRepositoryImpl<T : BaseEntity>(
    entityInformation: JpaEntityInformation<T, Long>, entityManager: EntityManager
) : SimpleJpaRepository<T, Long>(entityInformation, entityManager), BaseRepository<T> {

    val isNotDeletedSpecification = Specification<T> { root, _, cb -> cb.equal(root.get<Boolean>("deleted"), false) }

    override fun findByIdAndDeletedFalse(id: Long) = findByIdOrNull(id)?.run { if (deleted) null else this }

    @Transactional
    override fun trash(id: Long): T? = findByIdOrNull(id)?.run {
        deleted = true
        save(this)
    }

    override fun findAllNotDeleted(): List<T> = findAll(isNotDeletedSpecification)
    override fun findAllNotDeleted(pageable: Pageable): Page<T> = findAll(isNotDeletedSpecification, pageable)
    override fun trashList(ids: List<Long>): List<T?> = ids.map { trash(it) }
}

@Repository
interface UserRepository : BaseRepository<User>{
    fun findByChatId(chatId: Long): User?
    fun findByPhoneNumber(phoneNumber: String): User?
    fun existsByChatId(chatId: Long): Boolean
    fun countByRole(role: Role): Long
    fun countByUserStatus(status: UserStatus): Long
    fun findByUserStatus(status: UserStatus): List<User>
    fun existsByPhoneNumber(phoneNumber: String): Boolean
}


@Repository
interface OperatorRepository : BaseRepository<Operator>{
    @Query("select o from Operator o where o.user.chatId = :chatId")
    fun findByUserChatId(@Param("chatId") chatId: Long): Operator?
    fun findByUser(user: User): Operator?
    fun findByOperatorStatus(status: OperatorStatus): List<Operator>

    @Query("SELECT o FROM Operator o JOIN o.supportedLanguages l WHERE o.operatorStatus = :status AND l = :language AND o.deleted = false")
    fun findAvailable(
        @Param("status") status: OperatorStatus,
        @Param("language") language: Lang
    ): List<Operator>

    fun findBySupportedLanguagesContaining(language: Lang): List<Operator>
}


@Repository
interface SessionRepository : BaseRepository<Session>{
    fun findByUserAndChatStatus(user: User, status: SessionStatus): Session?
    fun findByOperatorAndChatStatus(operator: Operator, status: SessionStatus): Session?
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findFirstByChatStatusOrderByCreatedDateAsc(status: SessionStatus): Session?
    fun findAllByOperatorAndChatStatus(operator: Operator, status: SessionStatus): List<Session>
    fun findByUserOrderByCreatedDateDesc(user: User): List<Session>
    fun findByOperatorOrderByCreatedDateDesc(operator: Operator): List<Session>
    fun findByChatStatus(status: SessionStatus): List<Session>
    fun countByChatStatus(status: SessionStatus): Long
    fun countByCreatedDateAfter(date: LocalDateTime): Long
    fun countByOperatorAndRatingForOperatorIsNotNull(operator: Operator): Long
}

@Repository
interface OperatorBreakRepository : BaseRepository<OperatorBreak>

@Repository
interface MessageRepository : BaseRepository<Message>{
    fun countBySession(session: Session): Int
    fun findBySessionOrderByCreatedDateAsc(session: Session): List<Message>
    fun findBySessionOrderByCreatedDateDesc(session: Session): List<Message>
    fun findBySessionAndTextContainingIgnoreCase(session: Session, text: String): List<Message>
    fun findBySessionAndMessageType(session: Session, type: MessageType): List<Message>
    fun countBySessionAndSenderType(session: Session, senderType: SenderType): Int
    fun countBySessionAndMessageType(session: Session, messageType: MessageType): Int
    fun countBySenderAndSenderType(sender: User, senderType: SenderType): Long
    fun findFirstBySessionOrderByCreatedDateAsc(session: Session): Message?
    fun findFirstBySessionOrderByCreatedDateDesc(session: Session): Message?
    fun findBySessionAndTelegramMessageId(session: Session, telegramMessageId: Int): Message?
    fun findBySessionAndForwardedMessageId(session: Session, forwardedMessageId: Int): Message?
}

@Repository
interface AdminActionRepository : BaseRepository<AdminAction>