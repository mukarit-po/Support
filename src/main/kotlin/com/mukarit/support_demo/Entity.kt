package com.mukarit.support_demo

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
import jakarta.persistence.Temporal
import jakarta.persistence.TemporalType
import org.hibernate.annotations.ColumnDefault
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.LocalDateTime
import java.util.Date


@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class BaseEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    @CreatedDate @Temporal(TemporalType.TIMESTAMP) var createdDate: Date? = null,
    @LastModifiedDate @Temporal(TemporalType.TIMESTAMP) var modifiedDate: Date? = null,
    @CreatedBy var createdBy: String? = null,
    @LastModifiedBy var lastModifiedBy: String? = null,
    @Column(nullable = false) @ColumnDefault(value = "false") var deleted: Boolean = false,
)

@Entity
@Table(name = "\"user\"")
class User(
    val name: String = "",
    val chatId: Long = 0,
    val phoneNumber: String = "",
    @Enumerated(EnumType.STRING)
    var role: Role,
    @Enumerated(EnumType.STRING)
    var userStatus: UserStatus = UserStatus.ACTIVE,
    @Enumerated(EnumType.STRING)
    val language: Lang = Lang.UZ,
    var ifBlockedTheReason: String? = null
) : BaseEntity()

@Entity
class Operator(
    @OneToOne val user: User,
    @Enumerated(EnumType.STRING) var operatorStatus: OperatorStatus = OperatorStatus.ACTIVE,
    val languages: Lang = Lang.UZ,
    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(
        name = "operator_languages",
        joinColumns = [JoinColumn(name = "operator_id")]
    )
    @Column(name = "language")
    val supportedLanguages: MutableSet<Lang> = mutableSetOf(),
    var rating: Double = 0.0,
    var numberOfSessions: Int = 0,
    @Enumerated(EnumType.STRING) val language: Lang = Lang.UZ
): BaseEntity()

@Entity
class Session(
    @ManyToOne var operator: Operator?,
    @ManyToOne val user: User,
    val waitingSince: LocalDateTime? = null,
    var operatorAssignedAt: LocalDateTime? = null,
    @Enumerated(EnumType.STRING)
    var chatStatus: SessionStatus = SessionStatus.ACTIVE,
    var ratingForOperator: Double? = null,
    var startedAt: LocalDateTime = LocalDateTime.now(),
    var closedAt: LocalDateTime? = null,
    var closedBy: Long?,
    var userFeedback: String? = null
) : BaseEntity()

@Entity
class Message(
    val senderChatId: Long,  // ✅ Sodda
    @ManyToOne
    val sender: User,
    @Enumerated(EnumType.STRING)
    val senderType: SenderType,
    val messageType: MessageType,
    val text: String? = null,
    @ManyToOne
    val session: Session? = null,
    val sentAt: LocalDateTime = LocalDateTime.now(),
    val fileId: String? = null
):BaseEntity()

@Entity
class AdminAction(
    val adminChatId: Long,           // Qaysi admin
    val adminName: String,            // Admin ismi (tez ko'rish uchun)

    @Enumerated(EnumType.STRING)
    val actionType: AdminActionType,  // Qanday action

    val targetChatId: Long? = null,   // Kimga (user/operator)
    val targetName: String? = null,   // Nomi

    val sessionId: Long? = null,      // Agar session bilan bog'liq bo'lsa

    val oldValue: String? = null,     // O'zgartishdan oldin
    val newValue: String? = null,     // O'zgartishdan keyin

    val reason: String? = null,       // Sabab/izoh

    val timestamp: LocalDateTime = LocalDateTime.now()
) : BaseEntity()

@Entity class OperatorBreak(
    val operatorChatId: Long,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime? = null,
    val reason: String? = null
): BaseEntity()