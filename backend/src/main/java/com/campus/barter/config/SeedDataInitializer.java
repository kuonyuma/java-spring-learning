package com.campus.barter.config;

import com.campus.barter.entity.*;
import com.campus.barter.entity.Enums.*;
import com.campus.barter.repository.*;
import com.campus.barter.service.SystemConfigService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;

@Component
public class SeedDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDataInitializer.class);

    private final boolean seedEnabled;
    private final String uploadDir;
    private final SystemConfigService configService;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final ItemRepository itemRepository;
    private final ItemFavoriteRepository favoriteRepository;
    private final ExchangeOrderRepository orderRepository;
    private final ExchangeMessageRepository messageRepository;
    private final ExchangeReviewRepository reviewRepository;
    private final CreditLogRepository creditLogRepository;
    private final ReportRecordRepository reportRepository;
    private final NotificationRepository notificationRepository;
    private final BannerRepository bannerRepository;
    private final AnnouncementRepository announcementRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public SeedDataInitializer(
            @Value("${app.seed.enabled:true}") boolean seedEnabled,
            @Value("${app.upload.dir:./uploads}") String uploadDir,
            SystemConfigService configService,
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            TagRepository tagRepository,
            ItemRepository itemRepository,
            ItemFavoriteRepository favoriteRepository,
            ExchangeOrderRepository orderRepository,
            ExchangeMessageRepository messageRepository,
            ExchangeReviewRepository reviewRepository,
            CreditLogRepository creditLogRepository,
            ReportRecordRepository reportRepository,
            NotificationRepository notificationRepository,
            BannerRepository bannerRepository,
            AnnouncementRepository announcementRepository,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper
    ) {
        this.seedEnabled = seedEnabled;
        this.uploadDir = uploadDir;
        this.configService = configService;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.itemRepository = itemRepository;
        this.favoriteRepository = favoriteRepository;
        this.orderRepository = orderRepository;
        this.messageRepository = messageRepository;
        this.reviewRepository = reviewRepository;
        this.creditLogRepository = creditLogRepository;
        this.reportRepository = reportRepository;
        this.notificationRepository = notificationRepository;
        this.bannerRepository = bannerRepository;
        this.announcementRepository = announcementRepository;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(String... args) {
        configService.ensureDefaultConfigs();
        if (!seedEnabled) {
            return;
        }
        ensureDemoImages();
        if (userRepository.count() > 0) {
            return;
        }

        log.info("Initializing campus barter demo data...");
        LocalDateTime now = LocalDateTime.now();

        // 1. 账号初始化（1 名管理员 + 6 名学生）
        User admin = createUser("admin", "admin123", "平台管理员", Role.ADMIN, CertStatus.VERIFIED,
                120, 0, "行政楼", "校园物物交换平台运营管理", now.minusDays(14), "/uploads/demo/avatar-admin.svg");

        User u1 = createUser("20230001", "123456", "林晓舟", Role.STUDENT, CertStatus.VERIFIED,
                126, 4, "东校区", "计算机学院大三，喜欢数码外设与专业技术书籍", now.minusDays(12), "/uploads/demo/avatar-1.svg");
        u1.setRealName("林晓舟");
        u1.setCollege("计算机科学与技术学院");
        u1.setPhone("13800010001");
        u1.setContactInfo("微信号：linxiaozhou_cs");

        User u2 = createUser("20230002", "123456", "陈思远", Role.STUDENT, CertStatus.VERIFIED,
                114, 3, "东校区", "备战 408 考研，出闲置数码换学习资料", now.minusDays(10), "/uploads/demo/avatar-2.svg");
        u2.setRealName("陈思远");
        u2.setCollege("软件学院");
        u2.setPhone("13800010002");
        u2.setContactInfo("QQ：238801002");

        User u3 = createUser("20230003", "123456", "周雨桐", Role.STUDENT, CertStatus.VERIFIED,
                108, 2, "西校区", "建筑系手绘&摄影爱好者，爱护每一件小物", now.minusDays(8), "/uploads/demo/avatar-3.svg");
        u3.setRealName("周雨桐");
        u3.setCollege("建筑与设计学院");
        u3.setPhone("13800010003");
        u3.setContactInfo("微信号：yutong_design");

        User u4 = createUser("20230004", "123456", "王浩然", Role.STUDENT, CertStatus.VERIFIED,
                96, 1, "南校区", "羽毛球社团成员，热爱运动与音乐", now.minusDays(5), "/uploads/demo/avatar-4.svg");
        u4.setRealName("王浩然");
        u4.setCollege("电子信息工程学院");
        u4.setPhone("13800010004");
        u4.setContactInfo("微信号：haoran_sport");

        User u5 = createUser("20230005", "123456", "苏沐晴", Role.STUDENT, CertStatus.PENDING,
                100, 0, "西校区", "刚加入物物交换社区，已提交学号认证待审核", now.minusDays(2), "/uploads/demo/avatar-5.svg");
        u5.setRealName("苏沐晴");
        u5.setCollege("外国语学院");
        u5.setCertImage("/uploads/demo/cert-sample.svg");
        u5.setPhone("13800010005");
        u5.setContactInfo("微信号：muqing_lang");

        User u6 = createUser("20230006", "123456", "赵子昂", Role.STUDENT, CertStatus.UNVERIFIED,
                84, 1, "南校区", "宿舍好物整理中", now.minusDays(1), "/uploads/demo/avatar-6.svg");
        u6.setPhone("13800010006");
        u6.setContactInfo("QQ：99402006");

        userRepository.saveAll(List.of(admin, u1, u2, u3, u4, u5, u6));

        // 初始与示例信用流水
        saveCreditLog(u1.getId(), 100, 100, CreditChangeType.INIT, "注册账号获得初始信用分", null, now.minusDays(12));
        saveCreditLog(u1.getId(), 5, 105, CreditChangeType.CERT_APPROVED, "学号实名认证审核通过奖励", u1.getId(), now.minusDays(11));
        saveCreditLog(u1.getId(), 8, 113, CreditChangeType.EXCHANGE_REVIEW, "历史交换订单五星好评结算", null, now.minusDays(7));
        saveCreditLog(u1.getId(), 8, 121, CreditChangeType.EXCHANGE_REVIEW, "历史交换订单五星好评结算", null, now.minusDays(4));
        saveCreditLog(u1.getId(), 5, 126, CreditChangeType.ADMIN_ADJUST, "参与校园绿色循环周活动信用加分", admin.getId(), now.minusDays(2));

        saveCreditLog(u2.getId(), 100, 100, CreditChangeType.INIT, "注册账号获得初始信用分", null, now.minusDays(10));
        saveCreditLog(u2.getId(), 5, 105, CreditChangeType.CERT_APPROVED, "学号实名认证审核通过奖励", u2.getId(), now.minusDays(9));
        saveCreditLog(u2.getId(), 9, 114, CreditChangeType.EXCHANGE_REVIEW, "交换订单双向互评结算（完成+2，评分5星+5，成色+1）", null, now.minusDays(3));

        saveCreditLog(u3.getId(), 100, 100, CreditChangeType.INIT, "注册账号获得初始信用分", null, now.minusDays(8));
        saveCreditLog(u3.getId(), 8, 108, CreditChangeType.EXCHANGE_REVIEW, "交换订单双向互评结算", null, now.minusDays(3));

        saveCreditLog(u6.getId(), 100, 100, CreditChangeType.INIT, "注册账号获得初始信用分", null, now.minusDays(1));
        saveCreditLog(u6.getId(), -16, 84, CreditChangeType.ADMIN_ADJUST, "曾爽约迟到提醒扣分", admin.getId(), now.minusHours(12));

        // 2. 分类与标签
        Category catBook = saveCategory("图书教材", "Reading", 1);
        Category catDigital = saveCategory("数码配件", "Monitor", 2);
        Category catLife = saveCategory("生活用品", "CoffeeCup", 3);
        Category catSport = saveCategory("运动健身", "Basketball", 4);
        Category catArt = saveCategory("乐器文创", "Headset", 5);
        Category catBag = saveCategory("服饰鞋包", "ShoppingBag", 6);

        Tag tKaoyan = saveTag("考研教材", catBook.getId(), 1);
        Tag tCourse = saveTag("专业课资料", catBook.getId(), 2);
        Tag tNovel = saveTag("课外读物", catBook.getId(), 3);
        Tag tKeyboard = saveTag("机械键盘", catDigital.getId(), 4);
        Tag tHeadphone = saveTag("蓝牙耳机", catDigital.getId(), 5);
        Tag tPadAcc = saveTag("平板配件", catDigital.getId(), 6);
        Tag tCamera = saveTag("相机配件", catDigital.getId(), 7);
        Tag tLamp = saveTag("护眼台灯", catLife.getId(), 8);
        Tag tStorage = saveTag("桌面收纳", catLife.getId(), 9);
        Tag tCoffee = saveTag("咖啡器具", catLife.getId(), 10);
        Tag tBadminton = saveTag("羽毛球拍", catSport.getId(), 11);
        Tag tSkate = saveTag("滑板代步", catSport.getId(), 12);
        Tag tFitness = saveTag("健身器材", catSport.getId(), 13);
        Tag tGuitar = saveTag("民谣吉他", catArt.getId(), 14);
        Tag tJournal = saveTag("手账文创", catArt.getId(), 15);
        Tag tBackpack = saveTag("通勤双肩包", catBag.getId(), 16);

        // 3. 校园闲置物品（精心构造双向标签交集！）
        // 林晓舟（u1）：出《408考研全套教材》、出《手冲咖啡壶》，想要【机械键盘】【蓝牙耳机】【护眼台灯】
        Item i1 = saveItem(u1, catBook, "王道 408 考研四件套 + 手写高分笔记", ConditionLevel.LIKE_NEW,
                "数据结构、计组、操作系统、计网全套最新版，重点章节有彩色标签与错题整理，无撕页无污损。",
                "期望换一把无线机械键盘、降噪蓝牙耳机或桌面护眼台灯",
                List.of("/uploads/demo/item-books.svg", "/uploads/demo/item-notes.svg"),
                ItemStatus.ON_SHELF, Set.of(tKaoyan, tCourse), Set.of(tKeyboard, tHeadphone, tLamp),
                64, 9, now.minusDays(6));

        Item i2 = saveItem(u1, catLife, "泰摩栗子手冲咖啡滤杯 + 细口壶套装", ConditionLevel.GOOD,
                "宿舍偶尔手冲使用，清洗非常干净，附送半包 V60 滤纸，适合早八提神。",
                "期望换羽毛球拍、桌面收纳架或双肩包",
                List.of("/uploads/demo/item-coffee.svg"),
                ItemStatus.ON_SHELF, Set.of(tCoffee, tStorage), Set.of(tBadminton, tBackpack, tStorage),
                42, 5, now.minusDays(4));

        // 陈思远（u2）：出《RK84 无线机械键盘》，想要【考研教材】【专业课资料】——与 u1 的 i1 形成完美双向奔赴！
        Item i3 = saveItem(u2, catDigital, "RK84 三模热插拔机械键盘（茶轴白光）", ConditionLevel.LIKE_NEW,
                "支持蓝牙/2.4G/有线三模切换，茶轴手感轻柔不扰室友，箱说全、带拔轴器与原装数据线。",
                "备考急需计算机考研教材、408 专业课复习资料",
                List.of("/uploads/demo/item-keyboard.svg", "/uploads/demo/item-desk.svg"),
                ItemStatus.ON_SHELF, Set.of(tKeyboard, tPadAcc), Set.of(tKaoyan, tCourse),
                98, 16, now.minusDays(5));

        Item i4 = saveItem(u2, catDigital, "漫步者头戴式主动降噪蓝牙耳机", ConditionLevel.GOOD,
                "图书馆自习神器，耳罩无起皮，满电续航 40 小时以上，附收纳袋与音频线。",
                "期望换考研专业课资料、护眼台灯或咖啡器具",
                List.of("/uploads/demo/item-headphone.svg"),
                ItemStatus.ON_SHELF, Set.of(tHeadphone), Set.of(tKaoyan, tLamp, tCoffee),
                73, 11, now.minusDays(3));

        // 周雨桐（u3）：出《米家护眼台灯 Pro》、《复古胶片相机包与手账礼盒》
        Item i5 = saveItem(u3, catLife, "米家国 AA 级护眼学习台灯 1S 增强版", ConditionLevel.LIKE_NEW,
                "光线均匀无频闪，可无级调色温亮度，支持小爱同学和旋钮调节，毕业前置换。",
                "期望换手冲咖啡器具、考研教材或蓝牙耳机",
                List.of("/uploads/demo/item-lamp.svg"),
                ItemStatus.ON_SHELF, Set.of(tLamp, tStorage), Set.of(tCoffee, tKaoyan, tHeadphone),
                56, 8, now.minusDays(4));

        Item i6 = saveItem(u3, catArt, "国风和纸胶带 + 活页手账本大礼包", ConditionLevel.NEW,
                "全新未拆封多卷文创胶带、印章和 A5 巴川纸手账本，画画做笔记都很出片。",
                "期望换课外读物、桌面收纳盒或通勤双肩包",
                List.of("/uploads/demo/item-journal.svg"),
                ItemStatus.ON_SHELF, Set.of(tJournal), Set.of(tNovel, tStorage, tBackpack),
                39, 6, now.minusDays(3));

        // 王浩然（u4）：出《尤尼克斯羽毛球拍》、《41寸民谣木吉他》
        Item i7 = saveItem(u4, catSport, "尤尼克斯天斧入门碳素羽毛球拍（含拍套）", ConditionLevel.GOOD,
                "全碳素超轻拍框，已拉 24 磅耐打线，刚缠全新吸汗手胶，无掉漆磕碰。",
                "期望换蓝牙耳机、咖啡器具或机械键盘",
                List.of("/uploads/demo/item-badminton.svg"),
                ItemStatus.ON_SHELF, Set.of(tBadminton, tFitness), Set.of(tHeadphone, tCoffee, tKeyboard),
                51, 7, now.minusDays(3));

        Item i8 = saveItem(u4, catArt, "雅马哈 F310 41寸初学民谣木吉他", ConditionLevel.GOOD,
                "音色温暖弦距低，不打品，附带加厚琴包、变调夹与电子调音器。",
                "期望换相机配件、平板配件或滑板代步",
                List.of("/uploads/demo/item-guitar.svg"),
                ItemStatus.ON_SHELF, Set.of(tGuitar), Set.of(tCamera, tPadAcc, tSkate),
                85, 13, now.minusDays(2));

        // 苏沐晴（u5）：出《通勤防泼水电脑双肩包》、《雅思英语原版小说》
        Item i9 = saveItem(u5, catBag, "极简通勤 15.6 寸防泼水双肩背包", ConditionLevel.LIKE_NEW,
                "背负轻便分区合理，可放下笔记本电脑和雨伞水杯，仅背过两次几乎全新。",
                "期望换手账文创、护眼台灯或咖啡器具",
                List.of("/uploads/demo/item-bag.svg"),
                ItemStatus.ON_SHELF, Set.of(tBackpack), Set.of(tJournal, tLamp, tCoffee),
                34, 4, now.minusDays(2));

        Item i10 = saveItem(u5, catBook, "英文原版文学小说合集 5 册（含书签）", ConditionLevel.LIKE_NEW,
                "企鹅经典英文原版读物，纸张干净无涂写，非常适合提升阅读语感。",
                "期望换手账文创、羽毛球拍或健身器材",
                List.of("/uploads/demo/item-novel.svg"),
                ItemStatus.ON_SHELF, Set.of(tNovel), Set.of(tJournal, tBadminton, tFitness),
                29, 3, now.minusDays(1));

        // 赵子昂（u6）：1 件在架 + 1 件待审核物品（供管理员演示审核）
        Item i11 = saveItem(u6, catSport, "四轮枫木长板滑板（校园代步专用）", ConditionLevel.FAIR,
                "大轮子静音顺滑，板面略有正常磨痕，轴承刚保养过，宿舍到教学楼代步很方便。",
                "期望换民谣吉他、蓝牙耳机或通勤双肩包",
                List.of("/uploads/demo/item-skate.svg"),
                ItemStatus.ON_SHELF, Set.of(tSkate, tFitness), Set.of(tGuitar, tHeadphone, tBackpack),
                47, 5, now.minusDays(1));

        Item i12Pending = saveItem(u6, catLife, "宿舍折叠小书桌 + 多层收纳架（含待审备注测试）", ConditionLevel.GOOD,
                "床上折叠书桌加桌面增高收纳架，稳固不晃动。待管理员审核确认图文无误后上架。",
                "期望换课外读物或桌面收纳小物",
                List.of("/uploads/demo/item-desk.svg"),
                ItemStatus.PENDING_REVIEW, Set.of(tStorage), Set.of(tNovel, tStorage),
                0, 0, now.minusHours(5));
        i12Pending.setAuditRemark("系统抽检进入人工审核队列");
        itemRepository.save(i12Pending);

        // 历史已交换物品（支撑已完成订单与 ECharts 统计数据）
        Item histOffer1 = saveItem(u1, catDigital, "罗技无线静音鼠标 Pebble", ConditionLevel.LIKE_NEW,
                "轻薄静音鼠标，适合图书馆使用，已完成交换。", "换专业教材",
                List.of("/uploads/demo/item-desk.svg"), ItemStatus.EXCHANGED, Set.of(tPadAcc), Set.of(tCourse),
                31, 4, now.minusDays(9));
        Item histTarget1 = saveItem(u2, catBook, "深入理解计算机系统 CSAPP 英文影印版", ConditionLevel.GOOD,
                "经典计算机体系结构教材，已完成交换。", "换数码外设",
                List.of("/uploads/demo/item-books.svg"), ItemStatus.EXCHANGED, Set.of(tCourse), Set.of(tPadAcc),
                44, 6, now.minusDays(9));

        Item histOffer2 = saveItem(u3, catArt, "富士拍立得相纸 2 盒", ConditionLevel.NEW,
                "全新未拆封白边相纸，已完成交换。", "换桌面好物",
                List.of("/uploads/demo/item-journal.svg"), ItemStatus.EXCHANGED, Set.of(tCamera, tJournal), Set.of(tStorage),
                27, 5, now.minusDays(6));
        Item histTarget2 = saveItem(u4, catSport, "迪卡侬防滑瑜伽垫 + 弹力带", ConditionLevel.LIKE_NEW,
                "加厚 10mm 瑜伽垫，已完成交换。", "换文创相机配件",
                List.of("/uploads/demo/item-badminton.svg"), ItemStatus.EXCHANGED, Set.of(tFitness), Set.of(tCamera),
                33, 3, now.minusDays(6));

        // 锁定中物品（支撑待履约订单与纠纷仲裁演示订单）
        Item lockOfferMeetup = saveItem(u3, catDigital, "iPad 磁吸电容笔（支持倾斜压感）", ConditionLevel.LIKE_NEW,
                "配 2 个备用笔尖，磁吸充电，写笔记延迟极低。", "换护眼台灯或咖啡器具",
                List.of("/uploads/demo/item-desk.svg"), ItemStatus.LOCKED, Set.of(tPadAcc), Set.of(tCoffee),
                22, 3, now.minusDays(3));
        Item lockTargetMeetup = saveItem(u1, catBook, "算法导论第四版精装中文版", ConditionLevel.LIKE_NEW,
                "几乎全新仅翻阅前两章，无划线。", "换平板配件",
                List.of("/uploads/demo/item-books.svg"), ItemStatus.LOCKED, Set.of(tCourse), Set.of(tPadAcc),
                28, 4, now.minusDays(3));

        Item disputeOffer = saveItem(u6, catDigital, "便携蓝牙小音箱", ConditionLevel.FAIR,
                "续航约 6 小时，外壳有轻微划痕。", "换运动器材",
                List.of("/uploads/demo/item-headphone.svg"), ItemStatus.LOCKED, Set.of(tHeadphone), Set.of(tFitness),
                19, 1, now.minusDays(2));
        Item disputeTarget = saveItem(u4, catSport, "斯伯丁室内外通用篮球 7 号", ConditionLevel.GOOD,
                "手感良好气密性佳，带打气筒。", "换蓝牙设备",
                List.of("/uploads/demo/item-badminton.svg"), ItemStatus.LOCKED, Set.of(tFitness), Set.of(tHeadphone),
                24, 2, now.minusDays(2));

        // 收藏示例
        saveFavorite(u1.getId(), i3);
        saveFavorite(u1.getId(), i5);
        saveFavorite(u2.getId(), i1);

        // 4. 示例交换订单（覆盖全部状态，方便答辩演示与 ECharts 统计）
        // (a) 已完成订单 1：u1 <-> u2，双向互评已完成并结算信用分
        ExchangeOrder oComp1 = new ExchangeOrder();
        oComp1.setOrderNo("EX202612090001");
        oComp1.setInitiator(u1);
        oComp1.setRecipient(u2);
        oComp1.setOfferItem(histOffer1);
        oComp1.setTargetItem(histTarget1);
        oComp1.setStatus(ExchangeStatus.COMPLETED);
        oComp1.setInitialMessage("同学你好，我的罗技静音鼠标换你的 CSAPP 方便吗？");
        oComp1.setInitiatorConfirmed(true);
        oComp1.setRecipientConfirmed(true);
        oComp1.setMeetupTime(now.minusDays(7));
        oComp1.setMeetupLocation("东校区图书馆一楼大厅");
        oComp1.setVerifyCode("628419");
        oComp1.setCodeVerified(true);
        oComp1.setCodeVerifiedAt(now.minusDays(7));
        oComp1.setCreditSettled(true);
        oComp1.setCompletedAt(now.minusDays(7));
        oComp1.setCreatedAt(now.minusDays(8));
        oComp1.setUpdatedAt(now.minusDays(7));
        oComp1 = orderRepository.save(oComp1);

        saveOrderMsg(oComp1.getId(), u1, "同学你好，我的罗技静音鼠标换你的 CSAPP 方便吗？", MessageType.TEXT, now.minusDays(8));
        saveOrderMsg(oComp1.getId(), u2, "完全可以！明天下午三点东图一楼见？", MessageType.TEXT, now.minusDays(8).plusHours(2));
        saveReview(oComp1.getId(), u1, u2, 5, 5, "书保护得特别新，准时赴约，强烈推荐！", now.minusDays(7).plusHours(1));
        saveReview(oComp1.getId(), u2, u1, 5, 5, "鼠标颜值很高也很静音，沟通超愉快！", now.minusDays(7).plusHours(2));

        // (b) 已完成订单 2：u3 <-> u4
        ExchangeOrder oComp2 = new ExchangeOrder();
        oComp2.setOrderNo("EX202612120002");
        oComp2.setInitiator(u3);
        oComp2.setRecipient(u4);
        oComp2.setOfferItem(histOffer2);
        oComp2.setTargetItem(histTarget2);
        oComp2.setStatus(ExchangeStatus.COMPLETED);
        oComp2.setInitialMessage("两盒未拆封拍立得相纸换你的瑜伽垫可以吗？");
        oComp2.setInitiatorConfirmed(true);
        oComp2.setRecipientConfirmed(true);
        oComp2.setMeetupTime(now.minusDays(3));
        oComp2.setMeetupLocation("体育馆西门广场");
        oComp2.setVerifyCode("391045");
        oComp2.setCodeVerified(true);
        oComp2.setCodeVerifiedAt(now.minusDays(3));
        oComp2.setCreditSettled(true);
        oComp2.setCompletedAt(now.minusDays(3));
        oComp2.setCreatedAt(now.minusDays(5));
        oComp2.setUpdatedAt(now.minusDays(3));
        oComp2 = orderRepository.save(oComp2);

        saveReview(oComp2.getId(), u3, u4, 5, 4, "瑜伽垫很干净，交换效率高！", now.minusDays(3).plusHours(2));
        saveReview(oComp2.getId(), u4, u3, 5, 5, "相纸是全新日期新鲜的，五星好评！", now.minusDays(3).plusHours(3));

        // (c) 待履约订单：u3 向 u1 发起，已约定时间地点并生成核销码 847291（方便直接演示核销流程！）
        ExchangeOrder oMeetup = new ExchangeOrder();
        oMeetup.setOrderNo("EX202612160003");
        oMeetup.setInitiator(u3);
        oMeetup.setRecipient(u1);
        oMeetup.setOfferItem(lockOfferMeetup);
        oMeetup.setTargetItem(lockTargetMeetup);
        oMeetup.setStatus(ExchangeStatus.AWAITING_MEETUP);
        oMeetup.setInitialMessage("用几乎全新的磁吸电容笔换你的算法导论，东校区可当面验货！");
        oMeetup.setInitiatorConfirmed(true);
        oMeetup.setRecipientConfirmed(true);
        oMeetup.setMeetupTime(now.plusDays(1).withHour(16).withMinute(30).withSecond(0).withNano(0));
        oMeetup.setMeetupLocation("东校区一食堂门口咖啡亭");
        oMeetup.setMeetupNote("带好笔和书，当面测试笔压感后核销");
        oMeetup.setVerifyCode("847291");
        oMeetup.setCodeVerified(false);
        oMeetup.setCreatedAt(now.minusDays(2));
        oMeetup.setUpdatedAt(now.minusHours(4));
        oMeetup = orderRepository.save(oMeetup);

        saveOrderMsg(oMeetup.getId(), u3, "用几乎全新的磁吸电容笔换你的算法导论，东校区可当面验货！", MessageType.TEXT, now.minusDays(2));
        saveOrderMsg(oMeetup.getId(), u1, "太好了，我正好缺一支电容笔！明天下午 4:30 一食堂门口见。", MessageType.TEXT, now.minusDays(1));
        saveOrderMsg(oMeetup.getId(), u1, "已约定线下履约：东校区一食堂门口咖啡亭，系统已生成 6 位核销码。", MessageType.SYSTEM, now.minusHours(4));

        // (d) 意向中订单：u2 向 u1 的 408 教材发起意向（u1 登录后可直接体验协商 + 接受/拒绝！）
        ExchangeOrder oPending = new ExchangeOrder();
        oPending.setOrderNo("EX202612170004");
        oPending.setInitiator(u2);
        oPending.setRecipient(u1);
        oPending.setOfferItem(i3);
        oPending.setTargetItem(i1);
        oPending.setStatus(ExchangeStatus.PENDING);
        oPending.setInitialMessage("看到双向匹配推荐我们契合度 100%！我的 RK84 三模茶轴键盘换你的 408 全套资料可以吗？");
        oPending.setCreatedAt(now.minusHours(3));
        oPending.setUpdatedAt(now.minusHours(3));
        oPending = orderRepository.save(oPending);

        saveOrderMsg(oPending.getId(), u2, oPending.getInitialMessage(), MessageType.TEXT, now.minusHours(3));

        // (e) 纠纷待仲裁订单：u6 与 u4 存在成色描述争议（供管理员在后台演示纠纷仲裁！）
        ExchangeOrder oDispute = new ExchangeOrder();
        oDispute.setOrderNo("EX202612150005");
        oDispute.setInitiator(u6);
        oDispute.setRecipient(u4);
        oDispute.setOfferItem(disputeOffer);
        oDispute.setTargetItem(disputeTarget);
        oDispute.setStatus(ExchangeStatus.ACCEPTED);
        oDispute.setInitialMessage("蓝牙小音箱换斯伯丁篮球");
        oDispute.setDisputeFlag(true);
        oDispute.setDisputeReason("线下查验时发现对方音箱充电口接触不良且未在描述中说明，申请管理员仲裁取消并释出篮球");
        oDispute.setDisputeByUserId(u4.getId());
        oDispute.setCreatedAt(now.minusDays(2));
        oDispute.setUpdatedAt(now.minusHours(6));
        oDispute = orderRepository.save(oDispute);

        saveOrderMsg(oDispute.getId(), u6, "蓝牙小音箱换斯伯丁篮球", MessageType.TEXT, now.minusDays(2));
        saveOrderMsg(oDispute.getId(), u4, "现场看音箱充电口有点松动，与描述不符，我先申请平台介入处理吧。", MessageType.TEXT, now.minusHours(6));

        // 5. 待处理举报记录（供管理员后台测试 FR-A10）
        ReportRecord report = new ReportRecord();
        report.setReporter(u4);
        report.setTargetType(ReportTargetType.ITEM);
        report.setTargetId(i11.getId());
        report.setReasonCategory("虚假描述/成色夸大");
        report.setDescription("该滑板轴承存在异响且板尾磨损较严重，与文字描述存在出入，建议平台核查提醒补充实拍图。");
        report.setStatus(ReportStatus.PENDING);
        report.setCreatedAt(now.minusHours(2));
        reportRepository.save(report);

        // 6. 站内通知
        saveNotice(u1.getId(), NotificationType.EXCHANGE, "收到新的交换意向",
                "陈思远想用《RK84 三模热插拔机械键盘》交换您的《王道 408 考研四件套》，双向匹配度极高！",
                "EXCHANGE", oPending.getId(), false, now.minusHours(3));
        saveNotice(u1.getId(), NotificationType.EXCHANGE, "待履约交换提醒",
                "您与周雨桐的订单 " + oMeetup.getOrderNo() + " 已进入待履约阶段，线下核销码为 847291",
                "EXCHANGE", oMeetup.getId(), false, now.minusHours(4));
        saveNotice(u2.getId(), NotificationType.CREDIT, "信用分变动通知（+9）",
                "订单 " + oComp1.getOrderNo() + " 双向互评结算完成，当前信用分：114（信用良好）",
                "CREDIT", null, true, now.minusDays(7));

        // 7. 首页轮播图与平台公告（P2）
        saveBanner("校园闲置循环季 · 以物换物零成本", "让寝室沉睡的教材、数码与好物重新流动，绿色低碳共建诚信校园",
                "/uploads/demo/banner-1.svg", "/matching", 1);
        saveBanner("全新上线 · 双向标签智能匹配引擎", "填写「我想要的」标签，系统自动撮合「你想要他有、他想要你有」的完美交换",
                "/uploads/demo/banner-2.svg", "/matching", 2);
        saveBanner("校园诚信交换公约与线下核销保障", "学号实名认证 + 6 位线下核销码 + 双向互评信用分体系，交换更安心",
                "/uploads/demo/banner-3.svg", "/profile?tab=credit", 3);

        saveAnnouncement("欢迎使用校园二手物品以物换物交换平台（试运行公告）",
                "平台全面支持学生以物换物、双向标签匹配推荐、线上协商约定及线下 6 位核销码履约。请各位同学如实描述物品成色，优先选择图书馆、食堂广场等校园公共区域当面完成交换。",
                true);
        saveAnnouncement("关于严禁发布违禁品与虚假成色信息的规范通知",
                "禁止发布管制器具、假证、烟酒、代考刷单等违规内容。系统已启用敏感词检测与信用分奖惩机制，诚信完成交易并获五星好评最高单次可获 +8 信用分！",
                false);
        saveAnnouncement("学号实名认证通道已开放，通过即奖 +5 信用分",
                "前往「个人中心 → 资料与认证」上传校园卡或学生证信息，管理员审核通过后将点亮专属实名认证徽章并自动奖励信用分。",
                false);

        log.info("Demo seed data initialized successfully! Admin: admin/admin123, Student: 20230001/123456");
    }

    private User createUser(String studentNo, String rawPassword, String nickname, Role role, CertStatus certStatus,
                            int credit, int completed, String campus, String bio, LocalDateTime createdAt, String avatar) {
        User u = new User();
        u.setStudentNo(studentNo);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setNickname(nickname);
        u.setAvatar(avatar);
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setCertStatus(certStatus);
        u.setCreditScore(credit);
        u.setCompletedExchanges(completed);
        u.setCampus(campus);
        u.setBio(bio);
        u.setCreatedAt(createdAt);
        u.setUpdatedAt(createdAt);
        return u;
    }

    private Category saveCategory(String name, String icon, int sortOrder) {
        Category c = new Category();
        c.setName(name);
        c.setIcon(icon);
        c.setSortOrder(sortOrder);
        c.setEnabled(true);
        return categoryRepository.save(c);
    }

    private Tag saveTag(String name, Long categoryId, int sortOrder) {
        Tag t = new Tag();
        t.setName(name);
        t.setCategoryId(categoryId);
        t.setSortOrder(sortOrder);
        t.setEnabled(true);
        return tagRepository.save(t);
    }

    private Item saveItem(User owner, Category category, String title, ConditionLevel cond, String desc,
                          String desiredDesc, List<String> images, ItemStatus status,
                          Set<Tag> ownTags, Set<Tag> desiredTags, int views, int favs, LocalDateTime createdAt) {
        Item item = new Item();
        item.setOwner(owner);
        item.setCategory(category);
        item.setTitle(title);
        item.setConditionLevel(cond);
        item.setDescription(desc);
        item.setDesiredDesc(desiredDesc);
        try {
            item.setImagesJson(objectMapper.writeValueAsString(images));
        } catch (Exception ex) {
            item.setImagesJson("[]");
        }
        item.setStatus(status);
        item.setOwnTags(new LinkedHashSet<>(ownTags));
        item.setDesiredTags(new LinkedHashSet<>(desiredTags));
        item.setViewCount(views);
        item.setFavoriteCount(favs);
        item.setCreatedAt(createdAt);
        item.setUpdatedAt(createdAt);
        return itemRepository.save(item);
    }

    private void saveFavorite(Long userId, Item item) {
        ItemFavorite fav = new ItemFavorite();
        fav.setUserId(userId);
        fav.setItem(item);
        favoriteRepository.save(fav);
    }

    private void saveOrderMsg(Long orderId, User sender, String content, MessageType type, LocalDateTime at) {
        ExchangeMessage msg = new ExchangeMessage();
        msg.setOrderId(orderId);
        msg.setSender(sender);
        msg.setContent(content);
        msg.setMsgType(type);
        msg.setCreatedAt(at);
        messageRepository.save(msg);
    }

    private void saveReview(Long orderId, User reviewer, User reviewee, int rating, int cond, String comment, LocalDateTime at) {
        ExchangeReview r = new ExchangeReview();
        r.setOrderId(orderId);
        r.setReviewer(reviewer);
        r.setReviewee(reviewee);
        r.setRating(rating);
        r.setConditionMatch(cond);
        r.setComment(comment);
        r.setStatus(ReviewStatus.VISIBLE);
        r.setCreatedAt(at);
        reviewRepository.save(r);
    }

    private void saveCreditLog(Long userId, int delta, int after, CreditChangeType type, String reason, Long refId, LocalDateTime at) {
        CreditLog logEntry = new CreditLog();
        logEntry.setUserId(userId);
        logEntry.setDelta(delta);
        logEntry.setBalanceAfter(after);
        logEntry.setChangeType(type);
        logEntry.setReason(reason);
        logEntry.setRefId(refId);
        logEntry.setCreatedAt(at);
        creditLogRepository.save(logEntry);
    }

    private void saveNotice(Long userId, NotificationType type, String title, String content, String refType, Long refId, boolean read, LocalDateTime at) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setRefType(refType);
        n.setRefId(refId);
        n.setIsRead(read);
        n.setCreatedAt(at);
        notificationRepository.save(n);
    }

    private void saveBanner(String title, String subtitle, String img, String link, int sort) {
        Banner b = new Banner();
        b.setTitle(title);
        b.setSubtitle(subtitle);
        b.setImageUrl(img);
        b.setLinkUrl(link);
        b.setSortOrder(sort);
        b.setEnabled(true);
        bannerRepository.save(b);
    }

    private void saveAnnouncement(String title, String content, boolean pinned) {
        Announcement a = new Announcement();
        a.setTitle(title);
        a.setContent(content);
        a.setPinned(pinned);
        a.setEnabled(true);
        announcementRepository.save(a);
    }

    private void ensureDemoImages() {
        try {
            Path demoDir = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("demo");
            Files.createDirectories(demoDir);

            writeSvgIfMissing(demoDir, "banner-1.svg", buildBannerSvg("校园闲置循环季 · 以物换物零成本", "绿色低碳校园共享社区 · 闲置流转新生活", "#0f766e", "#14b8a6"));
            writeSvgIfMissing(demoDir, "banner-2.svg", buildBannerSvg("双向标签智能匹配推荐", "我想要的 × 别人有的 ∩ 别人想要的 × 我有的", "#1d4ed8", "#3b82f6"));
            writeSvgIfMissing(demoDir, "banner-3.svg", buildBannerSvg("学号认证 · 线下核销 · 信用体系", "校园面对面安全核验，双向互评沉淀诚信口碑", "#b45309", "#f59e0b"));

            writeSvgIfMissing(demoDir, "item-books.svg", buildCardSvg("图书教材", "王道 408 考研全套", "#0f766e", "#ccfbf1"));
            writeSvgIfMissing(demoDir, "item-notes.svg", buildCardSvg("高分笔记", "数据结构与操作系统整理", "#0369a1", "#e0f2fe"));
            writeSvgIfMissing(demoDir, "item-coffee.svg", buildCardSvg("生活好物", "泰摩手冲咖啡套装", "#9a3412", "#ffedd5"));
            writeSvgIfMissing(demoDir, "item-keyboard.svg", buildCardSvg("数码外设", "RK84 三模机械键盘", "#1e3a8a", "#dbeafe"));
            writeSvgIfMissing(demoDir, "item-desk.svg", buildCardSvg("桌面配件", "校园学习桌面好物", "#3730a3", "#e0e7ff"));
            writeSvgIfMissing(demoDir, "item-headphone.svg", buildCardSvg("蓝牙降噪", "头戴式主动降噪耳机", "#4c1d95", "#ede9fe"));
            writeSvgIfMissing(demoDir, "item-lamp.svg", buildCardSvg("护眼台灯", "米家国 AA 级学习灯", "#047857", "#d1fae5"));
            writeSvgIfMissing(demoDir, "item-journal.svg", buildCardSvg("乐器文创", "国风手账胶带礼盒", "#be185d", "#fce7f3"));
            writeSvgIfMissing(demoDir, "item-badminton.svg", buildCardSvg("运动健身", "尤尼克斯碳素羽拍", "#b45309", "#fef3c7"));
            writeSvgIfMissing(demoDir, "item-guitar.svg", buildCardSvg("民谣乐器", "雅马哈 41 寸木吉他", "#7c2d12", "#fed7aa"));
            writeSvgIfMissing(demoDir, "item-bag.svg", buildCardSvg("服饰鞋包", "防泼水通勤双肩包", "#334155", "#e2e8f0"));
            writeSvgIfMissing(demoDir, "item-novel.svg", buildCardSvg("原版文学", "企鹅经典英文小说集", "#155e75", "#cffafe"));
            writeSvgIfMissing(demoDir, "item-skate.svg", buildCardSvg("校园代步", "四轮枫木长板滑板", "#065f46", "#d1fae5"));
            writeSvgIfMissing(demoDir, "cert-sample.svg", buildCardSvg("校园卡核验", "学生实名认证材料示例", "#1d4ed8", "#dbeafe"));

            writeSvgIfMissing(demoDir, "avatar-admin.svg", buildAvatarSvg("管", "#0f172a"));
            writeSvgIfMissing(demoDir, "avatar-1.svg", buildAvatarSvg("林", "#0f766e"));
            writeSvgIfMissing(demoDir, "avatar-2.svg", buildAvatarSvg("陈", "#2563eb"));
            writeSvgIfMissing(demoDir, "avatar-3.svg", buildAvatarSvg("周", "#db2777"));
            writeSvgIfMissing(demoDir, "avatar-4.svg", buildAvatarSvg("王", "#d97706"));
            writeSvgIfMissing(demoDir, "avatar-5.svg", buildAvatarSvg("苏", "#7c3aed"));
            writeSvgIfMissing(demoDir, "avatar-6.svg", buildAvatarSvg("赵", "#475569"));
        } catch (Exception ex) {
            log.warn("Failed to generate local demo SVG images", ex);
        }
    }

    private void writeSvgIfMissing(Path dir, String filename, String content) throws Exception {
        Path target = dir.resolve(filename);
        if (!Files.exists(target)) {
            Files.writeString(target, content, StandardCharsets.UTF_8);
        }
    }

    private String buildBannerSvg(String title, String subtitle, String c1, String c2) {
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="1200" height="360" viewBox="0 0 1200 360">
                  <defs>
                    <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
                      <stop offset="0%%" stop-color="%s"/>
                      <stop offset="100%%" stop-color="%s"/>
                    </linearGradient>
                  </defs>
                  <rect width="1200" height="360" rx="24" fill="url(#g)"/>
                  <circle cx="1040" cy="70" r="140" fill="#ffffff" fill-opacity="0.10"/>
                  <circle cx="1110" cy="290" r="100" fill="#ffffff" fill-opacity="0.08"/>
                  <rect x="72" y="76" width="144" height="34" rx="17" fill="#ffffff" fill-opacity="0.20"/>
                  <text x="144" y="99" text-anchor="middle" fill="#ffffff" font-family="Microsoft YaHei, PingFang SC, sans-serif" font-size="15" font-weight="600">CAMPUS BARTER</text>
                  <text x="72" y="182" fill="#ffffff" font-family="Microsoft YaHei, PingFang SC, sans-serif" font-size="40" font-weight="700">%s</text>
                  <text x="72" y="238" fill="#ffffff" fill-opacity="0.92" font-family="Microsoft YaHei, PingFang SC, sans-serif" font-size="21">%s</text>
                </svg>
                """.formatted(c1, c2, title, subtitle);
    }

    private String buildCardSvg(String tag, String title, String accent, String bg) {
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="640" height="480" viewBox="0 0 640 480">
                  <rect width="640" height="480" fill="%s"/>
                  <circle cx="540" cy="90" r="110" fill="%s" fill-opacity="0.10"/>
                  <circle cx="100" cy="400" r="130" fill="%s" fill-opacity="0.08"/>
                  <rect x="56" y="56" width="120" height="36" rx="18" fill="%s"/>
                  <text x="116" y="80" text-anchor="middle" fill="#ffffff" font-family="Microsoft YaHei, PingFang SC, sans-serif" font-size="16" font-weight="600">%s</text>
                  <rect x="56" y="138" width="528" height="224" rx="20" fill="#ffffff" fill-opacity="0.88"/>
                  <text x="320" y="236" text-anchor="middle" fill="%s" font-family="Microsoft YaHei, PingFang SC, sans-serif" font-size="30" font-weight="700">%s</text>
                  <text x="320" y="286" text-anchor="middle" fill="#64748b" font-family="Microsoft YaHei, PingFang SC, sans-serif" font-size="18">校园二手以物换物 · 实拍展示</text>
                </svg>
                """.formatted(bg, accent, accent, accent, tag, accent, title);
    }

    private String buildAvatarSvg(String letter, String bg) {
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="120" height="120" viewBox="0 0 120 120">
                  <rect width="120" height="120" rx="60" fill="%s"/>
                  <text x="60" y="74" text-anchor="middle" fill="#ffffff" font-family="Microsoft YaHei, PingFang SC, sans-serif" font-size="46" font-weight="700">%s</text>
                </svg>
                """.formatted(bg, letter);
    }
}
