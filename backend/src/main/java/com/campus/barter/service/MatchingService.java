package com.campus.barter.service;

import com.campus.barter.dto.ItemDtos.MatchRecommendationItem;
import com.campus.barter.dto.ItemDtos.MatchRecommendationResponse;
import com.campus.barter.entity.Enums.ItemStatus;
import com.campus.barter.entity.Item;
import com.campus.barter.entity.Tag;
import com.campus.barter.repository.ItemFavoriteRepository;
import com.campus.barter.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 双向标签匹配推荐服务（UC-06 / FR-S10）
 * 核心逻辑：计算「我想要的 ↔ 别人有的」（正向匹配）与「别人想要的 ↔ 我有的」（逆向匹配）交集，
 * 对双向同时命中的物品给予双向协同加权，并结合发布者信用分综合排序，生成可解释的推荐理由。
 */
@Service
public class MatchingService {

    private final ItemRepository itemRepository;
    private final ItemFavoriteRepository favoriteRepository;
    private final ItemService itemService;

    public MatchingService(
            ItemRepository itemRepository,
            ItemFavoriteRepository favoriteRepository,
            ItemService itemService
    ) {
        this.itemRepository = itemRepository;
        this.favoriteRepository = favoriteRepository;
        this.itemService = itemService;
    }

    @Transactional(readOnly = true)
    public MatchRecommendationResponse recommendForUser(Long userId, int limit) {
        int maxResults = Math.min(Math.max(limit, 1), 30);
        List<Item> myItems = itemRepository.findByOwnerIdAndStatusAndDeletedFalse(userId, ItemStatus.ON_SHELF);
        List<Item> candidates = itemRepository.findByStatusAndDeletedFalseAndOwnerIdNot(ItemStatus.ON_SHELF, userId);
        Set<Long> favoredIds = favoriteRepository.findByUserId(userId).stream()
                .map(fav -> fav.getItem().getId())
                .collect(Collectors.toSet());

        Set<String> allMyDesiredTagNames = new LinkedHashSet<>();
        Set<String> allMyOwnTagNames = new LinkedHashSet<>();
        for (Item mine : myItems) {
            mine.getDesiredTags().forEach(t -> allMyDesiredTagNames.add(t.getName()));
            mine.getOwnTags().forEach(t -> allMyOwnTagNames.add(t.getName()));
        }

        // 异常分支 2a：用户暂无带期望标签的在架物品 -> 退化为高信用热门推荐
        if (myItems.isEmpty() || allMyDesiredTagNames.isEmpty()) {
            List<MatchRecommendationItem> fallback = candidates.stream()
                    .sorted(Comparator
                            .comparingInt((Item i) -> i.getOwner().getCreditScore()).reversed()
                            .thenComparing(Comparator.comparingInt(Item::getFavoriteCount).reversed())
                            .thenComparing(Comparator.comparingInt(Item::getViewCount).reversed()))
                    .limit(maxResults)
                    .map(item -> {
                        int hotScore = Math.min(95, 55 + Math.max(0, (item.getOwner().getCreditScore() - 80) / 2) + item.getFavoriteCount() * 3);
                        return new MatchRecommendationItem(
                                itemService.toSummary(item, favoredIds),
                                hotScore,
                                false,
                                List.of(),
                                List.of(),
                                null,
                                null,
                                "高信用热门推荐（发布并设置期望标签后可解锁精准双向匹配）"
                        );
                    })
                    .toList();

            return new MatchRecommendationResponse(
                    true,
                    "您暂未发布带期望标签的在架物品，当前已退化为高信用热门推荐；发布闲置并勾选期望标签后可开启精准双向匹配。",
                    List.copyOf(allMyDesiredTagNames),
                    List.copyOf(allMyOwnTagNames),
                    fallback
            );
        }

        List<MatchRecommendationItem> scored = new ArrayList<>();
        for (Item candidate : candidates) {
            MatchEvaluation best = evaluateBestPair(myItems, candidate);
            if (best != null && best.rawScore > 0) {
                int normalizedScore = Math.min(100, best.rawScore);
                scored.add(new MatchRecommendationItem(
                        itemService.toSummary(candidate, favoredIds),
                        normalizedScore,
                        best.bidirectional,
                        best.forwardMatches,
                        best.reverseMatches,
                        best.offerItem != null ? best.offerItem.getId() : null,
                        best.offerItem != null ? best.offerItem.getTitle() : null,
                        best.buildReason()
                ));
            }
        }

        scored.sort(Comparator
                .comparing(MatchRecommendationItem::bidirectional).reversed()
                .thenComparing(Comparator.comparingInt(MatchRecommendationItem::matchScore).reversed())
                .thenComparing(r -> r.item().owner().creditScore(), Comparator.reverseOrder()));

        List<MatchRecommendationItem> top = scored.stream().limit(maxResults).toList();
        String tip = top.isEmpty()
                ? "暂未找到与您期望标签产生交集的在架物品，建议适当扩充期望标签或前往物品广场浏览。"
                : "已根据您的 " + allMyDesiredTagNames.size() + " 个期望标签与在架物品为您智能匹配 " + top.size() + " 件高契合闲置。";

        return new MatchRecommendationResponse(
                false,
                tip,
                List.copyOf(allMyDesiredTagNames),
                List.copyOf(allMyOwnTagNames),
                top
        );
    }

    private MatchEvaluation evaluateBestPair(List<Item> myItems, Item candidate) {
        Set<String> candOwnNames = candidate.getOwnTags().stream().map(Tag::getName).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> candDesiredNames = candidate.getDesiredTags().stream().map(Tag::getName).collect(Collectors.toCollection(LinkedHashSet::new));
        String candCatName = candidate.getCategory().getName();

        MatchEvaluation best = null;
        for (Item mine : myItems) {
            Set<String> myDesiredNames = mine.getDesiredTags().stream().map(Tag::getName).collect(Collectors.toCollection(LinkedHashSet::new));
            Set<String> myOwnNames = mine.getOwnTags().stream().map(Tag::getName).collect(Collectors.toCollection(LinkedHashSet::new));
            String myCatName = mine.getCategory().getName();

            // 正向交集：我想要的 ∩ 对方有的
            List<String> forward = new ArrayList<>();
            for (String tag : myDesiredNames) {
                if (candOwnNames.contains(tag)) {
                    forward.add(tag);
                }
            }
            boolean forwardCategoryHit = myDesiredNames.contains(candCatName)
                    || containsIgnoreCase(mine.getDesiredDesc(), candCatName)
                    || candOwnNames.stream().anyMatch(t -> containsIgnoreCase(mine.getDesiredDesc(), t));

            // 逆向交集：对方想要的 ∩ 我有的
            List<String> reverse = new ArrayList<>();
            for (String tag : candDesiredNames) {
                if (myOwnNames.contains(tag)) {
                    reverse.add(tag);
                }
            }
            boolean reverseCategoryHit = candDesiredNames.contains(myCatName)
                    || containsIgnoreCase(candidate.getDesiredDesc(), myCatName)
                    || myOwnNames.stream().anyMatch(t -> containsIgnoreCase(candidate.getDesiredDesc(), t));

            int score = 0;
            score += forward.size() * 24;
            score += reverse.size() * 24;
            if (forward.isEmpty() && forwardCategoryHit) {
                score += 14;
                forward.add(candCatName + "(分类/关键词)");
            }
            if (reverse.isEmpty() && reverseCategoryHit) {
                score += 14;
                reverse.add(myCatName + "(分类/关键词)");
            }

            if (score == 0) {
                continue;
            }

            boolean bidirectional = !forward.isEmpty() && !reverse.isEmpty();
            if (bidirectional) {
                score += 26; // 双向匹配协同加权
            }

            int creditScore = candidate.getOwner().getCreditScore() == null ? 100 : candidate.getOwner().getCreditScore();
            int creditBoost = Math.max(0, Math.min(14, (creditScore - 80) / 3));
            score += creditBoost;

            if (best == null || score > best.rawScore) {
                best = new MatchEvaluation(score, bidirectional, forward, reverse, mine);
            }
        }
        return best;
    }

    private boolean containsIgnoreCase(String text, String token) {
        if (text == null || token == null || token.isBlank()) {
            return false;
        }
        return text.toLowerCase(Locale.ROOT).contains(token.toLowerCase(Locale.ROOT));
    }

    private static class MatchEvaluation {
        final int rawScore;
        final boolean bidirectional;
        final List<String> forwardMatches;
        final List<String> reverseMatches;
        final Item offerItem;

        MatchEvaluation(int rawScore, boolean bidirectional, List<String> forwardMatches, List<String> reverseMatches, Item offerItem) {
            this.rawScore = rawScore;
            this.bidirectional = bidirectional;
            this.forwardMatches = forwardMatches;
            this.reverseMatches = reverseMatches;
            this.offerItem = offerItem;
        }

        String buildReason() {
            if (bidirectional) {
                return "双向奔赴匹配：您期望换取【" + String.join("、", forwardMatches)
                        + "】对方正好拥有；同时对方期望【" + String.join("、", reverseMatches)
                        + "】，推荐用您的《" + offerItem.getTitle() + "》发起交换！";
            }
            if (!forwardMatches.isEmpty()) {
                return "需求命中：与您期望换取的【" + String.join("、", forwardMatches)
                        + "】标签高度匹配，可尝试用《" + offerItem.getTitle() + "》发起意向。";
            }
            return "对方需要：对方正在寻找【" + String.join("、", reverseMatches)
                    + "】，与您发布的《" + offerItem.getTitle() + "》相符，成交意愿高！";
        }
    }
}
