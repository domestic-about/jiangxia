package org.dromara.lqg.auth.group.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.lqg.auth.group.domain.UnitGroup;
import org.dromara.lqg.auth.group.mapper.UnitGroupMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnitGroupRemovalTest {

    @BeforeAll
    static void initLambdaCache() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), UnitGroup.class);
    }

    @Test
    void deleteTargetsOnlyTheDisabledGroup() {
        UnitGroupMapper mapper = mapper((condition) -> {
            assertTrue(condition.getTargetSql().contains("id = ? AND group_status = ?"));
            assertTrue(condition.getParamNameValuePairs().containsValue(42L));
            assertTrue(condition.getParamNameValuePairs().containsValue("disabled"));
            return 1;
        });
        new UnitGroupService(mapper, null).removeDisabled(42L);
    }

    @Test
    void activeGroupCannotBeDeleted() {
        UnitQueryService query = new UnitQueryService(null, null, null) {
            @Override
            public UnitGroup findGroup(Long id) {
                UnitGroup group = new UnitGroup();
                group.setId(id);
                group.setGroupStatus("active");
                return group;
            }
        };
        UnitGroupService service = new UnitGroupService(mapper(condition -> 0), query);
        assertEquals("请先停用该组别再删除",
            assertThrows(ServiceException.class, () -> service.removeDisabled(42L)).getMessage());
    }

    private static UnitGroupMapper mapper(java.util.function.ToIntFunction<LambdaQueryWrapper<?>> delete) {
        return (UnitGroupMapper) Proxy.newProxyInstance(UnitGroupMapper.class.getClassLoader(),
            new Class<?>[]{UnitGroupMapper.class}, (proxy, method, args) -> {
                if (!"delete".equals(method.getName())) {
                    throw new UnsupportedOperationException(method.getName());
                }
                return delete.applyAsInt((LambdaQueryWrapper<?>) args[0]);
            });
    }
}
