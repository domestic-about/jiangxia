package org.dromara.lqg.auth.group.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.lqg.auth.group.domain.UnitGroup;
import org.dromara.lqg.auth.group.domain.vo.UnitGroupVo;

/**
 * 组别表 t_lqg_unit_group 数据层（列定义权威：doc/authority/field-ssot.yaml）。
 *
 * @author AUTH-GROUP-001
 */
public interface UnitGroupMapper extends BaseMapperPlus<UnitGroup, UnitGroupVo> {

    /** 读取档案已经记载的组别，包含软删除的行。 */
    @Select("SELECT id, unit_id, group_name FROM t_lqg_unit_group WHERE id = #{groupId}")
    UnitGroup selectHistoricalById(@Param("groupId") Long groupId);
}
