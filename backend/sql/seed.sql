-- 校园二手物品以物换物交换平台基础配置与分类标签初始数据
-- 说明：应用启动时 SeedDataInitializer 会自动在空库中写入完整的演示账号、物品、订单与统计数据；
-- 本脚本供直接使用 mysql 独立初始化基础分类、标签与系统参数使用。

use campus_barter;

insert ignore into item_category (name, icon, sort_order, enabled, created_at) values
('图书教材', 'Reading', 1, 1, now()),
('数码配件', 'Monitor', 2, 1, now()),
('生活用品', 'CoffeeCup', 3, 1, now()),
('运动健身', 'Basketball', 4, 1, now()),
('乐器文创', 'Headset', 5, 1, now()),
('服饰鞋包', 'ShoppingBag', 6, 1, now());

insert ignore into sys_config (config_key, config_value, label, description, updated_at) values
('initial_credit_score', '100', '新用户初始信用分', '新注册学生获得的默认信用分', now()),
('credit_complete_bonus', '2', '完成交换基础加分', '每次正常完成交换双方获得的基础信用分', now()),
('credit_five_star_delta', '5', '五星好评加分', '收到五星评价时获得的信用分加成', now()),
('credit_four_star_delta', '3', '四星好评加分', '收到四星评价时获得的信用分加成', now()),
('credit_two_star_delta', '-5', '二星差评扣分', '收到二星评价时扣除的信用分', now()),
('credit_one_star_delta', '-10', '一星差评扣分', '收到一星评价时扣除的信用分', now()),
('credit_cert_bonus', '5', '学号认证通过加分', '学生通过学号实名认证后奖励的信用分', now()),
('credit_dispute_penalty', '-15', '纠纷责任方扣分', '管理端纠纷仲裁判定为责任方时的默认扣分', now()),
('pending_timeout_hours', '72', '意向超时小时数', '交换意向超过设定小时未处理将自动关闭', now()),
('meetup_timeout_hours', '168', '履约超时小时数', '交换接受后超过设定小时未核销完成将自动取消并释放物品', now()),
('review_timeout_days', '7', '互评超时天数', '交换完成后超过设定天数未评价将按默认中评结算信用分', now()),
('sensitive_words', '违禁品,管制刀具,假证,代考,刷单,赌博,烟酒', '敏感词列表', '逗号分隔；发布或修改物品命中时进入待审核状态', now()),
('require_item_audit', 'false', '物品发布强制审核', '设为 true 时所有新发布物品均需管理员审核通过后上架', now());
