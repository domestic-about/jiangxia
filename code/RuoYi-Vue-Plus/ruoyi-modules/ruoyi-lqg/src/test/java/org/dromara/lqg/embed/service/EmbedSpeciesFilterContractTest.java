package org.dromara.lqg.embed.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.lqg.embed.domain.Embed;
import org.dromara.lqg.embed.domain.bo.EmbedQueryBo;
import org.dromara.lqg.sample.domain.bo.SampleQueryBo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 石蜡包埋列表与导出共用实际种属筛选。 */
class EmbedSpeciesFilterContractTest {

    private static final String EFFECTIVE_SPECIES = "COALESCE(NULLIF(BTRIM(t_lqg_embed.species), ''), "
        + "(SELECT NULLIF(BTRIM(s.species), '') FROM t_lqg_sample s "
        + "WHERE s.id = t_lqg_embed.sample_id AND s.del_flag = '0'))";

    @BeforeAll
    static void initLambdaCache() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Embed.class);
    }

    private static String sqlOf(String species) {
        EmbedQueryBo q = new EmbedQueryBo();
        q.setSpecies(species);
        return EmbedQueryService.buildWrapper(q, null, null).getTargetSql();
    }

    @Test
    @DisplayName("① 种属 = 人：子查询 + 绑定参数，已软删的样本不算")
    void speciesIsASubQueryWithABoundValue() {
        EmbedQueryBo q = new EmbedQueryBo();
        q.setSpecies(" 人 ");
        LambdaQueryWrapper<Embed> wrapper = EmbedQueryService.buildWrapper(q, null, null);
        String sql = wrapper.getTargetSql();
        assertTrue(sql.contains(EFFECTIVE_SPECIES + " = ?"), sql);
        assertFalse(sql.contains("人"), "值不许拼进 SQL：" + sql);
        assertTrue(wrapper.getParamNameValuePairs().containsValue("人"),
            "参数是去了首尾空白的种属：" + wrapper.getParamNameValuePairs());
    }

    @Test
    @DisplayName("② __none__ 查手填和关联样本均无种属的记录")
    void noneMeansSpeciesIsNull() {
        String sql = sqlOf(SampleQueryBo.SPECIES_NONE);
        assertTrue(sql.contains(EFFECTIVE_SPECIES + " IS NULL"), sql);
    }

    @Test
    @DisplayName("③ 不带 / 空白 = 不筛")
    void blankMeansNoFilter() {
        assertFalse(sqlOf(null).contains("species"));
        assertFalse(sqlOf("  ").contains("species"));
    }

}
