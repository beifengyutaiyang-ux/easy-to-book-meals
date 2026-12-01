package com.buguagaoshu.food.utils;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * B2 菜品信息结构化：原料 / 过敏原 / 忌口提醒 / 饮食备注的 JSON 与清洗工具。
 *
 * <p>存储口径：三个列表字段在数据库以 TEXT 列存 JSON 数组文本，
 * API 层始终返回真实数组（不返回 JSON 字符串），见 {@code BaseFood}。
 *
 * <p>清洗规则（后端统一清洗）：trim、去空、去重（保序）、
 * 每列表最多 {@link #MAX_ITEMS} 条、单条最多 {@link #MAX_ITEM_LENGTH} 字（超长截断）、
 * 备注最多 {@link #MAX_NOTE_LENGTH} 字（超长截断，空白按 null 计）。
 * 解析失败或空值时返回空列表/ null，绝不抛 500（老数据 NULL 兼容）。
 */
public final class DishInfoUtils {

    /** 每个列表最多条数 */
    public static final int MAX_ITEMS = 20;

    /** 单条最多字数 */
    public static final int MAX_ITEM_LENGTH = 50;

    /** 饮食备注最多字数 */
    public static final int MAX_NOTE_LENGTH = 200;

    private DishInfoUtils() {}

    /**
     * 清洗字符串列表：trim、去空、去重（保序）、超长截断、超量只保留前 N 条。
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
            if (text.length() > MAX_ITEM_LENGTH) {
                text = text.substring(0, MAX_ITEM_LENGTH);
            }
            seen.add(text);
            if (seen.size() >= MAX_ITEMS) {
                break;
            }
        }
        return new ArrayList<>(seen);
    }

    /**
     * 清洗饮食备注：trim，空白按 null 计，超长截断。
     */
    public static String cleanNote(String note) {
        if (note == null) {
            return null;
        }
        String text = note.trim();
        if (text.isEmpty()) {
            return null;
        }
        return text.length() > MAX_NOTE_LENGTH ? text.substring(0, MAX_NOTE_LENGTH) : text;
    }

    /**
     * 把库里的 JSON 文本解析为字符串列表。
     * null/空白/解析失败时返回空列表（老数据 NULL 兼容，绝不抛异常）。
     */
    public static List<String> parseStringList(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            List<String> list = JsonUtils.toObject(json, new TypeReference<List<String>>() {});
            return list == null ? new ArrayList<>() : new ArrayList<>(list);
        } catch (Exception e) {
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
     * 解析反序列化入口的 JsonNode：同时接受 JSON 数组与 JSON 文本两种形态
     * （GET 原样回传不 500，第七阶段教训）。
     * null/空节点返回空列表。
     */
    public static List<String> parseJsonNodeStringList(JsonNode node) {
        if (node == null || node.isNull()) {
            return new ArrayList<>();
        }
        if (node.isArray()) {
            List<String> list = new ArrayList<>();
            node.forEach(n -> {
                if (!n.isNull()) {
                    list.add(n.asText());
                }
            });
            return list;
        }
        if (node.isTextual()) {
            return parseStringList(node.asText());
        }
        return new ArrayList<>();
    }
}
