package com.buguagaoshu.food.service;


import com.buguagaoshu.food.config.WebConstant;
import com.buguagaoshu.food.data.BaseFood;
import com.buguagaoshu.food.data.FileData;
import com.buguagaoshu.food.data.ProductSku;
import com.buguagaoshu.food.data.SpecGroup;
import com.buguagaoshu.food.dto.CreateDishes;
import com.buguagaoshu.food.dto.CreateDishesResult;
import com.buguagaoshu.food.enums.FileExternalTypeEnum;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Pu Zhiwei {@literal puzhiweipuzhiwei@foxmail.com}
 * @create 2026-04-26
 * 菜品服务
 * 负责构建前端需要的最终数据
 * 保存结构化数据
 */
@Service
public class DishesService {
    private final FoodService foodService;

    private final SpecGroupService specGroupService;


    private final ProductSkuService productSkuService;

    private final FoodWithTagService foodWithTagService;
    
    private final FileDataService fileDataService;


    public DishesService(FoodService foodService,
                         SpecGroupService specGroupService,
                         ProductSkuService productSkuService,
                         FoodWithTagService foodWithTagService, 
                         FileDataService fileDataService) {
        this.foodService = foodService;
        this.specGroupService = specGroupService;
        this.productSkuService = productSkuService;
        this.foodWithTagService = foodWithTagService;
        this.fileDataService = fileDataService;
    }

    /**
     * 创建菜品
     * 逻辑如下：
     * 1、通过 CreateDishes 类中的属性创建 BaseFood，将 BaseFood 写入到 foodService
     * 2、然后读取 CreateDishes 中数据创建规格组 SpecGroup 保存
     * 3、读取 SpecGroup 中的 value 值创建 SpecValue 保存
     * 4、生成 SKU，系统根据商家选择的规格值，通过笛卡尔积算法自动生成所有可能的组合
     * 5、系统初始价格与库存均为 0
     * 6、最后，将这些组合信息批量插入到 ProductSku 中保存
     * */
    @Transactional(rollbackFor = Exception.class)
    public CreateDishesResult createDishes(CreateDishes createDishes) {
        // 1. 创建 BaseFood 并保存
        BaseFood baseFood = foodService.saveFood(createDishes);

        // 2. 创建 SpecGroup 并保存
        List<SpecGroup> specGroups = specGroupService.createSpecGroups(createDishes, baseFood);


        // 4. 生成 SKU 组合
        List<ProductSku> skuList = productSkuService.createSku(specGroups, baseFood);

        // 5. 批量保存 SKU
        if (!skuList.isEmpty()) {
            productSkuService.saveAllProductSku(skuList);
        }

        // 6、处理图片信息
        List<FileData> fileDataList = fileDataService.associateFiles(
                createDishes.getFileDataList(),
                baseFood.getId(),
                WebConstant.USE_FILE,
                FileExternalTypeEnum.FOOD
        );

        // 7. 构建返回结果
        CreateDishesResult result = new CreateDishesResult();
        result.setFood(baseFood);
        result.setSkuList(skuList);
        result.setSpecGroups(specGroups);
        result.setFileDataList(fileDataList);
        return result;
    }


    /**
     * 更新菜品，逻辑如下：
     * 1、在 foodService 中创建 updateFood 方法
     *    updateFood 方法应该首先查询需要修改的食物是否存在，存在才进行下一步
     *               创建新的 food 对象，复制用户要修改的属性，避免对如 allSales、updateTime这种由系统生成的数据被用户更改
     *               处理分类变更 分类变更应该由 foodWithTagService 维护
     *               保存数据变更
     *               返回变更后的数据
     * 2、暂时忽略对 SpecGroup 与 SpecValue 的变更
     *               由于 sku 的生成与 SpecGroup 与 SpecValue 相关
     *               直接变更这两属性可能造成 sku 列表数据异常，计划单独实现修改 SpecGroup 与 SpecValue 变更的方法
     *               以便降低系统复杂度
     * 3、在 productSkuService 方法中创建 updateSku方法，以便对用户上传的 sku 数据进行变更
     *                         updateSku 变更方法应该与 updateFood 方法相同，都应该先校验该sku是否存在
     *                         避免变更由系统维护的属性
     *                         由于sku应该是一个列表
     *                         保存变更应该批量保存、减少对数据库的读写
     *                         最后返回修改后的sku
     *
     *  注意：更新数据方法不应该删除原有数据，而是在原有数据上进行修改，删除原有数据再创建新的数据的模式，会造成后期订单数据读取异常
     * */
    @Transactional(rollbackFor = Exception.class)
    public CreateDishesResult updateDishes(CreateDishesResult createDishesResult) {
        BaseFood updateFoodData = createDishesResult.getFood();
        List<ProductSku> updateSkuList = createDishesResult.getSkuList();

        // 第八阶段补充修复（D-02）：在更新前记录旧基础价与旧售卖形态，
        // 供下方「基础价同步默认 SKU」判断使用。售卖形态按 ENABLE 的 SKU 集合判定，
        // 不以 specGroups 是否为空为准（残留规格组会误判，见 D-01）。
        BaseFood oldFood = foodService.getFood(updateFoodData.getId());
        BigDecimal oldBasePrice = oldFood.getBasePrice();
        List<ProductSku> oldSkuList = productSkuService.findByDishId(updateFoodData.getId());
        ProductSku oldDefaultSku = null;
        // 注意：oldDefaultSku 是受管实体，后续 updateSku 会原地改它的字段，
        // 因此旧单价必须现在就拷成不可变的值快照，不能事后从实体上读。
        BigDecimal oldDefaultSkuPrice = null;
        boolean hasEnabledSpecSku = false;
        for (ProductSku sku : oldSkuList) {
            if (sku.getStatus() == null || sku.getStatus() != WebConstant.ENABLE) {
                continue;
            }
            if (isDefaultSku(sku)) {
                oldDefaultSku = sku;
                oldDefaultSkuPrice = sku.getUnitPrice();
            } else {
                hasEnabledSpecSku = true;
            }
        }

        // 1. 更新菜品基础信息（包含分类变更处理）
        BaseFood updatedFood = foodService.updateFood(updateFoodData);

        // 2. 暂时忽略对 SpecGroup 与 SpecValue 的变更
        // 由于 SKU 的生成与 SpecGroup、SpecValue 相关，直接变更可能造成 SKU 列表数据异常
        // 计划单独实现修改 SpecGroup 与 SpecValue 的方法，以降低系统复杂度
        List<SpecGroup> specGroups = specGroupService.getSpecGroupsByDishId(updatedFood.getId());

        // 3. 批量更新 SKU 列表（只修改用户可编辑的属性，保护系统维护的属性）
        List<ProductSku> updatedSkuList = new ArrayList<>();
        if (updateSkuList != null && !updateSkuList.isEmpty()) {
            updatedSkuList = productSkuService.updateSku(updateSkuList);
        }

        // 第八阶段补充修复（D-02）：无规格售卖时，基础价变化同步默认 SKU 售价。
        // 规则：仅当存在 ENABLE 的默认 SKU 且不存在 ENABLE 的规格 SKU 时同步；
        // 商家在本次提交中显式改动了默认 SKU 的单价（与旧单价不同）时，以显式单价为准，不同步；
        // LOCK 的 SKU 不参与（oldDefaultSku 只取 ENABLE 的）；不影响历史订单（订单存的是快照）。
        BigDecimal newBasePrice = updatedFood.getBasePrice();
        if (oldDefaultSku != null && !hasEnabledSpecSku
                && oldBasePrice != null && newBasePrice != null
                && newBasePrice.compareTo(oldBasePrice) != 0) {
            BigDecimal submittedDefaultPrice = null;
            if (updateSkuList != null) {
                for (ProductSku submitted : updateSkuList) {
                    if (oldDefaultSku.getId().equals(submitted.getId())) {
                        submittedDefaultPrice = submitted.getUnitPrice();
                        break;
                    }
                }
            }
            boolean merchantKeptRowPrice = submittedDefaultPrice == null
                    || (oldDefaultSkuPrice != null
                        && submittedDefaultPrice.compareTo(oldDefaultSkuPrice) == 0);
            if (merchantKeptRowPrice) {
                Long defaultSkuId = oldDefaultSku.getId();
                ProductSku syncTarget = updatedSkuList.stream()
                        .filter(s -> defaultSkuId.equals(s.getId()))
                        .findFirst()
                        .orElse(oldDefaultSku);
                syncTarget.setUnitPrice(newBasePrice);
                List<ProductSku> syncedList = productSkuService.updateSku(List.of(syncTarget));
                // 让返回结果反映同步后的价格（仅替换已在返回列表中的对应项）
                for (ProductSku synced : syncedList) {
                    for (int i = 0; i < updatedSkuList.size(); i++) {
                        if (synced.getId().equals(updatedSkuList.get(i).getId())) {
                            updatedSkuList.set(i, synced);
                        }
                    }
                }
            }
        }

        // 更新文件关联
        List<FileData> fileDataList = fileDataService.updateAssociateFiles(
                createDishesResult.getFileDataList(),
                updatedFood.getId(),
                WebConstant.USE_FILE,
                FileExternalTypeEnum.FOOD
        );

        // 4. 构建返回结果
        CreateDishesResult result = new CreateDishesResult();
        result.setFood(updatedFood);
        result.setSkuList(updatedSkuList);
        result.setSpecGroups(specGroups);
        result.setFileDataList(fileDataList);
        return result;
    }


    /** 默认 SKU 的判定：specs 为空或 "[]"（与 ProductSkuService 生成默认 SKU 的约定一致） */
    private boolean isDefaultSku(ProductSku sku) {
        String specs = sku.getSpecs();
        return specs == null || specs.trim().isEmpty() || specs.trim().equals("[]");
    }


    /**
     * 获取菜品列表
     * */
    public Page<BaseFood> findBaseFoodList(Integer page, Integer size, String key) {
        return foodService.findAll(page, size, key);
    }

    /**
     * 获取该菜品的菜品信息与所有 SKU
     */
    public CreateDishesResult getDishes(Long id) {
        CreateDishesResult result = new CreateDishesResult();
        BaseFood baseFood = foodService.getFood(id);

        // 获取分类信息
        baseFood.setCategoryIds(foodWithTagService.getFoodTag(baseFood.getId()));
        result.setFood(baseFood);
        // 从数据库中获取该菜品的所有 SKU
        List<ProductSku> skuList = productSkuService.findByDishId(id);
        result.setSkuList(skuList);
        // 从数据库中获取该菜品的所有规格组
        List<SpecGroup> specGroups = specGroupService.getSpecGroupsByDishId(id);
        result.setSpecGroups(specGroups);
        // 获取文件信息
        List<FileData> fileDataList = fileDataService.findFileByExternalId(baseFood.getId(), WebConstant.USE_FILE, FileExternalTypeEnum.FOOD);
        result.setFileDataList(fileDataList);
        return result;
    }

}
