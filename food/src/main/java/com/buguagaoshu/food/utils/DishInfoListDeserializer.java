package com.buguagaoshu.food.utils;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.deser.std.StdDeserializer;

import java.util.List;

/**
 * B2 菜品信息结构化：新建菜品（CreateDishes）三个列表字段的严格反序列化器。
 *
 * <p>与更新路径 BaseFood @JsonSetter 共用
 * {@link DishInfoUtils#parseJsonNodeStringList(JsonNode, String)}：
 * 数组元素必须为字符串，数字、布尔、对象等非字符串元素抛 BusinessException(400)
 * 明确拒绝，不再由 Jackson 默认悄悄转成字符串保存。
 * 超限校验（条数/单条字数）不在此处做，由 Service 层在清洗后统一校验，
 * 见 {@link DishInfoUtils#validateDishInfo(List, List, List, String)}。
 */
public class DishInfoListDeserializer extends StdDeserializer<List<String>> {

    public DishInfoListDeserializer() {
        super(List.class);
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<String> deserialize(JsonParser p, DeserializationContext ctxt) {
        // 先取当前字段名（读树之后仍可取，但先取更稳妥），用于错误提示中的中文名
        String fieldName = p.currentName();
        JsonNode node = p.readValueAsTree();
        return DishInfoUtils.parseJsonNodeStringList(node, DishInfoUtils.fieldLabel(fieldName));
    }
}
