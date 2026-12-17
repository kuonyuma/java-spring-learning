package com.campus.barter.entity;

import com.campus.barter.entity.Enums.ExchangeStatus;
import com.campus.barter.entity.Enums.LiableParty;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "exchange_order")
public class ExchangeOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", nullable = false, unique = true, length = 32)
    private String orderNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "initiator_id", nullable = false)
    private User initiator;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offer_item_id", nullable = false)
    private Item offerItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "target_item_id", nullable = false)
    private Item targetItem;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ExchangeStatus status = ExchangeStatus.PENDING;

    @Column(name = "initial_message", length = 500)
    private String initialMessage;

    @Column(name = "initiator_confirmed", nullable = false)
    private Boolean initiatorConfirmed = false;

    @Column(name = "recipient_confirmed", nullable = false)
    private Boolean recipientConfirmed = false;

    @Column(name = "meetup_time")
    private LocalDateTime meetupTime;

    @Column(name = "meetup_location", length = 200)
    private String meetupLocation;

    @Column(name = "meetup_note", length = 255)
    private String meetupNote;

    @Column(name = "verify_code", length = 12)
    private String verifyCode;

    @Column(name = "code_verified", nullable = false)
    private Boolean codeVerified = false;

    @Column(name = "code_verified_at")
    private LocalDateTime codeVerifiedAt;

    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;

    @Column(name = "dispute_flag", nullable = false)
    private Boolean disputeFlag = false;

    @Column(name = "dispute_reason", length = 500)
    private String disputeReason;

    @Column(name = "dispute_by_user_id")
    private Long disputeByUserId;

    @Column(name = "arbitration_result", length = 500)
    private String arbitrationResult;

    @Enumerated(EnumType.STRING)
    @Column(name = "liable_party", length = 20)
    private LiableParty liableParty;

    @Column(name = "credit_settled", nullable = false)
    private Boolean creditSettled = false;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        if (this.updatedAt == null) {
            this.updatedAt = now;
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public User getInitiator() {
        return initiator;
    }

    public void setInitiator(User initiator) {
        this.initiator = initiator;
    }

    public User getRecipient() {
        return recipient;
    }

    public void setRecipient(User recipient) {
        this.recipient = recipient;
    }

    public Item getOfferItem() {
        return offerItem;
    }

    public void setOfferItem(Item offerItem) {
        this.offerItem = offerItem;
    }

    public Item getTargetItem() {
        return targetItem;
    }

    public void setTargetItem(Item targetItem) {
        this.targetItem = targetItem;
    }

    public ExchangeStatus getStatus() {
        return status;
    }

    public void setStatus(ExchangeStatus status) {
        this.status = status;
    }

    public String getInitialMessage() {
        return initialMessage;
    }

    public void setInitialMessage(String initialMessage) {
        this.initialMessage = initialMessage;
    }

    public Boolean getInitiatorConfirmed() {
        return initiatorConfirmed;
    }

    public void setInitiatorConfirmed(Boolean initiatorConfirmed) {
        this.initiatorConfirmed = initiatorConfirmed;
    }

    public Boolean getRecipientConfirmed() {
        return recipientConfirmed;
    }

    public void setRecipientConfirmed(Boolean recipientConfirmed) {
        this.recipientConfirmed = recipientConfirmed;
    }

    public LocalDateTime getMeetupTime() {
        return meetupTime;
    }

    public void setMeetupTime(LocalDateTime meetupTime) {
        this.meetupTime = meetupTime;
    }

    public String getMeetupLocation() {
        return meetupLocation;
    }

    public void setMeetupLocation(String meetupLocation) {
        this.meetupLocation = meetupLocation;
    }

    public String getMeetupNote() {
        return meetupNote;
    }

    public void setMeetupNote(String meetupNote) {
        this.meetupNote = meetupNote;
    }

    public String getVerifyCode() {
        return verifyCode;
    }

    public void setVerifyCode(String verifyCode) {
        this.verifyCode = verifyCode;
    }

    public Boolean getCodeVerified() {
        return codeVerified;
    }

    public void setCodeVerified(Boolean codeVerified) {
        this.codeVerified = codeVerified;
    }

    public LocalDateTime getCodeVerifiedAt() {
        return codeVerifiedAt;
    }

    public void setCodeVerifiedAt(LocalDateTime codeVerifiedAt) {
        this.codeVerifiedAt = codeVerifiedAt;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public void setCancelReason(String cancelReason) {
        this.cancelReason = cancelReason;
    }

    public Boolean getDisputeFlag() {
        return disputeFlag;
    }

    public void setDisputeFlag(Boolean disputeFlag) {
        this.disputeFlag = disputeFlag;
    }

    public String getDisputeReason() {
        return disputeReason;
    }

    public void setDisputeReason(String disputeReason) {
        this.disputeReason = disputeReason;
    }

    public Long getDisputeByUserId() {
        return disputeByUserId;
    }

    public void setDisputeByUserId(Long disputeByUserId) {
        this.disputeByUserId = disputeByUserId;
    }

    public String getArbitrationResult() {
        return arbitrationResult;
    }

    public void setArbitrationResult(String arbitrationResult) {
        this.arbitrationResult = arbitrationResult;
    }

    public LiableParty getLiableParty() {
        return liableParty;
    }

    public void setLiableParty(LiableParty liableParty) {
        this.liableParty = liableParty;
    }

    public Boolean getCreditSettled() {
        return creditSettled;
    }

    public void setCreditSettled(Boolean creditSettled) {
        this.creditSettled = creditSettled;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
