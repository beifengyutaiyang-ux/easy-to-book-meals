package com.buguagaoshu.food.data;

import com.buguagaoshu.food.config.WebConstant;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import com.buguagaoshu.food.utils.JsonUtils;
import com.buguagaoshu.food.utils.MD5Util;
import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * @author Pu Zhiwei {@literal puzhiweipuzhiwei@foxmail.com}
 * @create 2026-04-26
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "product_sku_table", indexes = {
        @Index(name = "idx_sku_dishId", columnList = "dishId"),
        @Index(name = "idx_sku_status", columnList = "status"),
        @Index(name = "idx_sku_storefront", columnList = "status")
})
public class ProductSku {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    /**
     * 关联的菜品ID
     */
    private Long dishId;

    /**
     * TODO 所属店面
     * */
    private Long storefrontId;

    /**
     * 该sku的描述
     * */
    @Column(columnDefinition = "text")
    private String description = "";

    /**
     * 该SKU的价格
     */
    private BigDecimal unitPrice;   // 单价（固定价格=总价，称重=每斤单价）

    private String unit;            // 单位：份、斤、克

    /**
     * 该SKU的库存
     * -1 表示不限库存
     */
    private Long stock = WebConstant.UNLIMITED_INVENTORY;

    /**
     * 折扣
     * */
    private Double discount;

    /**
     * 优惠截至日期
     * 0 为永远优惠
     * */
    private Long discountEndTime;

    /**
     * 总销量
     */
    private Long sales;

    /**
     * 规格值ID的JSON数组，例如 "[1, 5]"
     * 1 和 5 分别代表 spec_value 表中的ID
     * 由小到大排序
     */
    @Column(columnDefinition = "text")
    private String specs;

    /**
     * 规格值ID的JSON数组 MD5 值
     * */
    private String specsHash;


    /**
     * 规格值名称缓存
     * ["", ""]
     * */
    @Column(columnDefinition = "text")
    private String specNames;

    /**
     * 是否启用：1-启用，0-禁用
     */
    private Integer status;

    @JsonIgnore
    public void setSpecs(List<Long> specs) {
        // 由小到大排序
        Collections.sort(specs);
        //
        try {
            this.specs = JsonUtils.toJson(specs);
        } catch (Exception e) {
            this.specs = "[]";
        }
    }

    @JsonIgnore
    public void setSpecNames(Map<Long, String> specNames) {
        try {
            this.specNames = JsonUtils.toJson(specNames);
        } catch (Exception e) {
            this.specNames = "[]";
        }
    }


    // @JsonIgnore 标注 setter 会连带忽略整个属性的序列化，这里显式声明 getter
    // 保证 specs/specNames 仍按 JSON 字符串输出（现有读取方的契约不变）。
    @JsonProperty
    public String getSpecs() {
        return specs;
    }

    @JsonProperty
    public String getSpecNames() {
        return specNames;
    }

    /**
     * 第七阶段：统一反序列化契约。实体 getter 输出 JSON 字符串，而原 setter 只接受
     * 数组/对象，导致 GET 结果原样回传 update 时反序列化 500。此入口同时接受
     * 两种形式：数组/对象（前端编辑页现状）与 JSON 文本（GET 原样回传），
     * 转换后统一走原 setter 落库。序列化输出不变，兼容全部现有读取方。
     */
    @JsonSetter("specs")
    public void setSpecsFromJson(JsonNode node) {
        if (node == null || node.isNull()) {
            setSpecs(List.of());
        } else if (node.isArray()) {
            List<Long> ids = new java.util.ArrayList<>();
            node.forEach(n -> ids.add(n.asLong()));
            setSpecs(ids);
        } else if (node.isTextual()) {
            setSpecs(JsonUtils.toObject(node.asText(), new TypeReference<List<Long>>() {}));
        }
    }

    @JsonSetter("specNames")
    public void setSpecNamesFromJson(JsonNode node) {
        if (node == null || node.isNull()) {
            setSpecNames(Map.of());
        } else if (node.isObject()) {
            Map<Long, String> names = new java.util.HashMap<>();
            node.properties().forEach(e -> names.put(Long.valueOf(e.getKey()), e.getValue().asText()));
            setSpecNames(names);
        } else if (node.isTextual()) {
            setSpecNames(JsonUtils.toObject(node.asText(), new TypeReference<Map<Long, String>>() {}));
        }
    }

    public void setSpecsHash(String specs) {
        this.specsHash = MD5Util.getMD5(specs);
    }
}
