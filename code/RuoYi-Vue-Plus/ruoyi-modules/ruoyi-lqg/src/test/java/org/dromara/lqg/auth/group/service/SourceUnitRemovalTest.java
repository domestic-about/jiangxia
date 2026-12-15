package org.dromara.lqg.auth.group.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.lqg.auth.group.domain.SourceUnit;
import org.dromara.lqg.auth.group.mapper.SourceUnitMapper;
import org.dromara.lqg.sample.domain.Sample;
import org.dromara.lqg.sample.guard.SubmitSegmentRules.UnitRef;
import org.dromara.lqg.sample.service.SampleSubmitSegmentWriter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SourceUnitRemovalTest {

    @BeforeAll
    static void initLambdaCache() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), SourceUnit.class);
    }

    @Test
    void removalChecksUnitStatusOnTheDeleteStatement() {
        SourceUnitMapper mapper = mapper((proxy, method, args) -> {
            assertEquals("delete", method.getName());
            LambdaQueryWrapper<?> condition = (LambdaQueryWrapper<?>) args[0];
            assertTrue(condition.getTargetSql().contains("id = ? AND unit_status = ?"));
            assertTrue(condition.getParamNameValuePairs().containsValue(12L));
            assertTrue(condition.getParamNameValuePairs().containsValue("disabled"));
            return 1;
        });
        new SourceUnitService(mapper, null).removeDisabled(12L);
    }

    @Test
    void refusesToDeleteAnActiveUnit() {
        SourceUnitMapper mapper = mapper((proxy, method, args) -> switch (method.getName()) {
            case "delete" -> 0;
            case "selectById" -> unit("活动单位", "active");
            default -> throw new UnsupportedOperationException(method.getName());
        });
        SourceUnitService service = new SourceUnitService(mapper, null);
        assertEquals("请先停用该单位再删除",
            assertThrows(ServiceException.class, () -> service.removeDisabled(12L)).getMessage());
    }

    @Test
    void existingSampleCanKeepItsDeletedUnitWhenEdited() {
        SourceUnitMapper mapper = mapper((proxy, method, args) -> switch (method.getName()) {
            case "selectById" -> null;
            case "selectHistoricalById" -> unit("原来源单位", "disabled");
            default -> throw new UnsupportedOperationException(method.getName());
        });
        SampleSubmitSegmentWriter writer = new SampleSubmitSegmentWriter(null, new UnitQueryService(mapper, null, null));
        Sample sample = new Sample();
        sample.setSourceUnitId(12L);
        sample.setSourceUnitName("原来源单位");
        assertEquals(new UnitRef(12L, "原来源单位"), writer.resolveInternalUnitForUpdate(12L, null, sample));
        assertThrows(ServiceException.class, () -> writer.resolveInternalUnit(12L, null));
    }

    private static SourceUnit unit(String name, String status) {
        SourceUnit unit = new SourceUnit();
        unit.setId(12L);
        unit.setUnitName(name);
        unit.setUnitStatus(status);
        return unit;
    }

    private static SourceUnitMapper mapper(InvocationHandler handler) {
        return (SourceUnitMapper) Proxy.newProxyInstance(SourceUnitMapper.class.getClassLoader(),
            new Class<?>[]{SourceUnitMapper.class}, handler);
    }
}
