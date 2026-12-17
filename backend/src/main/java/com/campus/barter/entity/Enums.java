package com.campus.barter.entity;

public final class Enums {

    private Enums() {
    }

    public enum Role {
        STUDENT,
        ADMIN
    }

    public enum UserStatus {
        ACTIVE,
        DISABLED
    }

    public enum CertStatus {
        UNVERIFIED("未认证"),
        PENDING("待审核"),
        VERIFIED("已认证"),
        REJECTED("已驳回");

        private final String label;

        CertStatus(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum ConditionLevel {
        NEW("全新"),
        LIKE_NEW("99新"),
        GOOD("9成新"),
        FAIR("8成新"),
        WORN("明显使用痕迹");

        private final String label;

        ConditionLevel(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum ItemStatus {
        ON_SHELF("在架"),
        OFF_SHELF("已下架"),
        PENDING_REVIEW("待审核"),
        REJECTED("审核驳回"),
        LOCKED("交换锁定中"),
        EXCHANGED("已交换"),
        FORCE_OFF_SHELF("强制下架");

        private final String label;

        ItemStatus(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum ExchangeStatus {
        PENDING("意向中"),
        ACCEPTED("已接受"),
        BOTH_CONFIRMED("双方确认"),
        AWAITING_MEETUP("待履约"),
        COMPLETED("已完成"),
        REJECTED("已拒绝"),
        CANCELLED("已取消"),
        ARBITRATION_CANCELLED("仲裁取消");

        private final String label;

        ExchangeStatus(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        public boolean isActive() {
            return this == PENDING || this == ACCEPTED || this == BOTH_CONFIRMED || this == AWAITING_MEETUP;
        }

        public boolean isLockedPhase() {
            return this == ACCEPTED || this == BOTH_CONFIRMED || this == AWAITING_MEETUP;
        }
    }

    public enum MessageType {
        TEXT,
        SYSTEM
    }

    public enum ReviewStatus {
        VISIBLE("正常展示"),
        HIDDEN("已屏蔽");

        private final String label;

        ReviewStatus(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum CreditChangeType {
        INIT("初始信用"),
        EXCHANGE_REVIEW("互评结算"),
        CERT_APPROVED("学号认证"),
        ADMIN_ADJUST("人工调整"),
        DISPUTE_PENALTY("纠纷追责"),
        REPORT_PENALTY("违规处置");

        private final String label;

        CreditChangeType(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum ReportTargetType {
        ITEM("物品"),
        USER("用户"),
        REVIEW("评价");

        private final String label;

        ReportTargetType(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum ReportStatus {
        PENDING("待处理"),
        RESOLVED("已处置"),
        DISMISSED("已驳回");

        private final String label;

        ReportStatus(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum NotificationType {
        EXCHANGE,
        MESSAGE,
        REVIEW,
        CREDIT,
        AUDIT,
        REPORT,
        SYSTEM
    }

    public enum LiableParty {
        NONE("无责"),
        INITIATOR("发起方"),
        RECIPIENT("接收方");

        private final String label;

        LiableParty(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }
}
