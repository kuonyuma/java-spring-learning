package com.campus.barter;

import com.campus.barter.entity.*;
import com.campus.barter.entity.Enums.*;
import com.campus.barter.repository.*;
import com.campus.barter.service.ExchangeService;
import com.campus.barter.service.ReviewService;
import com.campus.barter.service.SystemConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CampusBarterEndToEndTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private SystemConfigService configService;
    @Autowired private ExchangeService exchangeService;
    @Autowired private ReviewService reviewService;

    @Autowired private UserRepository userRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private TagRepository tagRepository;
    @Autowired private ItemRepository itemRepository;
    @Autowired private ItemFavoriteRepository favoriteRepository;
    @Autowired private ExchangeOrderRepository orderRepository;
    @Autowired private ExchangeMessageRepository messageRepository;
    @Autowired private ExchangeReviewRepository reviewRepository;
    @Autowired private CreditLogRepository creditLogRepository;
    @Autowired private ReportRecordRepository reportRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private BannerRepository bannerRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private RevokedTokenRepository revokedTokenRepository;

    private String adminToken;
    private Long catBookId;
    private Long catDigitalId;
    private Long tagKaoyanId;
    private Long tagKeyboardId;
    private Long tagGuitarId;

    @BeforeEach
    void setup() throws Exception {
        revokedTokenRepository.deleteAll();
        notificationRepository.deleteAll();
        reportRepository.deleteAll();
        creditLogRepository.deleteAll();
        reviewRepository.deleteAll();
        messageRepository.deleteAll();
        orderRepository.deleteAll();
        favoriteRepository.deleteAll();
        itemRepository.deleteAll();
        tagRepository.deleteAll();
        categoryRepository.deleteAll();
        bannerRepository.deleteAll();
        announcementRepository.deleteAll();
        userRepository.deleteAll();

        configService.ensureDefaultConfigs();

        User admin = new User();
        admin.setStudentNo("admin");
        admin.setNickname("测试管理员");
        admin.setPasswordHash(passwordEncoder.encode("admin123"));
        admin.setRole(Role.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setCertStatus(CertStatus.VERIFIED);
        admin.setCreditScore(120);
        userRepository.save(admin);

        adminToken = login("admin", "admin123").get("accessToken").asText();

        Category c1 = new Category();
        c1.setName("图书教材");
        c1.setSortOrder(1);
        catBookId = categoryRepository.save(c1).getId();

        Category c2 = new Category();
        c2.setName("数码配件");
        c2.setSortOrder(2);
        catDigitalId = categoryRepository.save(c2).getId();

        Tag t1 = new Tag();
        t1.setName("考研教材");
        t1.setCategoryId(catBookId);
        tagKaoyanId = tagRepository.save(t1).getId();

        Tag t2 = new Tag();
        t2.setName("机械键盘");
        t2.setCategoryId(catDigitalId);
        tagKeyboardId = tagRepository.save(t2).getId();

        Tag t3 = new Tag();
        t3.setName("民谣吉他");
        tagGuitarId = tagRepository.save(t3).getId();
    }

    @Test
    @DisplayName("1. 账号注册唯一校验、登录、JWT 续期、退出注销及接口防越权校验")
    void testAuthRenewalLogoutAndRbac() throws Exception {
        JsonNode reg = register("20250001", "张同学", "pass1234");
        String accessToken = reg.get("accessToken").asText();
        String refreshToken = reg.get("refreshToken").asText();
        assertThat(accessToken).isNotBlank();
        assertThat(reg.get("user").get("creditScore").asInt()).isEqualTo(100);

        // 重复学号注册被拦截
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("studentNo", "20250001", "nickname", "重复", "password", "pass1234"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("该学号已注册，请直接登录"));

        // 学生访问管理端被 403 拦截
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden());

        // 刷新令牌免密续期（并使旧 refreshToken 轮换失效）
        MvcResult refreshRes = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();
        String newAccessToken = readData(refreshRes).get("accessToken").asText();

        // 复用已轮换的旧 refreshToken 被拒绝
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isUnauthorized());

        // 退出登录后令牌立即失效
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + newAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + newAccessToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("2. 发布物品、敏感词入审、管理员审核、防越权编辑及双向标签匹配推荐")
    void testItemsSensitiveAuditAndBidirectionalMatching() throws Exception {
        String tokenA = register("20250101", "学生A", "123456").get("accessToken").asText();
        String tokenB = register("20250102", "学生B", "123456").get("accessToken").asText();
        String tokenC = register("20250103", "学生C", "123456").get("accessToken").asText();
        String tokenD = register("20250104", "学生D", "123456").get("accessToken").asText();

        // A 发布普通考研教材（期望换机械键盘）-> 自动在架
        JsonNode itemA = publishItem(tokenA, "408 考研全套", catBookId, "期望换机械键盘",
                List.of(tagKaoyanId), List.of(tagKeyboardId));
        assertThat(itemA.get("status").asText()).isEqualTo("ON_SHELF");

        // A 发布含敏感词物品 -> 自动进入 PENDING_REVIEW
        JsonNode sensitiveItem = publishItem(tokenA, "校园代考复习资料", catBookId, "随便换",
                List.of(tagKaoyanId), List.of(tagKeyboardId));
        assertThat(sensitiveItem.get("status").asText()).isEqualTo("PENDING_REVIEW");

        // B 尝试越权修改 A 的物品 -> 403
        mockMvc.perform(put("/api/items/" + itemA.get("id").asLong())
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "title", "恶意篡改",
                                "categoryId", catBookId,
                                "conditionLevel", "GOOD",
                                "description", "测试恶意越权修改他人发布的物品内容",
                                "desiredDesc", "任意",
                                "images", List.of("/uploads/test.png")
                        ))))
                .andExpect(status().isForbidden());

        // B 发布机械键盘（期望换考研教材）-> 与 A 构成双向奔赴匹配！
        JsonNode itemB = publishItem(tokenB, "RK84 无线机械键盘", catDigitalId, "期望换考研教材",
                List.of(tagKeyboardId), List.of(tagKaoyanId));

        // C 发布机械键盘（期望换吉他）-> 与 A 仅为单向匹配
        JsonNode itemC = publishItem(tokenC, "有线机械键盘", catDigitalId, "期望换民谣吉他",
                List.of(tagKeyboardId), List.of(tagGuitarId));

        // 查询 A 的双向匹配推荐：B 必须排在 C 之前，且 bidirectional=true
        MvcResult matchRes = mockMvc.perform(get("/api/items/recommendations")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode matchData = readData(matchRes);
        assertThat(matchData.get("fallbackMode").asBoolean()).isFalse();
        JsonNode recs = matchData.get("recommendations");
        assertThat(recs.size()).isEqualTo(2);
        assertThat(recs.get(0).get("item").get("id").asLong()).isEqualTo(itemB.get("id").asLong());
        assertThat(recs.get(0).get("bidirectional").asBoolean()).isTrue();
        assertThat(recs.get(0).get("matchScore").asInt()).isGreaterThan(recs.get(1).get("matchScore").asInt());
        assertThat(recs.get(0).get("suggestedOfferItemId").asLong()).isEqualTo(itemA.get("id").asLong());
        assertThat(recs.get(1).get("item").get("id").asLong()).isEqualTo(itemC.get("id").asLong());
        assertThat(recs.get(1).get("bidirectional").asBoolean()).isFalse();

        // D 未发布物品，查询推荐自动退化为高信用热门推荐（UC-06 异常流 2a）
        MvcResult fallbackRes = mockMvc.perform(get("/api/items/recommendations")
                        .header("Authorization", "Bearer " + tokenD))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(readData(fallbackRes).get("fallbackMode").asBoolean()).isTrue();

        // 收藏与取消收藏
        mockMvc.perform(post("/api/items/" + itemB.get("id").asLong() + "/favorite")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/items/favorites").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));
    }

    @Test
    @DisplayName("3. 完整交换闭环：发起意向 -> 协商 -> 接受锁物 -> 双方确认 -> 履约核销 -> 双向互评 -> 信用分流水")
    void testCompleteExchangeLifecycleAndCreditSettlement() throws Exception {
        JsonNode regA = register("20250201", "发起方小明", "123456");
        JsonNode regB = register("20250202", "接收方小红", "123456");
        String tokenA = regA.get("accessToken").asText();
        String tokenB = regB.get("accessToken").asText();
        Long userAId = regA.get("user").get("id").asLong();
        Long userBId = regB.get("user").get("id").asLong();

        Long itemAId = publishItem(tokenA, "算法导论教材", catBookId, "换机械键盘",
                List.of(tagKaoyanId), List.of(tagKeyboardId)).get("id").asLong();
        Long itemBId = publishItem(tokenB, "茶轴无线键盘", catDigitalId, "换计算机教材",
                List.of(tagKeyboardId), List.of(tagKaoyanId)).get("id").asLong();

        // 发起意向
        MvcResult createRes = mockMvc.perform(post("/api/exchanges")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("targetItemId", itemBId, "offerItemId", itemAId, "message", "请问明天图书馆能换吗？"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.status").value("PENDING"))
                .andReturn();
        Long orderId = readData(createRes).get("order").get("id").asLong();

        // 同一对物品重复发起意向被拒绝
        mockMvc.perform(post("/api/exchanges")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("targetItemId", itemBId, "offerItemId", itemAId))))
                .andExpect(status().isBadRequest());

        // 协商留言
        mockMvc.perform(post("/api/exchanges/" + orderId + "/messages")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", "可以的，下午三点图书馆门口见"))))
                .andExpect(status().isOk());

        // 接收方接受意向 -> ACCEPTED，双方物品均变为 LOCKED
        mockMvc.perform(post("/api/exchanges/" + orderId + "/accept")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.status").value("ACCEPTED"));
        assertThat(itemRepository.findById(itemAId).orElseThrow().getStatus()).isEqualTo(ItemStatus.LOCKED);
        assertThat(itemRepository.findById(itemBId).orElseThrow().getStatus()).isEqualTo(ItemStatus.LOCKED);

        // 双方确认交换条款 -> BOTH_CONFIRMED
        mockMvc.perform(post("/api/exchanges/" + orderId + "/confirm")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.status").value("ACCEPTED"));
        mockMvc.perform(post("/api/exchanges/" + orderId + "/confirm")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.status").value("BOTH_CONFIRMED"));

        // 约定线下时间地点 -> AWAITING_MEETUP，生成 6 位核销码
        MvcResult meetupRes = mockMvc.perform(post("/api/exchanges/" + orderId + "/meetup")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "meetupTime", "2026-12-20 15:00:00",
                                "meetupLocation", "东校区图书馆一楼大厅",
                                "meetupNote", "当面验货"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.status").value("AWAITING_MEETUP"))
                .andReturn();
        String verifyCode = readData(meetupRes).get("order").get("verifyCode").asText();
        assertThat(verifyCode).hasSize(6);

        // 发起方查看详情时核销码尚未验证，不可直接窥见核销码
        MvcResult initiatorView = mockMvc.perform(get("/api/exchanges/" + orderId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(readData(initiatorView).get("order").get("verifyCode").isNull()).isTrue();

        // 输入错误核销码被拒（UC-04 异常流 3a）
        mockMvc.perform(post("/api/exchanges/" + orderId + "/verify-code")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("verifyCode", "000000"))))
                .andExpect(status().isBadRequest());

        // 输入正确核销码 -> 校验通过
        mockMvc.perform(post("/api/exchanges/" + orderId + "/verify-code")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("verifyCode", verifyCode))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.codeVerified").value(true));

        // 接收方最终确认交换完成 -> COMPLETED，物品状态均变为 EXCHANGED
        mockMvc.perform(post("/api/exchanges/" + orderId + "/complete")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.status").value("COMPLETED"));
        assertThat(itemRepository.findById(itemAId).orElseThrow().getStatus()).isEqualTo(ItemStatus.EXCHANGED);
        assertThat(itemRepository.findById(itemBId).orElseThrow().getStatus()).isEqualTo(ItemStatus.EXCHANGED);

        // 双向互评（A 先评 -> 尚未结算；B 后评 -> 触发双方信用分结算 +8 分并写入流水）
        mockMvc.perform(post("/api/exchanges/" + orderId + "/reviews")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("rating", 5, "conditionMatch", 5, "comment", "键盘非常新！"))))
                .andExpect(status().isOk());
        assertThat(userRepository.findById(userBId).orElseThrow().getCreditScore()).isEqualTo(100);

        mockMvc.perform(post("/api/exchanges/" + orderId + "/reviews")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("rating", 5, "conditionMatch", 5, "comment", "书很干净准时赴约！"))))
                .andExpect(status().isOk());

        // 完成 +2 + 五星 +5 + 成色相符 +1 = +8 -> 108
        assertThat(userRepository.findById(userAId).orElseThrow().getCreditScore()).isEqualTo(108);
        assertThat(userRepository.findById(userBId).orElseThrow().getCreditScore()).isEqualTo(108);

        // 信用流水可查
        mockMvc.perform(get("/api/credit/logs").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));
    }

    @Test
    @DisplayName("4. 管理端全套能力：认证审核、手动调分、禁用生效、纠纷仲裁、举报处置、看板统计及图片上传白名单")
    void testAdminWorkflowsUploadSecurityAndSchedulers() throws Exception {
        JsonNode regA = register("20250301", "测试甲", "123456");
        JsonNode regB = register("20250302", "测试乙", "123456");
        String tokenA = regA.get("accessToken").asText();
        String tokenB = regB.get("accessToken").asText();
        Long userAId = regA.get("user").get("id").asLong();
        Long userBId = regB.get("user").get("id").asLong();

        // 图片上传魔数白名单：真实 PNG 通过，伪造文本 PNG 被拦截
        byte[] realPng = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D};
        mockMvc.perform(multipart("/api/files/upload")
                        .file(new MockMultipartFile("file", "photo.png", "image/png", realPng))
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url").isNotEmpty());

        mockMvc.perform(multipart("/api/files/upload")
                        .file(new MockMultipartFile("file", "evil.png", "image/png", "<script>alert(1)</script>".getBytes()))
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest());

        // 提交学号认证 -> 管理员审核通过（信用分 +5）
        mockMvc.perform(post("/api/users/me/certification")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("realName", "甲同学", "college", "计算机学院", "certImage", "/uploads/cert.png"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.certStatus").value("PENDING"));

        mockMvc.perform(post("/api/admin/users/" + userAId + "/certification/audit")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("approved", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.certStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.data.creditScore").value(105));

        // 发起交换并进入锁定态 -> 申请纠纷仲裁 -> 管理员判定发起方违约并扣 15 分、释放物品
        Long itemAId = publishItem(tokenA, "旧书籍", catBookId, "换键盘", List.of(tagKaoyanId), List.of(tagKeyboardId)).get("id").asLong();
        Long itemBId = publishItem(tokenB, "好键盘", catDigitalId, "换书籍", List.of(tagKeyboardId), List.of(tagKaoyanId)).get("id").asLong();

        MvcResult orderRes = mockMvc.perform(post("/api/exchanges")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("targetItemId", itemBId, "offerItemId", itemAId))))
                .andExpect(status().isOk())
                .andReturn();
        Long orderId = readData(orderRes).get("order").get("id").asLong();

        mockMvc.perform(post("/api/exchanges/" + orderId + "/accept")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/exchanges/" + orderId + "/dispute")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("reason", "对方实物与描述严重不符"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/orders/" + orderId + "/arbitrate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "liableParty", "INITIATOR",
                                "creditPenalty", 15,
                                "forceOffShelfLiableItem", true,
                                "arbitrationResult", "核实发起方物品破损隐瞒，判定发起方责任并强制取消释放对方物品"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ARBITRATION_CANCELLED"));

        // 105 - 15 = 90，发起方物品被强制下架，接收方物品释放回在架
        assertThat(userRepository.findById(userAId).orElseThrow().getCreditScore()).isEqualTo(90);
        assertThat(itemRepository.findById(itemAId).orElseThrow().getStatus()).isEqualTo(ItemStatus.FORCE_OFF_SHELF);
        assertThat(itemRepository.findById(itemBId).orElseThrow().getStatus()).isEqualTo(ItemStatus.ON_SHELF);

        // 举报与处理
        MvcResult reportRes = mockMvc.perform(post("/api/reports")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "targetType", "ITEM",
                                "targetId", itemBId,
                                "reasonCategory", "虚假描述",
                                "description", "测试举报流程"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        Long reportId = readData(reportRes).get("id").asLong();

        mockMvc.perform(post("/api/admin/reports/" + reportId + "/handle")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "status", "DISMISSED",
                                "handleAction", "NONE",
                                "handleResult", "经核查物品描述属实，驳回举报"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISMISSED"));

        // 管理员禁用用户 B -> 用户 B 原有 JWT 立即失效
        mockMvc.perform(patch("/api/admin/users/" + userBId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "DISABLED", "reason", "违规测试禁用"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isUnauthorized());

        // ECharts 统计看板正常返回
        mockMvc.perform(get("/api/admin/stats/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalStudents").value(2))
                .andExpect(jsonPath("$.data.totalOrders").value(1))
                .andExpect(jsonPath("$.data.growthTrends.length()").value(14));

        // 测试超时定时取消与默认中评结算
        ExchangeOrder staleOrder = orderRepository.findById(orderId).orElseThrow();
        staleOrder.setStatus(ExchangeStatus.COMPLETED);
        staleOrder.setCreditSettled(false);
        staleOrder.setCompletedAt(LocalDateTime.now().minusDays(10));
        orderRepository.save(staleOrder);

        int autoSettled = reviewService.processExpiredReviews();
        assertThat(autoSettled).isEqualTo(1);
        assertThat(orderRepository.findById(orderId).orElseThrow().getCreditSettled()).isTrue();
        assertThat(reviewRepository.countByOrderId(orderId)).isEqualTo(2);

        // 验证定时取消逻辑可执行无异常
        assertThat(exchangeService.processExpiredOrders()).isGreaterThanOrEqualTo(0);
    }

    @Test
    @DisplayName("5. 分类标签维护、系统配置/轮播图/公告、评价屏蔽与超时自动取消释放物品")
    void testSettingsContentAuditAndTimeoutRelease() throws Exception {
        // 分类 & 标签 CRUD（FR-A05）
        MvcResult catRes = mockMvc.perform(post("/api/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "乐器文创", "icon", "Headset", "sortOrder", 5, "enabled", true))))
                .andExpect(status().isOk())
                .andReturn();
        Long newCatId = readData(catRes).get("id").asLong();

        mockMvc.perform(put("/api/admin/categories/" + newCatId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "乐器与文创", "icon", "Headset", "sortOrder", 3, "enabled", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("乐器与文创"));

        MvcResult tagRes = mockMvc.perform(post("/api/admin/tags")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "手账胶带", "categoryId", newCatId, "sortOrder", 1, "enabled", true))))
                .andExpect(status().isOk())
                .andReturn();
        Long newTagId = readData(tagRes).get("id").asLong();

        mockMvc.perform(delete("/api/admin/tags/" + newTagId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // 轮播图、公告、积分规则参数配置（FR-A12）
        mockMvc.perform(post("/api/admin/banners")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "开学季循环节", "subtitle", "以物换物", "imageUrl", "/uploads/demo/banner-1.svg", "sortOrder", 1, "enabled", true))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/banners"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(post("/api/admin/announcements")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "平台公告", "content", "诚信交换", "pinned", true, "enabled", true))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(put("/api/admin/configs")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("configs", Map.of("credit_five_star_delta", "6", "meetup_timeout_hours", "24")))))
                .andExpect(status().isOk());
        assertThat(configService.getInt(SystemConfigService.KEY_FIVE_STAR_DELTA, 5)).isEqualTo(6);

        // 验证超时未履约自动取消并释放锁定物品（FR-S15）
        String tokenA = register("20250401", "超时甲", "123456").get("accessToken").asText();
        String tokenB = register("20250402", "超时乙", "123456").get("accessToken").asText();
        Long itemAId = publishItem(tokenA, "台灯", catBookId, "换键盘", List.of(tagKaoyanId), List.of(tagKeyboardId)).get("id").asLong();
        Long itemBId = publishItem(tokenB, "耳机", catDigitalId, "换台灯", List.of(tagKeyboardId), List.of(tagKaoyanId)).get("id").asLong();

        Long orderId = readData(mockMvc.perform(post("/api/exchanges")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("targetItemId", itemBId, "offerItemId", itemAId))))
                .andExpect(status().isOk())
                .andReturn()).get("order").get("id").asLong();

        mockMvc.perform(post("/api/exchanges/" + orderId + "/accept")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        // 模拟超过 24 小时未履约（直接回拨数据库 updated_at 绕过 @PreUpdate 覆盖）
        jdbcTemplate.update(
                "update exchange_order set updated_at = ? where id = ?",
                LocalDateTime.now().minusHours(48),
                orderId
        );

        int cancelled = exchangeService.processExpiredOrders();
        assertThat(cancelled).isEqualTo(1);
        assertThat(orderRepository.findById(orderId).orElseThrow().getStatus()).isEqualTo(ExchangeStatus.CANCELLED);
        assertThat(itemRepository.findById(itemAId).orElseThrow().getStatus()).isEqualTo(ItemStatus.ON_SHELF);
        assertThat(itemRepository.findById(itemBId).orElseThrow().getStatus()).isEqualTo(ItemStatus.ON_SHELF);
    }

    // ---- Helper methods ----

    private JsonNode register(String studentNo, String nickname, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("studentNo", studentNo, "nickname", nickname, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return readData(res);
    }

    private JsonNode login(String studentNo, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("studentNo", studentNo, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return readData(res);
    }

    private JsonNode publishItem(String token, String title, Long categoryId, String desiredDesc,
                                 List<Long> ownTagIds, List<Long> desiredTagIds) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "title", title,
                                "categoryId", categoryId,
                                "conditionLevel", "LIKE_NEW",
                                "description", title + " 详细成色描述，校园当面交换",
                                "desiredDesc", desiredDesc,
                                "images", List.of("/uploads/demo/item-books.svg"),
                                "ownTagIds", ownTagIds,
                                "desiredTagIds", desiredTagIds
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return readData(res);
    }

    private JsonNode readData(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
    }

    private String json(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }
}
