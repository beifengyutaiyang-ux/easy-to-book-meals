package com.buguagaoshu.food.data;

import com.buguagaoshu.food.enums.PriceType;
import com.buguagaoshu.food.utils.DishInfoUtils;
import com.buguagaoshu.food.valid.ListValue;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;


import java.math.BigDecimal;
import java.util.List;


/**
 * @author Pu Zhiwei {@literal puzhiweipuzhiwei@foxmail.com}
 * @create 2026-04-26
 * 基础食品信息
 * 价格与折扣信息应该在 SKU 中设置
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "base_food_table", indexes = {
        @Index(name = "idx_base_food_status", columnList = "status"),
        @Index(name = "idx_base_food_monthlySales", columnList = "monthlySales"),
        @Index(name = "idx_base_food_allSales", columnList = "allSales"),
        @Index(name = "idx_base_food_create_user", columnList = "createUser"),
        @Index(name = "idx_base_food_storefront", columnList = "storefrontId")
})
public class BaseFood {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    private String name;


    /**
     * TODO 创建人
     * */
    private Long createUser;


    /**
     * TODO 所属店面
     * */
    private Long storefrontId;

    /**
     * 菜品描述
     */
    @Column(columnDefinition = "longtext")
    private String description;

    /**
     * 首选显示照片
     * */
    private String topImage;

    /**
     * 其它图片数组 ["url1","url2"]
     * */
    @Column(columnDefinition = "text")
    private String imageList;

    /**
     * 计价方式，默认按份
     * */
    @ListValue(value = {0, 1, 2})
    private Integer priceType = PriceType.FIXED.code;

    /**
     * 基础价格
     * */
    private BigDecimal basePrice;


    /**
     * 接收前端分类数据
     * 展示分类数据
     * 分类数据单独查询
     * */
    @Transient
    private List<FoodTag> categoryIds;

    /**
     * 月销量
     */
    private Long monthlySales;

    /**
     * 总销量
     */
    private Long allSales;


    /**
     * 库存数量
     * -1 不限制库存
     */
    private Long stock;


    /**
     * 菜品状态：0-下架，1-上架
     */
    @ListValue(value = {0, 1})
    private Integer status;


    /**
     * B2 菜品信息结构化：原料列表。
     * 库里以 TEXT 列存 JSON 数组文本；API 层始终返回真实数组。
     * 下方手写访问器（字段排除 Lombok 生成）：String 列本身不对 Jackson 暴露，
     * List 访问器负责序列化，双形态 @JsonSetter 负责反序列化。
     */
    @Column(columnDefinition = "text")
    @JsonIgnore
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private String ingredients;

    /**
     * B2 菜品信息结构化：过敏原列表（与 ingredients 同口径）。
     */
    @Column(columnDefinition = "text")
    @JsonIgnore
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private String allergens;

    /**
     * B2 菜品信息结构化：忌口提醒列表（与 ingredients 同口径）。
     */
    @Column(columnDefinition = "text")
    @JsonIgnore
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private String dietaryWarnings;

    /**
     * B2 菜品信息结构化：饮食备注（单行补充说明，空白按 null 计）。
     * dietaryNotePresent 用于区分“提交里没带该字段”（更新时保留原值）
     * 与“提交里显式清空”（更新时清空），见 updateFood。
     */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private String dietaryNote;

    @Transient
    @JsonIgnore
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private boolean dietaryNotePresent;

    @JsonProperty("ingredients")
    public List<String> getIngredients() {
        return DishInfoUtils.parseStringList(ingredients);
    }

    @JsonIgnore
    public void setIngredients(List<String> ingredients) {
        this.ingredients = DishInfoUtils.toJsonString(DishInfoUtils.cleanStringList(ingredients));
    }

    /**
     * 双形态反序列化入口：同时接受 JSON 数组与 JSON 文本
     * （GET 原样回传不 500，第七阶段教训；复用 ProductSku 的模式）。
     */
    @JsonSetter("ingredients")
    public void setIngredientsFromJson(JsonNode node) {
        setIngredients(DishInfoUtils.parseJsonNodeStringList(node, "原料"));
    }

    /** 供更新逻辑判断提交里是否带了该字段（raw 为 null 表示没带，保留库里原值）。 */
    @JsonIgnore
    public String getIngredientsRaw() {
        return ingredients;
    }

    @JsonProperty("allergens")
    public List<String> getAllergens() {
        return DishInfoUtils.parseStringList(allergens);
    }

    @JsonIgnore
    public void setAllergens(List<String> allergens) {
        this.allergens = DishInfoUtils.toJsonString(DishInfoUtils.cleanStringList(allergens));
    }

    @JsonSetter("allergens")
    public void setAllergensFromJson(JsonNode node) {
        setAllergens(DishInfoUtils.parseJsonNodeStringList(node, "过敏原"));
    }

    @JsonIgnore
    public String getAllergensRaw() {
        return allergens;
    }

    @JsonProperty("dietaryWarnings")
    public List<String> getDietaryWarnings() {
        return DishInfoUtils.parseStringList(dietaryWarnings);
    }

    @JsonIgnore
    public void setDietaryWarnings(List<String> dietaryWarnings) {
        this.dietaryWarnings = DishInfoUtils.toJsonString(DishInfoUtils.cleanStringList(dietaryWarnings));
    }

    @JsonSetter("dietaryWarnings")
    public void setDietaryWarningsFromJson(JsonNode node) {
        setDietaryWarnings(DishInfoUtils.parseJsonNodeStringList(node, "忌口提醒"));
    }

    @JsonIgnore
    public String getDietaryWarningsRaw() {
        return dietaryWarnings;
    }

    public String getDietaryNote() {
        return dietaryNote;
    }

    public void setDietaryNote(String dietaryNote) {
        this.dietaryNotePresent = true;
        this.dietaryNote = DishInfoUtils.cleanNote(dietaryNote);
    }

    @JsonIgnore
    public boolean isDietaryNotePresent() {
        return dietaryNotePresent;
    }


    private Long createTime;


    private Long updateTime;
}
