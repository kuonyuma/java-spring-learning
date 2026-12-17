package com.campus.barter.service;

import com.campus.barter.common.BusinessException;
import com.campus.barter.dto.AdminDtos.*;
import com.campus.barter.entity.Announcement;
import com.campus.barter.entity.Banner;
import com.campus.barter.entity.SystemConfig;
import com.campus.barter.repository.AnnouncementRepository;
import com.campus.barter.repository.BannerRepository;
import com.campus.barter.repository.SystemConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class SystemConfigService {

    public static final String KEY_INITIAL_CREDIT = "initial_credit_score";
    public static final String KEY_COMPLETE_BONUS = "credit_complete_bonus";
    public static final String KEY_FIVE_STAR_DELTA = "credit_five_star_delta";
    public static final String KEY_FOUR_STAR_DELTA = "credit_four_star_delta";
    public static final String KEY_TWO_STAR_DELTA = "credit_two_star_delta";
    public static final String KEY_ONE_STAR_DELTA = "credit_one_star_delta";
    public static final String KEY_CERT_BONUS = "credit_cert_bonus";
    public static final String KEY_DISPUTE_PENALTY = "credit_dispute_penalty";
    public static final String KEY_PENDING_TIMEOUT_HOURS = "pending_timeout_hours";
    public static final String KEY_MEETUP_TIMEOUT_HOURS = "meetup_timeout_hours";
    public static final String KEY_REVIEW_TIMEOUT_DAYS = "review_timeout_days";
    public static final String KEY_SENSITIVE_WORDS = "sensitive_words";
    public static final String KEY_REQUIRE_ITEM_AUDIT = "require_item_audit";

    private static final String DEFAULT_SENSITIVE_WORDS = "违禁品,管制刀具,假证,代考,刷单,赌博,烟酒";

    private final SystemConfigRepository configRepository;
    private final BannerRepository bannerRepository;
    private final AnnouncementRepository announcementRepository;

    public SystemConfigService(
            SystemConfigRepository configRepository,
            BannerRepository bannerRepository,
            AnnouncementRepository announcementRepository
    ) {
        this.configRepository = configRepository;
        this.bannerRepository = bannerRepository;
        this.announcementRepository = announcementRepository;
    }

    public int getInt(String key, int defaultValue) {
        return configRepository.findById(key)
                .map(SystemConfig::getConfigValue)
                .map(val -> {
                    try {
                        return Integer.parseInt(val.trim());
                    } catch (NumberFormatException ex) {
                        return defaultValue;
                    }
                })
                .orElse(defaultValue);
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        return configRepository.findById(key)
                .map(SystemConfig::getConfigValue)
                .map(val -> Boolean.parseBoolean(val.trim()))
                .orElse(defaultValue);
    }

    public String getString(String key, String defaultValue) {
        return configRepository.findById(key)
                .map(SystemConfig::getConfigValue)
                .orElse(defaultValue);
    }

    public String findHitSensitiveWord(String... texts) {
        String raw = getString(KEY_SENSITIVE_WORDS, DEFAULT_SENSITIVE_WORDS);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        List<String> words = Arrays.stream(raw.split("[,，\\s]+"))
                .map(String::trim)
                .filter(w -> !w.isEmpty())
                .toList();
        for (String text : texts) {
            if (text == null || text.isBlank()) {
                continue;
            }
            String lower = text.toLowerCase(Locale.ROOT);
            for (String word : words) {
                if (lower.contains(word.toLowerCase(Locale.ROOT))) {
                    return word;
                }
            }
        }
        return null;
    }

    @Transactional
    public void ensureDefaultConfigs() {
        createIfMissing(KEY_INITIAL_CREDIT, "100", "新用户初始信用分", "新注册学生获得的默认信用分");
        createIfMissing(KEY_COMPLETE_BONUS, "2", "完成交换基础加分", "每次正常完成交换双方获得的基础信用分");
        createIfMissing(KEY_FIVE_STAR_DELTA, "5", "五星好评加分", "收到五星评价时获得的信用分加成");
        createIfMissing(KEY_FOUR_STAR_DELTA, "3", "四星好评加分", "收到四星评价时获得的信用分加成");
        createIfMissing(KEY_TWO_STAR_DELTA, "-5", "二星差评扣分", "收到二星评价时扣除的信用分");
        createIfMissing(KEY_ONE_STAR_DELTA, "-10", "一星差评扣分", "收到一星评价时扣除的信用分");
        createIfMissing(KEY_CERT_BONUS, "5", "学号认证通过加分", "学生通过学号实名认证后奖励的信用分");
        createIfMissing(KEY_DISPUTE_PENALTY, "-15", "纠纷责任方扣分", "管理端纠纷仲裁判定为责任方时的默认扣分");
        createIfMissing(KEY_PENDING_TIMEOUT_HOURS, "72", "意向超时小时数", "交换意向超过设定小时未处理将自动关闭");
        createIfMissing(KEY_MEETUP_TIMEOUT_HOURS, "168", "履约超时小时数", "交换接受后超过设定小时未核销完成将自动取消并释放物品");
        createIfMissing(KEY_REVIEW_TIMEOUT_DAYS, "7", "互评超时天数", "交换完成后超过设定天数未评价将按默认中评结算信用分");
        createIfMissing(KEY_SENSITIVE_WORDS, DEFAULT_SENSITIVE_WORDS, "敏感词列表", "逗号分隔；发布或修改物品命中时进入待审核状态");
        createIfMissing(KEY_REQUIRE_ITEM_AUDIT, "false", "物品发布强制审核", "设为 true 时所有新发布物品均需管理员审核通过后上架");
    }

    private void createIfMissing(String key, String value, String label, String desc) {
        if (!configRepository.existsById(key)) {
            SystemConfig config = new SystemConfig();
            config.setConfigKey(key);
            config.setConfigValue(value);
            config.setLabel(label);
            config.setDescription(desc);
            configRepository.save(config);
        }
    }

    public List<SystemConfigResponse> listConfigs() {
        return configRepository.findAllByOrderByConfigKeyAsc().stream()
                .map(c -> new SystemConfigResponse(c.getConfigKey(), c.getConfigValue(), c.getLabel(), c.getDescription(), c.getUpdatedAt()))
                .toList();
    }

    @Transactional
    public List<SystemConfigResponse> updateConfigs(Map<String, String> updates) {
        for (Map.Entry<String, String> entry : updates.entrySet()) {
            SystemConfig config = configRepository.findById(entry.getKey())
                    .orElseThrow(() -> new BusinessException("配置项不存在: " + entry.getKey()));
            config.setConfigValue(entry.getValue() == null ? "" : entry.getValue().trim());
            configRepository.save(config);
        }
        return listConfigs();
    }

    // ---- Banners ----

    public List<BannerResponse> listEnabledBanners() {
        return bannerRepository.findByEnabledTrueOrderBySortOrderAscIdAsc().stream()
                .map(this::toBannerResponse)
                .toList();
    }

    public List<BannerResponse> listAllBanners() {
        return bannerRepository.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(this::toBannerResponse)
                .toList();
    }

    @Transactional
    public BannerResponse saveBanner(Long id, SaveBannerRequest req) {
        Banner banner = id == null
                ? new Banner()
                : bannerRepository.findById(id).orElseThrow(() -> new BusinessException(404, "轮播图不存在"));
        banner.setTitle(req.title().trim());
        banner.setSubtitle(req.subtitle());
        banner.setImageUrl(req.imageUrl().trim());
        banner.setLinkUrl(req.linkUrl());
        banner.setSortOrder(req.sortOrder() == null ? 0 : req.sortOrder());
        banner.setEnabled(req.enabled() == null || req.enabled());
        return toBannerResponse(bannerRepository.save(banner));
    }

    @Transactional
    public void deleteBanner(Long id) {
        if (!bannerRepository.existsById(id)) {
            throw new BusinessException(404, "轮播图不存在");
        }
        bannerRepository.deleteById(id);
    }

    private BannerResponse toBannerResponse(Banner b) {
        return new BannerResponse(b.getId(), b.getTitle(), b.getSubtitle(), b.getImageUrl(), b.getLinkUrl(), b.getSortOrder(), b.getEnabled(), b.getCreatedAt());
    }

    // ---- Announcements ----

    public List<AnnouncementResponse> listEnabledAnnouncements() {
        return announcementRepository.findByEnabledTrueOrderByPinnedDescCreatedAtDesc().stream()
                .map(this::toAnnouncementResponse)
                .toList();
    }

    public List<AnnouncementResponse> listAllAnnouncements() {
        return announcementRepository.findAllByOrderByPinnedDescCreatedAtDesc().stream()
                .map(this::toAnnouncementResponse)
                .toList();
    }

    @Transactional
    public AnnouncementResponse saveAnnouncement(Long id, SaveAnnouncementRequest req) {
        Announcement a = id == null
                ? new Announcement()
                : announcementRepository.findById(id).orElseThrow(() -> new BusinessException(404, "公告不存在"));
        a.setTitle(req.title().trim());
        a.setContent(req.content().trim());
        a.setPinned(Boolean.TRUE.equals(req.pinned()));
        a.setEnabled(req.enabled() == null || req.enabled());
        return toAnnouncementResponse(announcementRepository.save(a));
    }

    @Transactional
    public void deleteAnnouncement(Long id) {
        if (!announcementRepository.existsById(id)) {
            throw new BusinessException(404, "公告不存在");
        }
        announcementRepository.deleteById(id);
    }

    private AnnouncementResponse toAnnouncementResponse(Announcement a) {
        return new AnnouncementResponse(a.getId(), a.getTitle(), a.getContent(), a.getPinned(), a.getEnabled(), a.getCreatedAt(), a.getUpdatedAt());
    }
}
