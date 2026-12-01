package com.buguagaoshu.food.utils;

import com.buguagaoshu.food.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * B2 菜品信息结构化：原料 / 过敏原 / 忌口提醒 / 饮食备注的 JSON 与清洗、校验工具。
 *
 * <p>存储口径：三个列表字段在数据库以 TEXT 列存 JSON 数组文本，
 * API 层始终返回真实数组（不返回 JSON 字符串），见 {@code BaseFood}。
 *
 * <p>清洗与校验分离（B2 阶段一修正轮，GPT 复核要求）：
 * 清洗只修格式问题（trim、去空、去重保序），校验负责拒绝超限数据；
 * 超过 {@link #MAX_ITEMS} 条、单条超过 {@link #MAX_ITEM_LENGTH} 字、
 * 备注超过 {@link #MAX_NOTE_LENGTH} 字时一律明确拒绝（400），
 * 不再静默截断——尤其过敏原字段，截断可能改变原意。
 * 新建 /dishes/add 与更新 /dishes/update 两条路径共用同一套校验逻辑。
 */
public final class DishInfoUtils {

    private static final Logger log = LoggerFactory.getLogger(DishInfoUtils.class);

    /** 每个列表最多条数 */
    public static final int MAX_ITEMS = 20;

    /** 单条最多字数 */
    public static final int MAX_ITEM_LENGTH = 50;

    /** 饮食备注最多字数 */
    public static final int MAX_NOTE_LENGTH = 200;

    private DishInfoUtils() {}

    /**
     * JSON 字段名对应的中文名（用于校验错误提示）。
     */
    public static String fieldLabel(String jsonFieldName) {
        return switch (jsonFieldName) {
            case "ingredients" -> "原料";
            case "allergens" -> "过敏原";
            case "dietaryWarnings" -> "忌口提醒";
            case "dietaryNote" -> "饮食备注";
            default -> "菜品信息";
        };
    }

    /**
     * 清洗字符串列表：仅 trim、去空、去重（保序）。
     * 不截断、不封顶——超限由 {@link #validateStringList(List, String)} 拒绝。
     * 输入为 null 时返回 null（表示“未提供”，与空列表区分）。
     */
    public static List<String> cleanStringList(List<String> input) {
        if (input == null) {
            return null;
        }
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        for (String item : input) {
            if (item == null) {
                continue;
            }
            String text = item.trim();
            if (text.isEmpty()) {
                continue;
            }
            seen.add(text);
        }
        return new ArrayList<>(seen);
    }

    /**
     * 校验已清洗的列表：超过条数上限或单条超长时抛 BusinessException(400)。
     * 输入为 null（字段未提供）时直接通过。
     */
    public static void validateStringList(List<String> cleaned, String fieldLabel) {
        if (cleaned == null) {
            return;
        }
        if (cleaned.size() > MAX_ITEMS) {
            throw new BusinessException(400, fieldLabel + "最多填写 " + MAX_ITEMS + " 条");
        }
        for (int i = 0; i < cleaned.size(); i++) {
            String item = cleaned.get(i);
            if (item != null && item.length() > MAX_ITEM_LENGTH) {
                throw new BusinessException(400, fieldLabel + "第 " + (i + 1) + " 条超过 "
                        + MAX_ITEM_LENGTH + " 字");
            }
        }
    }

    /**
     * 清洗饮食备注：仅 trim，空白按 null 计。
     * 不截断——超长由 {@link #validateNote(String)} 拒绝。
     */
    public static String cleanNote(String note) {
        if (note == null) {
            return null;
        }
        String text = note.trim();
        return text.isEmpty() ? null : text;
    }

    /**
     * 校验饮食备注：超过字数上限时抛 BusinessException(400)。
     * 输入为 null（未提供/已清空）时直接通过。
     */
    public static void validateNote(String note) {
        if (note != null && note.length() > MAX_NOTE_LENGTH) {
            throw new BusinessException(400, "饮食备注最多 " + MAX_NOTE_LENGTH + " 字");
        }
    }

    /**
     * 统一校验 4 个字段（已清洗后的值）。
     * 新建与更新两条路径共用：saveFood / updateFood 在落库前调用。
     * null 表示字段未提供，直接通过。
     */
    public static void validateDishInfo(List<String> ingredients, List<String> allergens,
                                        List<String> dietaryWarnings, String dietaryNote) {
        validateStringList(ingredients, "原料");
        validateStringList(allergens, "过敏原");
        validateStringList(dietaryWarnings, "忌口提醒");
        validateNote(dietaryNote);
    }

    /**
     * 把库里的 JSON 文本解析为字符串列表（读路径，GET 返回用）。
     * null/空白/解析失败时返回空列表（老数据 NULL 兼容，绝不抛异常）。
     * 解析失败时记一条 warn 日志：数据库损坏不能等同于“商家没有填写”，
     * 该字段含过敏原信息，静默吞掉会掩盖数据问题。
     */
    public static List<String> parseStringList(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            List<String> list = JsonUtils.toObject(json, new TypeReference<List<String>>() {});
            return list == null ? new ArrayList<>() : new ArrayList<>(list);
        } catch (Exception e) {
            String preview = json.length() > 100 ? json.substring(0, 100) + "…" : json;
            log.warn("菜品信息 JSON 解析失败，按空列表处理（库值片段）: {}", preview);
            return new ArrayList<>();
        }
    }

    /**
     * 把字符串列表序列化为 JSON 文本；输入为 null 时返回 null。
     * 序列化失败时兜底 "[]"。
     */
    public static String toJsonString(List<String> list) {
        if (list == null) {
            return null;
        }
        try {
            return JsonUtils.toJson(list);
        } catch (Exception e) {
            return "[]";
        }
    }

    /**
     * 严格解析提交入口的 JsonNode（写路径，BaseFood @JsonSetter 与
     * CreateDishes 自定义反序列化器共用）：同时接受 JSON 数组与 JSON 文本两种形态
     * （GET 原样回传不 500，第七阶段教训）。
     * 与读路径不同，这里不静默容错：数组元素必须为字符串，
     * 数字、布尔、对象等非字符串元素一律抛 BusinessException(400) 明确拒绝，
     * 不再经 asText() 悄悄转成字符串保存。
     * null/空节点表示“显式清空”，返回空列表。
     */
    public static List<String> parseJsonNodeStringList(JsonNode node, String fieldLabel) {
        if (node == null || node.isNull()) {
            return new ArrayList<>();
        }
        if (node.isArray()) {
            return parseStringArrayNode(node, fieldLabel);
        }
        if (node.isTextual()) {
            JsonNode tree;
            try {
                tree = JsonUtils.toObject(node.asText(), new TypeReference<JsonNode>() {});
            } catch (Exception e) {
                throw new BusinessException(400, fieldLabel + "数据格式不正确");
            }
            if (tree == null || !tree.isArray()) {
                throw new BusinessException(400, fieldLabel + "应为字符串数组");
            }
            return parseStringArrayNode(tree, fieldLabel);
        }
        throw new BusinessException(400, fieldLabel + "应为字符串数组");
    }

    /**
     * 严格解析 JSON 数组节点：元素必须为字符串；null 元素跳过（与旧行为一致）；
     * 数字、布尔、对象、数组等非字符串元素抛 BusinessException(400)。
     */
    private static List<String> parseStringArrayNode(JsonNode arrayNode, String fieldLabel) {
        List<String> list = new ArrayList<>();
        for (JsonNode element : arrayNode) {
            if (element == null || element.isNull()) {
                continue;
            }
            if (!element.isTextual()) {
                throw new BusinessException(400, fieldLabel + "列表元素必须为字符串");
            }
            list.add(element.asText());
        }
        return list;
    }
}
