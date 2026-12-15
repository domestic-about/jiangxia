package org.dromara.lqg.auth.group.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.lqg.auth.group.domain.SourceUnit;
import org.dromara.lqg.auth.group.domain.vo.SourceUnitVo;

/**
 * 来源单位表 t_lqg_source_unit 数据层（列定义权威：doc/authority/field-ssot.yaml）。
 *
 * @author AUTH-GROUP-001
 */
public interface SourceUnitMapper extends BaseMapperPlus<SourceUnit, SourceUnitVo> {

    /** 读取档案已经引用的单位，包含软删除的行。 */
    @Select("SELECT id, unit_name FROM t_lqg_source_unit WHERE id = #{unitId}")
    SourceUnit selectHistoricalById(@Param("unitId") Long unitId);
}
