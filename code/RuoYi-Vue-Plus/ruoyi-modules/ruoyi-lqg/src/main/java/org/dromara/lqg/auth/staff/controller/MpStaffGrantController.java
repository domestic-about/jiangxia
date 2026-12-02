package org.dromara.lqg.auth.staff.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.lqg.auth.staff.service.StaffGrantService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 小程序内部人员可把已有外部账号设为普通内部人员。 */
@RestController
@Validated
@RequiredArgsConstructor
@SaCheckRole(value = {"lqg_internal", "lqg_admin"}, mode = SaMode.OR)
@RequestMapping("/mp/int/staff-grant")
public class MpStaffGrantController {

    private static final String MOBILE = "^1[3-9][0-9]{9}$";
    private final StaffGrantService staffGrantService;

    @GetMapping("/candidate")
    public R<StaffGrantService.MpGrantCandidate> candidate(
        @RequestParam @Pattern(regexp = MOBILE, message = "手机号格式不正确") String phone) {
        return R.ok(staffGrantService.findMpGrantCandidate(phone));
    }

    @PostMapping
    public R<Void> grant(@Valid @RequestBody GrantRequest request) {
        staffGrantService.grantInternalFromMp(request.userId(), request.phone());
        return R.ok();
    }

    public record GrantRequest(
        @NotNull(message = "请先查询账号") Long userId,
        @NotNull @Pattern(regexp = MOBILE, message = "手机号格式不正确") String phone
    ) {}
}
