package com.campus.barter.service;

import com.campus.barter.common.BusinessException;
import com.campus.barter.common.PageResult;
import com.campus.barter.dto.ItemDtos.*;
import com.campus.barter.entity.Category;
import com.campus.barter.entity.Enums.*;
import com.campus.barter.entity.Item;
import com.campus.barter.entity.ItemFavorite;
import com.campus.barter.entity.Tag;
import com.campus.barter.entity.User;
import com.campus.barter.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ItemService {

    private static final List<ExchangeStatus> ACTIVE_EXCHANGE_STATUSES = List.of(
            ExchangeStatus.PENDING,
            ExchangeStatus.ACCEPTED,
            ExchangeStatus.BOTH_CONFIRMED,
            ExchangeStatus.AWAITING_MEETUP
    );

    private final ItemRepository itemRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final ItemFavoriteRepository favoriteRepository;
    private final ExchangeOrderRepository exchangeOrderRepository;
    private final UserService userService;
    private final CategoryTagService categoryTagService;
    private final SystemConfigService configService;
    private final ObjectMapper objectMapper;

    public ItemService(
            ItemRepository itemRepository,
            CategoryRepository categoryRepository,
            TagRepository tagRepository,
            ItemFavoriteRepository favoriteRepository,
            ExchangeOrderRepository exchangeOrderRepository,
            UserService userService,
            CategoryTagService categoryTagService,
            SystemConfigService configService,
            ObjectMapper objectMapper
    ) {
        this.itemRepository = itemRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.favoriteRepository = favoriteRepository;
        this.exchangeOrderRepository = exchangeOrderRepository;
        this.userService = userService;
        this.categoryTagService = categoryTagService;
        this.configService = configService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ItemDetailResponse publishItem(Long userId, SaveItemRequest req) {
        User owner = userService.getByIdOrThrow(userId);
        Category category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new BusinessException("所选分类不存在"));
        if (!Boolean.TRUE.equals(category.getEnabled())) {
            throw new BusinessException("该分类已停用，请选择其他分类");
        }

        Item item = new Item();
        item.setOwner(owner);
        applyFields(item, category, req);
        evaluateAuditStatus(item, owner);

        Item saved = itemRepository.save(item);
        return toDetail(saved, userId);
    }

    @Transactional
    public ItemDetailResponse updateItem(Long userId, Long itemId, SaveItemRequest req) {
        Item item = itemRepository.findWithDetailsByIdAndDeletedFalse(itemId)
                .orElseThrow(() -> new BusinessException(404, "物品不存在"));
        if (!item.getOwner().getId().equals(userId)) {
            throw new BusinessException(403, "无权编辑他人发布的物品");
        }
        if (item.getStatus() == ItemStatus.LOCKED || item.getStatus() == ItemStatus.EXCHANGED) {
            throw new BusinessException("当前物品正处于交换锁定或已交换状态，无法编辑");
        }

        Category category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new BusinessException("所选分类不存在"));
        applyFields(item, category, req);
        evaluateAuditStatus(item, item.getOwner());

        Item saved = itemRepository.save(item);
        return toDetail(saved, userId);
    }

    @Transactional
    public ItemSummaryResponse updateShelfStatus(Long userId, Long itemId, boolean onShelf) {
        Item item = itemRepository.findWithDetailsByIdAndDeletedFalse(itemId)
                .orElseThrow(() -> new BusinessException(404, "物品不存在"));
        if (!item.getOwner().getId().equals(userId)) {
            throw new BusinessException(403, "无权操作他人发布的物品");
        }
        if (item.getStatus() == ItemStatus.LOCKED || item.getStatus() == ItemStatus.EXCHANGED) {
            throw new BusinessException("物品已锁定或已交换，无法变更上下架状态");
        }
        if (onShelf) {
            if (item.getStatus() == ItemStatus.FORCE_OFF_SHELF) {
                throw new BusinessException("该物品已被管理员强制下架，无法自行重新上架，请编辑修改后再提交审核");
            }
            if (item.getStatus() == ItemStatus.PENDING_REVIEW) {
                throw new BusinessException("该物品正在审核中，请等待管理员审核通过");
            }
            item.setStatus(ItemStatus.ON_SHELF);
        } else {
            item.setStatus(ItemStatus.OFF_SHELF);
        }
        return toSummary(itemRepository.save(item), Set.of());
    }

    @Transactional
    public void deleteItem(Long userId, Long itemId) {
        Item item = itemRepository.findWithDetailsByIdAndDeletedFalse(itemId)
                .orElseThrow(() -> new BusinessException(404, "物品不存在"));
        if (!item.getOwner().getId().equals(userId)) {
            throw new BusinessException(403, "无权删除他人发布的物品");
        }
        if (exchangeOrderRepository.existsActiveOrderForItem(itemId, ACTIVE_EXCHANGE_STATUSES)) {
            throw new BusinessException("该物品存在进行中的交换订单，请先处理完订单后再删除");
        }
        item.setDeleted(true);
        item.setStatus(ItemStatus.OFF_SHELF);
        itemRepository.save(item);
    }

    @Transactional(readOnly = true)
    public PageResult<ItemSummaryResponse> searchPlaza(
            Long categoryId,
            ConditionLevel conditionLevel,
            Long tagId,
            String keyword,
            String sortBy,
            int page,
            int size,
            Long currentUserId
    ) {
        Sort sort = switch (sortBy == null ? "latest" : sortBy.toLowerCase(Locale.ROOT)) {
            case "credit" -> Sort.by(Sort.Order.desc("owner.creditScore"), Sort.Order.desc("createdAt"));
            case "popular" -> Sort.by(Sort.Order.desc("favoriteCount"), Sort.Order.desc("viewCount"), Sort.Order.desc("createdAt"));
            default -> Sort.by(Sort.Order.desc("createdAt"));
        };
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50), sort);
        Page<Item> result = itemRepository.searchPlaza(
                ItemStatus.ON_SHELF,
                categoryId,
                conditionLevel,
                tagId,
                keyword == null ? null : keyword.trim(),
                pageable
        );
        Set<Long> favoredIds = loadFavoriteIds(currentUserId);
        return PageResult.from(result.map(item -> toSummary(item, favoredIds)));
    }

    @Transactional
    public ItemDetailResponse getDetail(Long itemId, Long currentUserId) {
        Item item = itemRepository.findWithDetailsByIdAndDeletedFalse(itemId)
                .orElseThrow(() -> new BusinessException(404, "物品不存在或已删除"));

        boolean isOwner = currentUserId != null && item.getOwner().getId().equals(currentUserId);
        if (!isOwner && item.getStatus() == ItemStatus.ON_SHELF) {
            item.setViewCount(item.getViewCount() + 1);
            itemRepository.save(item);
        }
        return toDetail(item, currentUserId);
    }

    @Transactional(readOnly = true)
    public PageResult<ItemSummaryResponse> listMyItems(Long userId, ItemStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50));
        Page<Item> result = itemRepository.findMyItems(userId, status, pageable);
        Set<Long> favoredIds = loadFavoriteIds(userId);
        return PageResult.from(result.map(item -> toSummary(item, favoredIds)));
    }

    @Transactional(readOnly = true)
    public List<ItemSummaryResponse> listMyTradableItems(Long userId) {
        List<Item> items = itemRepository.findByOwnerIdAndStatusAndDeletedFalse(userId, ItemStatus.ON_SHELF);
        return items.stream().map(item -> toSummary(item, Set.of())).toList();
    }

    @Transactional
    public void favoriteItem(Long userId, Long itemId) {
        Item item = itemRepository.findWithDetailsByIdAndDeletedFalse(itemId)
                .orElseThrow(() -> new BusinessException(404, "物品不存在"));
        if (favoriteRepository.existsByUserIdAndItemId(userId, itemId)) {
            return;
        }
        ItemFavorite fav = new ItemFavorite();
        fav.setUserId(userId);
        fav.setItem(item);
        favoriteRepository.save(fav);

        item.setFavoriteCount(item.getFavoriteCount() + 1);
        itemRepository.save(item);
    }

    @Transactional
    public void unfavoriteItem(Long userId, Long itemId) {
        Optional<ItemFavorite> favOpt = favoriteRepository.findByUserIdAndItemId(userId, itemId);
        if (favOpt.isEmpty()) {
            return;
        }
        favoriteRepository.delete(favOpt.get());
        itemRepository.findById(itemId).ifPresent(item -> {
            item.setFavoriteCount(Math.max(0, item.getFavoriteCount() - 1));
            itemRepository.save(item);
        });
    }

    @Transactional(readOnly = true)
    public PageResult<ItemSummaryResponse> listMyFavorites(Long userId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50));
        Page<ItemFavorite> favPage = favoriteRepository.findByUserIdAndItemDeletedFalseOrderByCreatedAtDesc(userId, pageable);
        return PageResult.from(favPage.map(fav -> toSummary(fav.getItem(), Set.of(fav.getItem().getId()))));
    }

    private void applyFields(Item item, Category category, SaveItemRequest req) {
        item.setCategory(category);
        item.setTitle(req.title().trim());
        item.setConditionLevel(req.conditionLevel());
        item.setDescription(req.description().trim());
        item.setDesiredDesc(req.desiredDesc().trim());
        item.setImagesJson(writeImages(req.images()));

        Set<Tag> ownTags = resolveTags(req.ownTagIds(), req.customOwnTags(), category.getId());
        Set<Tag> desiredTags = resolveTags(req.desiredTagIds(), req.customDesiredTags(), null);
        item.setOwnTags(ownTags);
        item.setDesiredTags(desiredTags);
    }

    private void evaluateAuditStatus(Item item, User owner) {
        String hitWord = configService.findHitSensitiveWord(item.getTitle(), item.getDescription(), item.getDesiredDesc());
        boolean requireAudit = configService.getBoolean(SystemConfigService.KEY_REQUIRE_ITEM_AUDIT, false);
        boolean restrictedCredit = owner.getCreditScore() != null && owner.getCreditScore() < 60;

        if (hitWord != null) {
            item.setStatus(ItemStatus.PENDING_REVIEW);
            item.setAuditRemark("内容命中敏感词「" + hitWord + "」，已进入人工审核队列");
        } else if (restrictedCredit) {
            item.setStatus(ItemStatus.PENDING_REVIEW);
            item.setAuditRemark("当前账号处于信用受限等级，物品需经管理员审核后上架");
        } else if (requireAudit) {
            item.setStatus(ItemStatus.PENDING_REVIEW);
            item.setAuditRemark("平台已开启全量审核，等待管理员审核上架");
        } else {
            item.setStatus(ItemStatus.ON_SHELF);
            item.setAuditRemark(null);
        }
    }

    private Set<Tag> resolveTags(List<Long> tagIds, List<String> customNames, Long categoryId) {
        Set<Tag> result = new LinkedHashSet<>();
        if (tagIds != null && !tagIds.isEmpty()) {
            result.addAll(tagRepository.findAllById(tagIds));
        }
        if (customNames != null) {
            for (String raw : customNames) {
                if (raw != null && !raw.isBlank()) {
                    String trimmed = raw.trim();
                    if (trimmed.length() <= 30) {
                        result.add(categoryTagService.findOrCreateTagByName(trimmed, categoryId));
                    }
                }
            }
        }
        return result;
    }

    public List<String> parseImages(String imagesJson) {
        if (imagesJson == null || imagesJson.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(imagesJson, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    public String writeImages(List<String> images) {
        try {
            List<String> cleaned = images.stream()
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::trim)
                    .toList();
            if (cleaned.isEmpty()) {
                throw new BusinessException("请至少提供一张物品图片");
            }
            return objectMapper.writeValueAsString(cleaned);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("保存图片列表失败");
        }
    }

    private Set<Long> loadFavoriteIds(Long userId) {
        if (userId == null) {
            return Set.of();
        }
        return favoriteRepository.findByUserId(userId).stream()
                .map(fav -> fav.getItem().getId())
                .collect(Collectors.toSet());
    }

    public ItemSummaryResponse toSummary(Item item, Set<Long> favoredIds) {
        List<String> images = parseImages(item.getImagesJson());
        String cover = images.isEmpty() ? "" : images.get(0);
        return new ItemSummaryResponse(
                item.getId(),
                item.getTitle(),
                item.getCategory().getId(),
                item.getCategory().getName(),
                item.getConditionLevel(),
                item.getConditionLevel().getLabel(),
                cover,
                images,
                item.getDesiredDesc(),
                item.getStatus(),
                item.getStatus().getLabel(),
                item.getAuditRemark(),
                item.getViewCount(),
                item.getFavoriteCount(),
                favoredIds.contains(item.getId()),
                item.getOwnTags().stream().map(categoryTagService::toTag).toList(),
                item.getDesiredTags().stream().map(categoryTagService::toTag).toList(),
                userService.toPublic(item.getOwner()),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    public ItemDetailResponse toDetail(Item item, Long currentUserId) {
        List<String> images = parseImages(item.getImagesJson());
        boolean favorited = currentUserId != null && favoriteRepository.existsByUserIdAndItemId(currentUserId, item.getId());
        String contact = (currentUserId != null && item.getOwner().getId().equals(currentUserId))
                ? item.getOwner().getContactInfo()
                : null;
        return new ItemDetailResponse(
                item.getId(),
                item.getTitle(),
                item.getCategory().getId(),
                item.getCategory().getName(),
                item.getConditionLevel(),
                item.getConditionLevel().getLabel(),
                item.getDescription(),
                item.getDesiredDesc(),
                images,
                item.getStatus(),
                item.getStatus().getLabel(),
                item.getAuditRemark(),
                item.getViewCount(),
                item.getFavoriteCount(),
                favorited,
                item.getOwnTags().stream().map(categoryTagService::toTag).toList(),
                item.getDesiredTags().stream().map(categoryTagService::toTag).toList(),
                userService.toPublic(item.getOwner()),
                contact,
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}
