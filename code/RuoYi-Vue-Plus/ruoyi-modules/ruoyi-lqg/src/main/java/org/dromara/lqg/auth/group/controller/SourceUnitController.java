package org.dromara.lqg.auth.group.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.lqg.auth.group.domain.bo.SourceUnitBo;
import org.dromara.lqg.auth.group.domain.bo.StatusBo;
import org.dromara.lqg.auth.group.domain.vo.SourceUnitVo;
import org.dromara.lqg.auth.group.service.SourceUnitService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 来源单位维护（doc/api-contract.md 的 {@code GET/POST/PUT/DELETE /lqg/auth/unit}，UI:admin.auth.unit 左栏）。
 *
 * <pre>
 * GET  /lqg/auth/unit             列表（含停用项 —— 工作台要能重新启用）
 * POST /lqg/auth/unit             新增
 * PUT  /lqg/auth/unit/{id}        改名 / 改备注
 * PUT  /lqg/auth/unit/{id}/status 启用 / 停用
 * DELETE /lqg/auth/unit/{id}      删除已停用单位
 * </pre>
 *
 * @author AUTH-GROUP-001
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/lqg/auth/unit")
public class SourceUnitController {

    private final SourceUnitService sourceUnitService;

    /**
     * 单位列表（带组别数）。
     */
    @SaCheckPermission("lqg:auth:unit:list")
    @GetMapping
    public R<List<SourceUnitVo>> list() {
        return R.ok(sourceUnitService.list());
    }

    /**
     * 新增单位。
     */
    @SaCheckPermission("lqg:auth:unit:add")
    @PostMapping
    public R<Long> add(@Valid @RequestBody SourceUnitBo bo) {
        return R.ok(sourceUnitService.create(bo));
    }

    /**
     * 改名 / 改备注。
     */
    @SaCheckPermission("lqg:auth:unit:edit")
    @PutMapping("/{unitId}")
    public R<Void> edit(@PathVariable Long unitId, @Valid @RequestBody SourceUnitBo bo) {
        sourceUnitService.update(unitId, bo);
        return R.ok();
    }

    /**
     * 启用 / 停用（不物理删）。已绑定的人不受影响。
     */
    @SaCheckPermission("lqg:auth:unit:toggle")
    @PutMapping("/{unitId}/status")
    public R<Void> toggleStatus(@PathVariable Long unitId, @Valid @RequestBody StatusBo bo) {
        sourceUnitService.toggleStatus(unitId, bo.getStatus());
        return R.ok();
    }

    @SaCheckPermission("lqg:auth:unit:remove")
    @Log(title = "来源单位删除", businessType = BusinessType.DELETE)
    @DeleteMapping("/{unitId}")
    public R<Void> remove(@PathVariable Long unitId) {
        sourceUnitService.removeDisabled(unitId);
        return R.ok();
    }

}
