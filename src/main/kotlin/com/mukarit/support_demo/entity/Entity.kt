package com.mukarit.support_demo.entity

import com.mukarit.support_demo.enums.*

import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.EntityListeners
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.OneToOne
import jakarta.persistence.Table
import org.hibernate.annotations.ColumnDefault
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.LocalDateTime


@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class BaseEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    @CreatedDate var createdDate: LocalDateTime? = null,
    @LastModifiedDate var modifiedDate: LocalDateTime? = null,
    @Column(nullable = false) @ColumnDefault(value = "false") var deleted: Boolean = false
)

@Entity
@Table(name = "\"user\"")
class User(
    var name: String = "",
    var chatId: Long = 0L,
    var phoneNumber: String = "",
    @Enumerated(EnumType.STRING)
    var role: Role = Role.USER,
    @Enumerated(EnumType.STRING)
    var userStatus: UserStatus = UserStatus.ACTIVE,
    @Enumerated(EnumType.STRING)
    var language: Lang = Lang.UZ,
    var ifBlockedTheReason: String? = null
) : BaseEntity()

@Entity
class Operator(
    @OneToOne
    var user: User = User(),
    @Enumerated(EnumType.STRING)
    var operatorStatus: OperatorStatus = OperatorStatus.OFFLINE,
    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(
        name = "operator_languages",
        joinColumns = [JoinColumn(name = "operator_id")]
    )
    @Column(name = "language")
    var supportedLanguages: MutableSet<Lang> = mutableSetOf(),
    var rating: Double = 0.0,
    var numberOfSessions: Int = 0
): BaseEntity()

@Entity
class Session(
    @ManyToOne
    var operator: Operator? = null,
    @ManyToOne
    var user: User = User(),
    var waitingSince: LocalDateTime? = null,
    var operatorAssignedAt: LocalDateTime? = null,
    @Enumerated(EnumType.STRING)
    var chatStatus: SessionStatus = SessionStatus.ACTIVE,
    var ratingForOperator: Double? = null,
    var closedAt: LocalDateTime? = null,
    var closedBy: Long? = null,
    var userFeedback: String? = null
) : BaseEntity()

@Entity
class Message(
    @ManyToOne
    var sender: User = User(),
    @Enumerated(EnumType.STRING)
    var senderType: SenderType = SenderType.USER,
    @Enumerated(EnumType.STRING)
    var messageType: MessageType = MessageType.TEXT,
    var text: String? = null,
    @ManyToOne
    var session: Session? = null,
    var fileId: String? = null,
    var telegramMessageId: Int? = null,
    var forwardedMessageId: Int? = null,
    @ManyToOne
    var replyTo: Message? = null
): BaseEntity()

@Entity
class AdminAction(
    var adminChatId: Long = 0L,
    var adminName: String = "",
    @Enumerated(EnumType.STRING)
    var actionType: AdminActionType = AdminActionType.OTHER,
    var targetChatId: Long? = null,
    var targetName: String? = null,
    var sessionId: Long? = null,
    var oldValue: String? = null,
    var newValue: String? = null,
    var reason: String? = null
) : BaseEntity()

@Entity
class OperatorBreak(
    var operatorChatId: Long = 0L,
    var endTime: LocalDateTime? = null,
    var reason: String? = null
): BaseEntity()
