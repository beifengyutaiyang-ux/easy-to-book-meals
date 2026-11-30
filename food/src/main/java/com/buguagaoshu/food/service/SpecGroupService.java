package com.buguagaoshu.food.service;

import com.buguagaoshu.food.data.BaseFood;
import com.buguagaoshu.food.data.SpecGroup;
import com.buguagaoshu.food.data.SpecValue;
import com.buguagaoshu.food.dto.CreateDishes;
import com.buguagaoshu.food.dto.UpdateSpecGroupDto;
import com.buguagaoshu.food.repository.SpecGroupRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * @author Pu Zhiwei {@literal puzhiweipuzhiwei@foxmail.com}
 * @create 2026-04-27
 */
@Service
public class SpecGroupService {
    private final SpecGroupRepository specGroupRepository;

    private final SpecValueService specValueService;

    public SpecGroupService(SpecGroupRepository specGroupRepository,
                            SpecValueService specValueService) {
        this.specGroupRepository = specGroupRepository;

        this.specValueService = specValueService;
    }

    public SpecGroup saveSpecGroup(SpecGroup specGroup) {
        return specGroupRepository.save(specGroup);
    }

    public Iterable<SpecGroup> saveALlGroups(List<SpecGroup> specGroups) {
        return specGroupRepository.saveAll(specGroups);
    }

    /**
     * 第九阶段实施准备（O-3）：清洗规格组数据。
     * 去除名称为空的规格值、名称为空的规格组、以及清洗后没有任何规格值的规格组，
     * 并对保留的名称做 trim。此前建菜表单默认携带一个空名规格组脚手架，
     * 提交后原样落库，导致「无规格菜」也带着空名组（顾客端与商家端都会被误导）。
     * 前端已同步过滤，这里是后端兜底（覆盖 App 与直接调用 API 的客户端）。
     */
    static List<SpecGroup> sanitizeSpecGroups(List<SpecGroup> specGroups) {
        List<SpecGroup> cleaned = new ArrayList<>();
        if (specGroups == null) {
            return cleaned;
        }
        for (SpecGroup group : specGroups) {
            if (group == null || group.getName() == null || group.getName().trim().isEmpty()) {
                continue;
            }
            group.setName(group.getName().trim());
            List<SpecValue> values = new ArrayList<>();
            if (group.getValues() != null) {
                for (SpecValue value : group.getValues()) {
                    if (value == null || value.getName() == null || value.getName().trim().isEmpty()) {
                        continue;
                    }
                    value.setName(value.getName().trim());
                    values.add(value);
                }
            }
            if (values.isEmpty()) {
                continue;
            }
            group.setValues(values);
            cleaned.add(group);
        }
        return cleaned;
    }

    /**
     * 创建 SpecGroup 并保存
     * */
    public List<SpecGroup> createSpecGroups(CreateDishes createDishes, BaseFood baseFood) {
        List<SpecGroup> specGroups = sanitizeSpecGroups(createDishes.getSpecGroups());

        if (specGroups != null && !specGroups.isEmpty()) {
            for (SpecGroup specGroup : specGroups) {
                specGroup.setDishId(baseFood.getId());
            }
            // 批量保存
            saveALlGroups(specGroups);

            for (SpecGroup specGroup : specGroups) {
                // 3. 创建 SpecValue 并保存
                List<SpecValue> specValues = specGroup.getValues();

                if (specValues != null && !specValues.isEmpty()) {
                    // 批量保存 SpecValue
                    specValueService.saveAllSpecValue(specValues);

                    for (SpecValue specValue : specValues) {
                        specValue.setGroupId(specGroup.getId());
                    }
                }
            }
        }
        return specGroups;
    }

    /**
     * 更新 SpecGroup
     * 逻辑如下：
     * 1、获取用户传递过来需要更新的 SpecGroup 组
     * 2、使用 getSpecGroupsByDishId 方法获取当前数据库中的 SpecGroup 组
     * 3、将用户传递过来的新的  SpecGroup 组与旧 SpecGroup 对比
     * 4、批量更新并保存数据
     * 5、返回新的 SpecGroup 组数据
     * */
    public List<SpecGroup> updateSpecGroups(UpdateSpecGroupDto updateSpecGroupDto) {
        // 1. 获取用户传递过来需要更新的 SpecGroup 组（先做 O-3 清洗：
        //    全部为空名的提交清洗后即为空列表，走下方「移除全部规格」的删除路径）
        List<SpecGroup> newSpecGroups = sanitizeSpecGroups(updateSpecGroupDto.getSpecGroups());
        Long dishId = updateSpecGroupDto.getDishesId();

        if (newSpecGroups == null || newSpecGroups.isEmpty()) {
            // 第八阶段补充修复（D-01）：商家提交空规格组 = 移除该菜品全部规格。
            // 此前这里直接返回，导致旧 SpecGroup/SpecValue 行永久残留：
            // SKU 侧已切换为默认 SKU 售卖，详情接口却仍返回规格组，
            // 顾客端选规格器因此落入「有规格组但无可匹配 SKU」的死路。
            // 现在与非空路径的删除语义保持一致：删光该菜品现有的规格组及其规格值。
            List<SpecGroup> existingGroups = getSpecGroupsByDishId(dishId);
            if (!existingGroups.isEmpty()) {
                List<Long> existingGroupIds = existingGroups.stream()
                        .map(SpecGroup::getId)
                        .collect(Collectors.toList());
                List<Long> existingValueIds = specValueService.findSpecValueByGroupIds(existingGroupIds)
                        .stream()
                        .map(SpecValue::getId)
                        .collect(Collectors.toList());
                if (!existingValueIds.isEmpty()) {
                    specValueService.deleteAllSpecValue(existingValueIds);
                }
                specGroupRepository.deleteAllById(existingGroupIds);
            }
            return new ArrayList<>();
        }

        // 2. 使用 getSpecGroupsByDishId 方法获取当前数据库中的 SpecGroup 组
        List<SpecGroup> oldSpecGroups = getSpecGroupsByDishId(dishId);

        // 将旧规格组转换为 Map，方便查找
        Map<Long, SpecGroup> oldSpecGroupMap = oldSpecGroups.stream()
                .collect(Collectors.toMap(SpecGroup::getId, group -> group));

        // 3. 对比新旧数据，进行增删改操作
        List<SpecGroup> updatedGroups = new ArrayList<>();
        List<SpecGroup> groupsToSave = new ArrayList<>();
        List<Long> oldGroupIds = oldSpecGroups.stream()
                .map(SpecGroup::getId)
                .toList();
        List<Long> newGroupIds = newSpecGroups.stream()
                .map(SpecGroup::getId)
                .filter(Objects::nonNull)
                .toList();

        // 找出需要删除的规格组ID
        List<Long> groupIdsToDelete = oldGroupIds.stream()
                .filter(id -> !newGroupIds.contains(id))
                .collect(Collectors.toList());

        for (SpecGroup newGroup : newSpecGroups) {
            newGroup.setDishId(dishId);
            
            if (newGroup.getId() != null && oldSpecGroupMap.containsKey(newGroup.getId())) {
                // 更新现有规格组
                SpecGroup oldGroup = oldSpecGroupMap.get(newGroup.getId());
                // 更新名称和排序
                oldGroup.setName(newGroup.getName());
                oldGroup.setSort(newGroup.getSort());
                
                // 处理规格值
                updateSpecValues(oldGroup, newGroup.getValues());
                
                groupsToSave.add(oldGroup);
                updatedGroups.add(oldGroup);
            } else {
                // 创建新规格组
                newGroup.setId(null); // 确保是新增
                SpecGroup savedGroup = saveSpecGroup(newGroup);
                
                // 处理规格值
                List<SpecValue> newValues = newGroup.getValues();
                if (newValues != null && !newValues.isEmpty()) {
                    for (SpecValue value : newValues) {
                        value.setGroupId(savedGroup.getId());
                    }
                    specValueService.saveAllSpecValue(newValues);
                    savedGroup.setValues(newValues);
                }
                
                updatedGroups.add(savedGroup);
            }
        }

        // 删除需要删除的规格组
        if (!groupIdsToDelete.isEmpty()) {
            specGroupRepository.deleteAllById(groupIdsToDelete);
        }

        // 4. 批量更新并保存数据
        if (!groupsToSave.isEmpty()) {
            saveALlGroups(groupsToSave);
        }

        // 5. 返回新的 SpecGroup 组数据
        return updatedGroups;
    }

    /**
     * 更新规格值
     * */
    private void updateSpecValues(SpecGroup group, List<SpecValue> newValues) {
        List<SpecValue> oldValues = group.getValues();
        if (oldValues == null) {
            oldValues = new ArrayList<>();
        }
        if (newValues == null) {
            newValues = new ArrayList<>();
        }

        // 将旧规格值转换为 Map
        Map<Long, SpecValue> oldValueMap = oldValues.stream()
                .collect(Collectors.toMap(SpecValue::getId, value -> value));

        List<SpecValue> valuesToSave = new ArrayList<>();
        List<Long> oldValueIds = oldValues.stream()
                .map(SpecValue::getId)
                .toList();
        List<Long> newValueIds = newValues.stream()
                .map(SpecValue::getId)
                .filter(Objects::nonNull)
                .toList();

        // 找出需要删除的规格值ID
        List<Long> valueIdsToDelete = oldValueIds.stream()
                .filter(id -> !newValueIds.contains(id))
                .collect(Collectors.toList());

        for (SpecValue newValue : newValues) {
            newValue.setGroupId(group.getId());
            
            if (newValue.getId() != null && oldValueMap.containsKey(newValue.getId())) {
                // 更新现有规格值
                SpecValue oldValue = oldValueMap.get(newValue.getId());
                oldValue.setName(newValue.getName());
                oldValue.setSort(newValue.getSort());
                valuesToSave.add(oldValue);
            } else {
                // 创建新规格值
                newValue.setId(null);
                valuesToSave.add(newValue);
            }
        }

        // 保存规格值
        if (!valuesToSave.isEmpty()) {
            specValueService.saveAllSpecValue(valuesToSave);
        }

        // 删除需要删除的规格值
        if (!valueIdsToDelete.isEmpty()) {
            specValueService.deleteAllSpecValue(valueIdsToDelete);
        }

        // 更新组中的规格值列表
        group.setValues(newValues);
    }


    /**
     * 获取当前菜品所有规格，构建前端选择器
     * */ 
    public List<SpecGroup> getSpecGroupsByDishId(Long dishId) {
        // 1. 查询所有规格组
        List<SpecGroup> specGroups = specGroupRepository.findByDishId(dishId);
        if (specGroups.isEmpty()) {
            return new ArrayList<>();
        }

        // 2. 提取所有规格组ID
        List<Long> specGroupIds = specGroups.stream()
                .map(SpecGroup::getId)
                .collect(Collectors.toList());

        // 3. 批量查询出所有规格值 (返回的是 Iterable)
        Iterable<SpecValue> specValuesIterable = specValueService.findSpecValueByGroupIds(specGroupIds);

        // 这样后续遍历时，直接通过 Map.get() 获取，无需反复过滤遍历
        Map<Long, List<SpecValue>> specValueMap = StreamSupport.stream(specValuesIterable.spliterator(), false)
                .collect(Collectors.groupingBy(SpecValue::getGroupId));

        // 5. 遍历规格组，直接从 Map 中取出对应的规格值列表进行赋值
        specGroups.forEach(group -> {
            // 如果该组没有对应的规格值，则返回一个空列表，避免空指针
            List<SpecValue> values = specValueMap.getOrDefault(group.getId(), new ArrayList<>());
            group.setValues(values);
        });

        return specGroups;
    }
}
