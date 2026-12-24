package org.dromara.lqg.embed.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.lqg.embed.domain.Embed;
import org.dromara.lqg.embed.mapper.EmbedMapper;
import org.springframework.stereotype.Service;

/**
 * 石蜡块编号的规范化、长度与唯一性（FIELD:t_lqg_embed.paraffin_block_no 的 {@code uk_embed_block_no}）。
 *
 * <p>内部新增、内部修改和核验判有效共用本类：编号选填，非空时最多 64 字且全库唯一。
 *
 * <p>★ 查重走 mapper（{@code @TableLogic} 只查 {@code del_flag='0'}）：<b>软删后可重用</b>同一个编号，
 * 部分唯一索引 {@code uk_embed_block_no WHERE del_flag='0'} 兜底。给用户的错误必须是人话
 * （「石蜡块编号「X」已存在，请换一个」），别把 PG 的 {@code duplicate key} 直接抛出去。
 *
 * <p>★ <b>不看状态</b>：pending 的记录占住一个编号（若哪天有历史数据如此）也算占用 ——
 * 「全库唯一」是编号这一列的字面口径，不按核验状态分化。
 *
 * @author EMBED-MODEL-001
 */
@Service
@RequiredArgsConstructor
public class EmbedBlockNoGuard {

    private static final int MAX_LENGTH = 64;

    private final EmbedMapper embedMapper;

    /**
     * 去首尾空白；空白转为 {@code null}，非空值按 Unicode 码点计数。
     */
    public static String normalized(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        String value = raw.trim();
        if (value.codePointCount(0, value.length()) > MAX_LENGTH) {
            throw new ServiceException("石蜡块编号不能超过 64 字", 400);
        }
        return value;
    }

    /**
     * 这个编号能不能用（全库唯一，排除自己那条）。
     *
     * @param blockNo   已规范化的编号（空白或 {@code null} 时直接返回）
     * @param excludeId 修改 / 核验时排除自己的 id（新增传 {@code null}）
     * @throws ServiceException 已被别的记录占用
     */
    public void requireUnique(String blockNo, Long excludeId) {
        if (StringUtils.isBlank(blockNo)) {
            return;
        }
        LambdaQueryWrapper<Embed> wrapper = new LambdaQueryWrapper<Embed>()
            .eq(Embed::getParaffinBlockNo, blockNo)
            .ne(excludeId != null, Embed::getId, excludeId);
        boolean taken = DataPermissionHelper.ignore(() -> embedMapper.selectCount(wrapper) > 0);
        if (taken) {
            throw new ServiceException("石蜡块编号「" + blockNo + "」已存在，请换一个", 400);
        }
    }

}
