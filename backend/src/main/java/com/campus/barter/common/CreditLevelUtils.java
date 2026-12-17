package com.campus.barter.common;

import java.util.List;

public final class CreditLevelUtils {

    private CreditLevelUtils() {
    }

    public record CreditLevelInfo(
            String code,
            String name,
            int minScore,
            Integer maxScore,
            String badgeColor,
            String description,
            List<String> privileges
    ) {
    }

    public static final List<CreditLevelInfo> ALL_LEVELS = List.of(
            new CreditLevelInfo(
                    "EXCELLENT",
                    "信用极好",
                    120,
                    null,
                    "#059669",
                    "高频履约且口碑极佳的校园诚信交换达人",
                    List.of("物品广场「信用优先」排序最高曝光权重", "双向标签匹配推荐额外加权", "专属「信用极好」绿色徽章标识", "可同时发起最多 10 个交换意向")
            ),
            new CreditLevelInfo(
                    "GOOD",
                    "信用良好",
                    90,
                    119,
                    "#2563eb",
                    "遵守校园以物换物公约、履约记录良好的同学",
                    List.of("正常使用发布、匹配推荐与交换全部功能", "展示「信用良好」蓝色标识", "可同时发起最多 6 个交换意向")
            ),
            new CreditLevelInfo(
                    "FAIR",
                    "信用一般",
                    60,
                    89,
                    "#d97706",
                    "存在少量差评或爽约记录，建议提升履约体验",
                    List.of("正常浏览与发起交换（同时最多 3 个进行中意向）", "发布物品时提示成色需如实描述", "完成好评交换可快速恢复至信用良好")
            ),
            new CreditLevelInfo(
                    "RESTRICTED",
                    "信用受限",
                    0,
                    59,
                    "#dc2626",
                    "信用分过低，部分主动交换功能受限",
                    List.of("新发布物品强制进入管理员审核队列", "同时仅可进行 1 个交换意向", "建议积极履约或联系管理员申诉整改")
            )
    );

    public static CreditLevelInfo resolve(int score) {
        for (CreditLevelInfo level : ALL_LEVELS) {
            if (score >= level.minScore()) {
                return level;
            }
        }
        return ALL_LEVELS.get(ALL_LEVELS.size() - 1);
    }

    public static int maxActiveInitiatedOrders(int score) {
        if (score >= 120) {
            return 10;
        }
        if (score >= 90) {
            return 6;
        }
        if (score >= 60) {
            return 3;
        }
        return 1;
    }
}
