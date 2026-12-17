-- 校园二手物品以物换物交换平台 mysql 8 数据库建表脚本
-- 所有 sql 关键字及标识符均采用小写

create database if not exists campus_barter
    default character set utf8mb4
    default collate utf8mb4_unicode_ci;

use campus_barter;

create table if not exists sys_user (
    id bigint not null auto_increment,
    student_no varchar(32) not null,
    password_hash varchar(100) not null,
    nickname varchar(50) not null,
    avatar varchar(255) default null,
    phone varchar(32) default null,
    contact_info varchar(120) default null,
    campus varchar(64) default null,
    bio varchar(255) default null,
    role varchar(20) not null default 'STUDENT',
    status varchar(20) not null default 'ACTIVE',
    disable_reason varchar(255) default null,
    cert_status varchar(20) not null default 'UNVERIFIED',
    real_name varchar(50) default null,
    college varchar(80) default null,
    cert_image varchar(255) default null,
    cert_reject_reason varchar(255) default null,
    credit_score int not null default 100,
    completed_exchanges int not null default 0,
    created_at datetime not null,
    updated_at datetime not null,
    primary key (id),
    unique key uk_sys_user_student_no (student_no),
    key idx_sys_user_role_status (role, status),
    key idx_sys_user_cert_status (cert_status)
) engine=innodb default charset=utf8mb4;

create table if not exists item_category (
    id bigint not null auto_increment,
    name varchar(50) not null,
    icon varchar(50) default null,
    sort_order int not null default 0,
    enabled tinyint(1) not null default 1,
    created_at datetime not null,
    primary key (id),
    unique key uk_item_category_name (name)
) engine=innodb default charset=utf8mb4;

create table if not exists item_tag (
    id bigint not null auto_increment,
    name varchar(50) not null,
    category_id bigint default null,
    sort_order int not null default 0,
    enabled tinyint(1) not null default 1,
    created_at datetime not null,
    primary key (id),
    unique key uk_item_tag_name (name),
    key idx_item_tag_category (category_id)
) engine=innodb default charset=utf8mb4;

create table if not exists barter_item (
    id bigint not null auto_increment,
    owner_id bigint not null,
    category_id bigint not null,
    title varchar(120) not null,
    condition_level varchar(20) not null,
    description text not null,
    desired_desc varchar(255) not null,
    images_json text not null,
    status varchar(24) not null default 'ON_SHELF',
    audit_remark varchar(255) default null,
    view_count int not null default 0,
    favorite_count int not null default 0,
    deleted tinyint(1) not null default 0,
    version bigint not null default 0,
    created_at datetime not null,
    updated_at datetime not null,
    primary key (id),
    key idx_barter_item_owner (owner_id),
    key idx_barter_item_category_status (category_id, status),
    key idx_barter_item_status_created (status, created_at)
) engine=innodb default charset=utf8mb4;

create table if not exists item_own_tag (
    item_id bigint not null,
    tag_id bigint not null,
    primary key (item_id, tag_id),
    key idx_item_own_tag_tag (tag_id)
) engine=innodb default charset=utf8mb4;

create table if not exists item_desired_tag (
    item_id bigint not null,
    tag_id bigint not null,
    primary key (item_id, tag_id),
    key idx_item_desired_tag_tag (tag_id)
) engine=innodb default charset=utf8mb4;

create table if not exists item_favorite (
    id bigint not null auto_increment,
    user_id bigint not null,
    item_id bigint not null,
    created_at datetime not null,
    primary key (id),
    unique key uk_item_favorite_user_item (user_id, item_id),
    key idx_item_favorite_item (item_id)
) engine=innodb default charset=utf8mb4;

create table if not exists exchange_order (
    id bigint not null auto_increment,
    order_no varchar(32) not null,
    initiator_id bigint not null,
    recipient_id bigint not null,
    offer_item_id bigint not null,
    target_item_id bigint not null,
    status varchar(32) not null default 'PENDING',
    initial_message varchar(500) default null,
    initiator_confirmed tinyint(1) not null default 0,
    recipient_confirmed tinyint(1) not null default 0,
    meetup_time datetime default null,
    meetup_location varchar(200) default null,
    meetup_note varchar(255) default null,
    verify_code varchar(12) default null,
    code_verified tinyint(1) not null default 0,
    code_verified_at datetime default null,
    cancel_reason varchar(255) default null,
    dispute_flag tinyint(1) not null default 0,
    dispute_reason varchar(500) default null,
    dispute_by_user_id bigint default null,
    arbitration_result varchar(500) default null,
    liable_party varchar(20) default null,
    credit_settled tinyint(1) not null default 0,
    completed_at datetime default null,
    version bigint not null default 0,
    created_at datetime not null,
    updated_at datetime not null,
    primary key (id),
    unique key uk_exchange_order_no (order_no),
    key idx_exchange_order_initiator (initiator_id, status),
    key idx_exchange_order_recipient (recipient_id, status),
    key idx_exchange_order_items (offer_item_id, target_item_id),
    key idx_exchange_order_status_updated (status, updated_at)
) engine=innodb default charset=utf8mb4;

create table if not exists exchange_message (
    id bigint not null auto_increment,
    order_id bigint not null,
    sender_id bigint not null,
    content varchar(1000) not null,
    msg_type varchar(20) not null default 'TEXT',
    created_at datetime not null,
    primary key (id),
    key idx_exchange_message_order (order_id, created_at)
) engine=innodb default charset=utf8mb4;

create table if not exists exchange_review (
    id bigint not null auto_increment,
    order_id bigint not null,
    reviewer_id bigint not null,
    reviewee_id bigint not null,
    rating int not null,
    condition_match int not null,
    comment varchar(500) default null,
    auto_generated tinyint(1) not null default 0,
    status varchar(20) not null default 'VISIBLE',
    audit_remark varchar(255) default null,
    created_at datetime not null,
    primary key (id),
    unique key uk_exchange_review_order_reviewer (order_id, reviewer_id),
    key idx_exchange_review_reviewee (reviewee_id)
) engine=innodb default charset=utf8mb4;

create table if not exists credit_log (
    id bigint not null auto_increment,
    user_id bigint not null,
    delta int not null,
    balance_after int not null,
    change_type varchar(32) not null,
    reason varchar(255) not null,
    ref_id bigint default null,
    created_at datetime not null,
    primary key (id),
    key idx_credit_log_user_created (user_id, created_at)
) engine=innodb default charset=utf8mb4;

create table if not exists report_record (
    id bigint not null auto_increment,
    reporter_id bigint not null,
    target_type varchar(20) not null,
    target_id bigint not null,
    reason_category varchar(50) not null,
    description varchar(500) not null,
    evidence_image varchar(255) default null,
    status varchar(20) not null default 'PENDING',
    handle_action varchar(50) default null,
    handle_result varchar(500) default null,
    handled_by bigint default null,
    handled_at datetime default null,
    created_at datetime not null,
    primary key (id),
    key idx_report_record_status (status, created_at),
    key idx_report_record_reporter (reporter_id)
) engine=innodb default charset=utf8mb4;

create table if not exists notification (
    id bigint not null auto_increment,
    user_id bigint not null,
    type varchar(32) not null,
    title varchar(120) not null,
    content varchar(500) not null,
    ref_type varchar(32) default null,
    ref_id bigint default null,
    is_read tinyint(1) not null default 0,
    created_at datetime not null,
    primary key (id),
    key idx_notification_user_read (user_id, is_read, created_at)
) engine=innodb default charset=utf8mb4;

create table if not exists sys_banner (
    id bigint not null auto_increment,
    title varchar(100) not null,
    subtitle varchar(200) default null,
    image_url varchar(255) not null,
    link_url varchar(255) default null,
    sort_order int not null default 0,
    enabled tinyint(1) not null default 1,
    created_at datetime not null,
    primary key (id)
) engine=innodb default charset=utf8mb4;

create table if not exists sys_announcement (
    id bigint not null auto_increment,
    title varchar(120) not null,
    content text not null,
    pinned tinyint(1) not null default 0,
    enabled tinyint(1) not null default 1,
    created_at datetime not null,
    updated_at datetime not null,
    primary key (id)
) engine=innodb default charset=utf8mb4;

create table if not exists sys_config (
    config_key varchar(64) not null,
    config_value varchar(1000) not null,
    label varchar(100) not null,
    description varchar(255) default null,
    updated_at datetime not null,
    primary key (config_key)
) engine=innodb default charset=utf8mb4;

create table if not exists revoked_token (
    jti varchar(64) not null,
    expires_at datetime not null,
    primary key (jti),
    key idx_revoked_token_expires (expires_at)
) engine=innodb default charset=utf8mb4;
