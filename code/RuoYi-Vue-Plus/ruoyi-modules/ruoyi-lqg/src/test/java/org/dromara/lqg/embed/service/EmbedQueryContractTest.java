package org.dromara.lqg.embed.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.lqg.embed.domain.Embed;
import org.dromara.lqg.embed.domain.bo.EmbedQueryBo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 列表 wrapper 的契约测试（EMBED-MODEL-001）。
 *
 * <p>钉三件事，全部拿 {@link EmbedQueryService#buildWrapper} <b>真生成的 SQL 片段</b>断言
 * （{@code getTargetSql()} = WHERE 段、{@code #{}} 已换成 {@code ?}；{@code getSqlSegment()} 另含
 * {@code last()} 里的 {@code ORDER BY}）：
 * <ol>
 *   <li><b>按染色筛选不是 {@code LIKE '%HE%'}</b>（accept 3 最后一段 / ticket §2 第 8 条）：
 *       {@code OTHER} 这个值里含 {@code HE} 三个字母（O-T-<b>HE</b>-R），
 *       {@code %HE%} 会把「其他（Masson）」也筛出来。本实现用「两侧补逗号再整体 LIKE」，
 *       参数里是 {@code ,IHC,}、SQL 里没有 {@code %} 通配；</li>
 *   <li><b>{@code mine} 那一组 OR 必须被括号包住</b>并与其它条件相与
 *       —— 顶层裸 {@code .or()} 会让 SQL 退化成 {@code (A AND B) OR C}（D2 的 S1 #105 形态，
 *       全仓已扫过一遍，新写的查询别引入同类形态）；</li>
 *   <li><b>排序两档</b>：不带 {@code sort} = 待核验置顶；带 {@code sort=recent} =
 *       {@code COALESCE(update_time, create_time)} 倒序（EMBED-MP-001 的历史编辑记录）。</li>
 * </ol>
 *
 * <p>★ <b>一个必须知道的 MP 行为</b>：{@code apply(sql, args)} 的实参是<b>惰性</b>登记的
 * —— 不先渲染一次 SQL（{@code getTargetSql()} / {@code getSqlSegment()}），
 * {@code getParamNameValuePairs()} 会是空 map。本类的断言因此一律先渲染再取参数
 * （初稿就踩了：第二个 wrapper 里 {@code containsValue(",HE,")} 假红）。
 *
 * @author EMBED-MODEL-001
 */
class EmbedQueryContractTest {

    @BeforeAll
    static void initLambdaCache() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Embed.class);
    }

    @Test
    @DisplayName("收样类别从本条记录回读，不从关联样本推断；列表、详情和导出共用装配")
    void receiptKindSurvivesReadAssembly() throws Exception {
        var resolver = new org.dromara.lqg.sample.service.SampleNameResolver(null);
        var service = new EmbedQueryService(null, null, null, resolver);
        var method = EmbedQueryService.class.getDeclaredMethod("toVo", Embed.class,
            org.dromara.lqg.sample.domain.Sample.class, java.util.List.class, Long.class);
        method.setAccessible(true);
        var sample = new org.dromara.lqg.sample.domain.Sample();
        sample.setSampleKind("organoid");
        var row = new Embed();
        row.setReceiptKind("tissue");
        row.setTissueReceiveTime(java.time.LocalDate.of(2026, 11, 17));
        var result = (org.dromara.lqg.embed.domain.vo.EmbedVo)
            method.invoke(service, row, sample, java.util.List.of(), null);
        assertEquals("tissue", result.getReceiptKind());
        assertEquals(row.getTissueReceiveTime(), result.getTissueReceiveTime());
        row.setReceiptKind("organoid");
        result = (org.dromara.lqg.embed.domain.vo.EmbedVo)
            method.invoke(service, row, sample, java.util.List.of(), null);
        assertEquals("organoid", result.getReceiptKind());
        row.setReceiptKind(null);
        result = (org.dromara.lqg.embed.domain.vo.EmbedVo)
            method.invoke(service, row, sample, java.util.List.of(), null);
        assertNull(result.getReceiptKind());
    }

    @Test
    void assemblesEffectiveSpeciesFromRecordThenSample() throws Exception {
        var service = new EmbedQueryService(null, null, null,
            new org.dromara.lqg.sample.service.SampleNameResolver(null));
        var method = EmbedQueryService.class.getDeclaredMethod("toVo", Embed.class,
            org.dromara.lqg.sample.domain.Sample.class, java.util.List.class, Long.class);
        method.setAccessible(true);
        var sample = new org.dromara.lqg.sample.domain.Sample();
        sample.setSpecies(" 人 ");
        var row = new Embed();
        row.setSpecies(" 鸡 ");
        var edited = (org.dromara.lqg.embed.domain.vo.EmbedVo)
            method.invoke(service, row, sample, java.util.List.of(), null);
        assertEquals("鸡", edited.getSpecies());
        assertEquals("鸡", edited.getRecordedSpecies());
        assertEquals("人", edited.getSampleSpecies());

        for (String cleared : new String[]{null, "  "}) {
            row.setSpecies(cleared);
            var inherited = (org.dromara.lqg.embed.domain.vo.EmbedVo)
                method.invoke(service, row, sample, java.util.List.of(), null);
            assertEquals("人", inherited.getSpecies());
            assertNull(inherited.getRecordedSpecies());
        }
        var unlinked = (org.dromara.lqg.embed.domain.vo.EmbedVo)
            method.invoke(service, row, null, java.util.List.of(), null);
        assertNull(unlinked.getSpecies());
        assertNull(unlinked.getSampleSpecies());
    }

    private static EmbedQueryBo query() {
        return new EmbedQueryBo();
    }

    @Test
    @DisplayName("① 染色筛选 = 数组包含：SQL 里没有 % 通配，参数是 ,IHC, / ,HE,（不是 %IHC%）")
    void stainFilterMatchesWholeElement() {
        EmbedQueryBo q = query();
        q.setStain("IHC");
        LambdaQueryWrapper<Embed> wrapper = EmbedQueryService.buildWrapper(q, null, null);
        String sql = wrapper.getTargetSql();
        assertTrue(sql.contains("(',' || stain_types || ',') LIKE"),
            "按染色筛选必须补逗号做整元素匹配：" + sql);
        assertFalse(sql.contains("%HE%"), "绝不能出现子串通配的写法：" + sql);
        // ★ 整串必须是 '%,IHC,%'：只写 ',IHC,' 会变成「整串恰好等于 ,IHC,」→ 一行都查不到
        //   （本票第一版就是这样，accept 3 最后一段实测 0 行。参数少一个 % 也是错）
        assertTrue(wrapper.getParamNameValuePairs().containsValue("%,IHC,%"),
            "参数应是两侧带逗号、外层带通配的整元素模式：" + wrapper.getParamNameValuePairs());

        // 反证：查 HE 时的参数是 '%,HE,%'；「其他（Masson）」那条（OTHER）不会命中这个判据
        // （O-T-HE-R 只在 %HE% 下命中 —— 这正是 accept 3 最后一段点名的形态）
        EmbedQueryBo he = query();
        he.setStain("HE");
        LambdaQueryWrapper<Embed> heWrapper = EmbedQueryService.buildWrapper(he, null, null);
        heWrapper.getTargetSql();
        assertTrue(heWrapper.getParamNameValuePairs().containsValue("%,HE,%"),
            heWrapper.getParamNameValuePairs().toString());
        assertFalse(heWrapper.getParamNameValuePairs().containsValue("%HE%"));
        assertFalse(heWrapper.getParamNameValuePairs().containsValue(",HE,"));
    }

    @Test
    @DisplayName("② mine=true 的 OR 包成一组（AND (create_by = ? OR update_by = ?)）；与 sort 无关（FIX #191）")
    void mineOrIsGrouped() {
        EmbedQueryBo q = query();
        q.setSort("recent");
        q.setMine(true);
        q.setVerifyStatus("valid");
        LambdaQueryWrapper<Embed> wrapper = EmbedQueryService.buildWrapper(q, null, 9000000101L);
        assertTrue(wrapper.getTargetSql().contains("AND (create_by = ? OR update_by = ?)"),
            "一组 OR 必须被括号包住、并与前面的条件相与（顶层裸 OR 会退化成 (A AND B) OR C）："
                + wrapper.getTargetSql());

        // FIX #191：不带 sort=recent（内部管理表格页）时 mine=true 同样收窄 —— 以前被静默忽略、返回全表；
        //   契约第 63 行只说「开关打开时才带」，与冻存那边同一口径。排序仍是「待核验置顶」。
        EmbedQueryBo noSort = query();
        noSort.setMine(true);
        noSort.setVerifyStatus("valid");
        LambdaQueryWrapper<Embed> noSortWrapper = EmbedQueryService.buildWrapper(noSort, null, 9000000101L);
        assertTrue(noSortWrapper.getTargetSql().contains("AND (create_by = ? OR update_by = ?)"),
            "★ 不带 sort=recent 时 mine=true 也必须收窄（不能静默忽略）：" + noSortWrapper.getTargetSql());
        assertTrue(noSortWrapper.getSqlSegment().contains("ORDER BY (verify_status = 'pending') DESC"),
            "不带 sort 仍是待核验置顶：" + noSortWrapper.getSqlSegment());
        EmbedQueryBo mineOff = query();
        assertFalse(EmbedQueryService.buildWrapper(mineOff, null, 9000000101L).getTargetSql().contains("create_by"),
            "不带 mine = 中心全部（默认不是本人）");

        // 取不到登录人时不造「我」：条件不出现（也不报错）
        EmbedQueryBo noMe = query();
        noMe.setSort("recent");
        noMe.setMine(true);
        assertFalse(EmbedQueryService.buildWrapper(noMe, null, null).getTargetSql().contains("create_by"));
    }

    @Test
    @DisplayName("③ 排序两档：默认待核验置顶；sort=recent 按 COALESCE 倒序")
    void orderByTwoModes() {
        LambdaQueryWrapper<Embed> plain = EmbedQueryService.buildWrapper(query(), null, null);
        assertTrue(plain.getSqlSegment().contains(
            "ORDER BY (verify_status = 'pending') DESC, create_time DESC, id DESC"),
            "默认必须待核验置顶：" + plain.getSqlSegment());

        EmbedQueryBo recent = query();
        recent.setSort("recent");
        LambdaQueryWrapper<Embed> recentWrapper = EmbedQueryService.buildWrapper(recent, null, null);
        assertTrue(recentWrapper.getSqlSegment().contains("ORDER BY COALESCE(update_time, create_time) DESC, id DESC"),
            "sort=recent 必须按最后修改（没有则创建）倒序：" + recentWrapper.getSqlSegment());
        assertFalse(recentWrapper.getSqlSegment().contains("verify_status = 'pending'"),
            "sort=recent 只管排序，不再叠待核验置顶");
    }

    @Test
    @DisplayName("④ 等值 / 区间筛选都进 WHERE 且都是 AND（WHERE 段里没有裸 OR）")
    void filtersAreAnded() {
        EmbedQueryBo q = query();
        q.setSampleId(9000001001L);
        q.setVerifyStatus("valid");
        q.setSubmitSource("internal");
        q.setParaffinBlockNo("T-E01");
        q.setSectionTimeBegin(java.time.LocalDate.of(2026, 9, 1));
        q.setSectionTimeEnd(java.time.LocalDate.of(2026, 9, 30));
        LambdaQueryWrapper<Embed> wrapper = EmbedQueryService.buildWrapper(q, null, null);
        // 只看 WHERE 段：getSqlSegment() 里的 "ORDER BY" 本身含 "OR" 三个字母，不能拿来断 OR
        String sql = wrapper.getTargetSql();
        assertTrue(sql.contains("sample_id = ?"), sql);
        assertTrue(sql.contains("verify_status = ?"), sql);
        assertTrue(sql.contains("submit_source = ?"), sql);
        assertTrue(sql.contains("paraffin_block_no LIKE ?"), sql);
        assertTrue(sql.contains("section_time >= ?"), sql);
        assertTrue(sql.contains("section_time <= ?"), sql);
        assertFalse(sql.contains(" OR "), "WHERE 段里不应出现裸 OR：" + sql);
    }

    @Test
    @DisplayName("⑤ 搜索框 keyword：石蜡块编号模糊 OR 样本编号等值，且这一组 OR 被括号包住")
    void keywordOrIsGrouped() {
        EmbedQueryBo q = query();
        q.setKeyword("T-E01");
        q.setVerifyStatus("valid");
        // 搜索命中了内部编号那一半：三个判据合成一组 OR，与 verify_status 相与
        LambdaQueryWrapper<Embed> wrapper = EmbedQueryService.buildWrapper(
            q, null, java.util.List.of(9000001001L), null);
        String sql = wrapper.getTargetSql();
        assertTrue(sql.contains("(paraffin_block_no LIKE ? OR manual_sample_no = ? OR sample_id IN (?)"),
            "★ keyword 的三个判据必须包成一组 OR（顶层裸 OR 会退化成 (A AND B) OR C）：" + sql);
        assertTrue(sql.contains("verify_status = ?"), sql);

        // 反证：内部编号那一半没命中时仍然查手填样本编号和石蜡块编号，不许留一个空的 IN ()
        LambdaQueryWrapper<Embed> blockOnly = EmbedQueryService.buildWrapper(
            q, null, java.util.List.of(), null);
        String blockSql = blockOnly.getTargetSql();
        assertTrue(blockSql.contains("paraffin_block_no LIKE ?"), blockSql);
        assertTrue(blockSql.contains("(paraffin_block_no LIKE ? OR manual_sample_no = ?)"), blockSql);
        assertFalse(blockSql.contains("sample_id IN"), blockSql);

        // 不带 keyword 时一个字都不多（工作台那两个端点行为不变）
        LambdaQueryWrapper<Embed> none = EmbedQueryService.buildWrapper(query(), null, null, null);
        assertFalse(none.getTargetSql().contains("paraffin_block_no"), none.getTargetSql());
    }

    @Test
    @DisplayName("手填样本编号可筛选，回读有效记录时石蜡块编号可为空")
    void manualSampleNumberWithoutLinkedSample() {
        EmbedQueryBo q = query();
        q.setInternalNo("hli37");
        var wrapper = EmbedQueryService.buildWrapper(q, java.util.List.of(), null);
        assertTrue(wrapper.getTargetSql().contains("manual_sample_no = ?"));
        assertFalse(wrapper.getTargetSql().contains("sample_id IN"));

        var service = new EmbedQueryService(null, null, null,
            new org.dromara.lqg.sample.service.SampleNameResolver(null));
        var row = new Embed();
        row.setManualSampleNo("hli37");
        row.setVerifyStatus("valid");
        var vo = service.assemble(java.util.List.of(row)).get(0);
        assertEquals("hli37", vo.getInternalNo());
        assertEquals("hli37", vo.getManualSampleNo());
        assertNull(vo.getSampleId());
        assertEquals("valid", vo.getVerifyStatus());
        assertNull(vo.getParaffinBlockNo());
    }

}
