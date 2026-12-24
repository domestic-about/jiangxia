package org.dromara.lqg.embed.service;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.lqg.auth.staff.directory.StaffDirectoryStub;
import org.dromara.lqg.embed.domain.Embed;
import org.dromara.lqg.embed.domain.bo.EmbedSubmitBo;
import org.dromara.lqg.embed.mapper.EmbedMapper;
import org.dromara.lqg.sample.domain.bo.PatchBody;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 石蜡包埋内部修改 / 补填的<b>补丁语义</b>（FIX V33）：键没出现 = 不动；键出现、值为空 = 清空；清必填项 = 400。
 *
 * <p>病灶：{@code EmbedService.update} 以前一律「null = 不动」—— 工作台抽屉里清掉填错的切片时间点保存，
 * 请求体里是 {@code "sectionTime": null}，提示「已保存」而库里还在（切片染色提示一直显示「已切片」）。
 * 与 {@code updateById} 忽略 null 是同一类「清不掉」（台账 #28）。
 *
 * @author FIX-V33
 */
class EmbedPatchSemanticsTest {

    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();
    private static final long ID = 9000002001L;

    @BeforeAll
    static void initLambdaCache() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Embed.class);
    }

    @Test
    @DisplayName("① ★ 带了 null / 空串 = 清空（切片时间、包埋人）；没带的工序时间一个都不碰")
    void explicitNullClears() throws Exception {
        Fake fake = new Fake();
        fake.service().update(parse("{\"id\":9000002001,\"sectionTime\":null,\"embedBy\":\"\"}"));
        Map<String, Object> set = setValues(fake.updates.get(0));
        assertTrue(set.containsKey("section_time") && set.get("section_time") == null, "★ 切片时间必须真的清掉：" + set);
        assertTrue(set.containsKey("embed_by") && set.get("embed_by") == null, set.toString());
        for (String untouched : List.of("dehydrate_time", "paraffin_embed_time", "agarose_embed_time", "sample_type",
            "stain_types", "paraffin_block_no", "sample_id", "remark")) {
            assertFalse(set.containsKey(untouched), "没带的键不许写：" + untouched + " ∈ " + set.keySet());
        }
    }

    @Test
    @DisplayName("② 补填：只带做完的那一步 → 只写那一列（accept 的请求体就是这种形状）")
    void partialFillOnlyTouchesWhatWasSent() throws Exception {
        Fake fake = new Fake();
        fake.service().update(parse("{\"id\":9000002001,\"dehydrateTime\":\"2026-09-16\"}"));
        Map<String, Object> set = setValues(fake.updates.get(0));
        assertEquals(LocalDate.of(2026, 9, 16), set.get("dehydrate_time"));
        assertFalse(set.containsKey("section_time"));
        assertFalse(set.containsKey("embed_by"));
    }

    @Test
    @DisplayName("③ 清空唯一的样本引用 → 400，不写库")
    void clearingRequiredIs400() {
        Fake fake = new Fake();
        ServiceException sample = assertThrows(ServiceException.class,
            () -> fake.service().update(parse("{\"id\":9000002001,\"sampleId\":null}")));
        assertEquals(Integer.valueOf(400), sample.getCode());
        assertEquals(0, fake.updates.size(), "被拒之后一条 UPDATE 都没有");
    }

    @Test
    @DisplayName("内部录入可把关联样本换成手填编号，两个字段在同一次更新内切换")
    void manualReferenceReplacesLinkedSample() throws Exception {
        Fake fake = new Fake();
        fake.service().update(parse("""
            {"id":9000002001,"sampleId":null,"manualSampleNo":"  hli37  "}
            """));
        Map<String, Object> set = setValues(fake.updates.get(0));
        assertEquals("hli37", set.get("manual_sample_no"));
        assertTrue(set.containsKey("sample_id") && set.get("sample_id") == null);
    }

    @Test
    @DisplayName("外部提交仍须关联样本，关联和手填同时提交也拒绝")
    void invalidReferencesDoNotWrite() {
        Fake fake = new Fake();
        assertThrows(ServiceException.class, () -> fake.service().update(parse("""
            {"id":9000002001,"manualSampleNo":"hli37"}
            """)));
        fake.source = "external";
        assertThrows(ServiceException.class, () -> fake.service().update(parse("""
            {"id":9000002001,"sampleId":null,"manualSampleNo":"hli37"}
            """)));
        assertTrue(fake.updates.isEmpty());
    }

    @Test
    void createStoresNullForOmittedOrEmptyBlockNo() throws Exception {
        Fake fake = new Fake();
        List<EmbedSubmitBo> bodies = new ArrayList<>();
        for (String json : List.of("""
            {"manualSampleNo":"QA-1"}
            """, """
            {"manualSampleNo":"QA-2","paraffinBlockNo":null}
            """, """
            {"manualSampleNo":"QA-3","paraffinBlockNo":""}
            """, """
            {"manualSampleNo":"QA-4","paraffinBlockNo":"  "}
            """)) {
            bodies.add(parse(json).value());
        }
        EmbedService service = fake.service();
        withLoggedInActor(() -> bodies.forEach(service::create));

        assertEquals(4, fake.inserts.size());
        for (Embed row : fake.inserts) {
            assertEquals("valid", row.getVerifyStatus());
            assertNull(row.getParaffinBlockNo());
        }
        assertTrue(fake.blockNoQueries.isEmpty());
    }

    @Test
    void patchClearsBlockNoOnlyWhenPresent() throws Exception {
        Fake fake = new Fake();
        EmbedService service = fake.service();
        service.update(parse("""
            {"id":9000002001,"remark":"只改备注"}
            """));
        assertFalse(setValues(fake.updates.get(0)).containsKey("paraffin_block_no"));

        for (String empty : List.of("null", "\"\"", "\"  \"")) {
            service.update(parse("{\"id\":9000002001,\"paraffinBlockNo\":" + empty + "}"));
            Map<String, Object> set = setValues(fake.updates.get(fake.updates.size() - 1));
            assertTrue(set.containsKey("paraffin_block_no"));
            assertNull(set.get("paraffin_block_no"));
        }
        assertTrue(fake.blockNoQueries.isEmpty());
    }

    @Test
    void createAndPatchTrimBlockNoAndAcceptSixtyFourCodePoints() throws Exception {
        Fake fake = new Fake();
        EmbedService service = fake.service();
        String max = "🧫".repeat(64);
        EmbedSubmitBo bo = parse("""
            {"manualSampleNo":"QA-1"}
            """).value();
        bo.setParaffinBlockNo(" " + max + " ");
        withLoggedInActor(() -> service.create(bo));
        service.update(parse("{\"id\":9000002001,\"paraffinBlockNo\":\" " + max + " \"}"));

        assertEquals(max, fake.inserts.get(0).getParaffinBlockNo());
        assertEquals(max, setValues(fake.updates.get(0)).get("paraffin_block_no"));
        assertEquals(2, fake.blockNoQueries.size());
        var createQuery = fake.blockNoQueries.get(0);
        assertEquals("(paraffin_block_no = ?)", createQuery.getTargetSql());
        assertTrue(createQuery.getParamNameValuePairs().containsValue(max));
        var patchQuery = fake.blockNoQueries.get(1);
        assertEquals("(paraffin_block_no = ? AND id <> ?)", patchQuery.getTargetSql());
        assertTrue(patchQuery.getParamNameValuePairs().containsValue(max));
        assertTrue(patchQuery.getParamNameValuePairs().containsValue(ID));
    }

    @Test
    void createAndPatchRejectDuplicateOrOversizeBlockNoWithoutWriting() throws Exception {
        Fake fake = new Fake();
        fake.blockNoTaken = true;
        EmbedService service = fake.service();
        for (String blockNo : List.of(" TAKEN ", "🧫".repeat(65))) {
            String message = blockNo.contains("TAKEN") ? "石蜡块编号「TAKEN」已存在，请换一个" : "石蜡块编号不能超过 64 字";
            EmbedSubmitBo bo = parse("""
                {"manualSampleNo":"QA-1"}
                """).value();
            bo.setParaffinBlockNo(blockNo);
            ServiceException create = assertThrows(ServiceException.class, () -> service.create(bo));
            ServiceException update = assertThrows(ServiceException.class, () -> service.update(
                parse("{\"id\":9000002001,\"paraffinBlockNo\":\"" + blockNo + "\"}")));
            assertEquals(400, create.getCode());
            assertEquals(400, update.getCode());
            assertEquals(message, create.getMessage());
            assertEquals(message, update.getMessage());
        }
        assertEquals(2, fake.blockNoQueries.size(), "超长编号应在查重前拒绝");
        assertTrue(fake.inserts.isEmpty());
        assertTrue(fake.updates.isEmpty());
    }

    @Test
    void speciesPatchTrimsCountsCodePointsAndClearsOnlyWhenPresent() throws Exception {
        Fake fake = new Fake();
        String max = "🐁".repeat(50);
        fake.service().update(parse("{\"id\":9000002001,\"species\":\" " + max + " \"}"));
        assertEquals(max, setValues(fake.updates.get(0)).get("species"));

        fake.service().update(parse("{\"id\":9000002001,\"remark\":\"改备注\"}"));
        assertFalse(setValues(fake.updates.get(1)).containsKey("species"));

        for (String empty : List.of("null", "\"  \"")) {
            fake.service().update(parse("{\"id\":9000002001,\"species\":" + empty + "}"));
            Map<String, Object> set = setValues(fake.updates.get(fake.updates.size() - 1));
            assertTrue(set.containsKey("species") && set.get("species") == null);
        }
        ServiceException invalid = assertThrows(ServiceException.class, () -> fake.service().update(
            parse("{\"id\":9000002001,\"species\":\"" + max + "🐁\",\"remark\":\"不应保存\"}")));
        assertEquals(400, invalid.getCode());
        assertTrue(invalid.getMessage().contains("种属不能超过 50 字"));
        assertEquals(4, fake.updates.size());
    }

    @Test
    void createRejectsOversizeSpeciesBeforeWriting() throws Exception {
        Fake fake = new Fake();
        EmbedSubmitBo bo = parse("""
            {"manualSampleNo":"QA-1","paraffinBlockNo":"BLOCK-1"}
            """).value();
        bo.setSpecies("🐁".repeat(51));
        ServiceException invalid = assertThrows(ServiceException.class, () -> fake.service().create(bo));
        assertEquals(400, invalid.getCode());
        assertTrue(invalid.getMessage().contains("种属不能超过 50 字"));
    }

    @Test
    void createStoresNormalizedSpeciesOrNull() throws Exception {
        Fake fake = new Fake();
        EmbedSubmitBo bo = parse("""
            {"manualSampleNo":"QA-1","paraffinBlockNo":"BLOCK-1","species":" 鸡 "}
            """).value();
        withLoggedInActor(() -> {
            fake.service().create(bo);
            bo.setSpecies("  ");
            fake.service().create(bo);
        });
        assertEquals("鸡", fake.inserts.get(0).getSpecies());
        assertNull(fake.inserts.get(1).getSpecies());
    }

    private static void withLoggedInActor(Runnable action) {
        LoginUser actor = new LoginUser();
        actor.setUserId(1L);
        SaSession session = new SaSession("embed-test").set(LoginHelper.LOGIN_USER_KEY, actor);
        StpLogic previous = StpUtil.getStpLogic();
        try {
            StpUtil.setStpLogic(new StpLogic(previous.getLoginType()) {
                @Override
                public SaSession getTokenSession() {
                    return session;
                }
            });
            action.run();
        } finally {
            StpUtil.setStpLogic(previous);
        }
    }

    private static PatchBody<EmbedSubmitBo> parse(String json) throws Exception {
        return PatchBody.parse(MAPPER, MAPPER.readTree(json), EmbedSubmitBo.class);
    }

    private static Map<String, Object> setValues(LambdaUpdateWrapper<?> w) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (String part : w.getSqlSet().split(",")) {
            int eq = part.indexOf('=');
            String expr = part.substring(eq + 1).trim();
            out.put(part.substring(0, eq).trim(),
                w.getParamNameValuePairs().get(expr.substring(expr.lastIndexOf('.') + 1, expr.length() - 1)));
        }
        return out;
    }

    private static final class Fake {

        final List<LambdaUpdateWrapper<?>> updates = new ArrayList<>();
        final List<Embed> inserts = new ArrayList<>();
        final List<LambdaQueryWrapper<?>> blockNoQueries = new ArrayList<>();
        boolean blockNoTaken;
        String source = "internal";

        EmbedService service() {
            EmbedMapper embedMapper = (EmbedMapper) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{EmbedMapper.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "selectById" -> {
                        Embed e = new Embed();
                        e.setId(ID);
                        e.setSampleId(9000001001L);
                        e.setSubmitSource(source);
                        e.setVerifyStatus("valid");
                        e.setParaffinBlockNo("T-E01-1");
                        e.setSectionTime(LocalDate.of(2026, 9, 1));
                        yield e;
                    }
                    case "selectCount" -> {
                        blockNoQueries.add((LambdaQueryWrapper<?>) args[0]);
                        yield blockNoTaken ? 1L : 0L;
                    }
                    case "insert" -> {
                        Embed inserted = (Embed) args[0];
                        inserted.setId(ID + inserts.size());
                        inserts.add(inserted);
                        yield 1;
                    }
                    case "update" -> {
                        updates.add((LambdaUpdateWrapper<?>) args[1]);
                        yield 1;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
            EmbedDictService dictionary = new EmbedDictService(null) {
                @Override
                public List<String> stainValues() {
                    return List.of();
                }
            };
            return new EmbedService(embedMapper, null, null, new EmbedBlockNoGuard(embedMapper),
                new EmbedFillWriter(null, dictionary, StaffDirectoryStub.empty()));
        }
    }

}
