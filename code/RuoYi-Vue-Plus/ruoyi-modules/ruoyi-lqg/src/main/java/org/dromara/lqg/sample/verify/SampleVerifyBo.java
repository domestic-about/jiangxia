package org.dromara.lqg.sample.verify;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.dromara.lqg.sample.domain.bo.SampleSubmitSegmentBo;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 核验入参（doc/api-contract.md 的 {@code PUT /lqg/sample/{id}/verify}）：
 * {@code {action:"valid"|"invalid", receiveDate, internalNo, isFixed, processTime, hasQcSheet,
 * hasViabilityReport, hasPathology, operatorId, operatorName, receiveRemark, reason}}。
 *
 * <p>★ 必填是**按 action 分化**的，所以不在这里用 Bean Validation 表达（那会把 valid / invalid
 * 两组必填混成一组超集）：{@code action=valid} 时 {@code receiveDate} + {@code internalNo} 必填，
 * {@code action=invalid} 时 {@code reason} 必填 —— 三条都在 {@link SampleVerifyService} 里判，
 * 且**判完才写库**（ticket §0 口径 1）。
 *
 * <p>★ 这个 BO 里**没有** {@code verifyStatus}：目标状态只能由 {@code action} 经
 * {@link VerifyTransitions} 推出来，请求体里夹带 {@code verifyStatus} 不生效。
 *
 * <p>★ FIX V02（issue #147）：可选的 {@link #submitSegment} —— 核验抽屉里送检段是可编辑的，
 * 「判为有效并保存」/「判为无效」时把整份送检段一起带上，与核验结论<b>同一个事务</b>落库
 * （规则与工作台修改 {@code PUT /lqg/sample} 同一份：{@code SubmitSegmentRules} +
 * {@code SampleSubmitSegmentWriter}）。不带这个键 = 送检段一个字都不动（老调用方不受影响）。
 *
 * @author SAMPLE-VERIFY-001
 */
@Data
@Schema(description = "样本核验入参")
public class SampleVerifyBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * valid 判有效 / invalid 判无效
     */
    @NotBlank(message = "核验动作不能为空")
    @Schema(description = "valid / invalid")
    private String action;

    /**
     * 收样日期（action=valid 必填）
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "收样日期 yyyy-MM-dd（判有效必填）")
    private LocalDate receiveDate;

    /**
     * 内部编号（action=valid 必填、全库唯一、软删后可重用）
     */
    @Schema(description = "内部编号（判有效必填；全库唯一）")
    private String internalNo;

    /**
     * 有无固定 Y / N
     */
    @Schema(description = "有无固定 Y / N")
    private String isFixed;

    /**
     * 处理时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "处理时间 yyyy-MM-dd HH:mm:ss")
    private Date processTime;

    /**
     * 质控表 Y / N（手点，不自动推导）
     */
    @Schema(description = "质控表 Y / N")
    private String hasQcSheet;

    /**
     * 细胞活率报告 Y / N（手点）
     */
    @Schema(description = "细胞活率报告 Y / N")
    private String hasViabilityReport;

    @Schema(description = "有无病理 Y / N（组织样本，判有效时填写）")
    private String hasPathology;

    /**
     * 操作人（默认带当前登录人，可改）
     */
    @Schema(description = "操作人姓名")
    private String operatorName;

    /**
     * 操作人 user_id（从内部人员名单里选，CR-20261012-22；带了就以它为准）
     */
    @Schema(description = "操作人 user_id")
    private Long operatorId;

    @Schema(description = "收样备注（判有效时填写，最多 500 字）", maxLength = 500)
    private String receiveRemark;

    /**
     * 无效原因（action=invalid 必填；外部可见）
     */
    @Schema(description = "判无效的原因（判无效必填）")
    private String reason;

    /**
     * 送检段（可选，整段替换；不带 = 不动）。核验抽屉里改过的来源单位、供体姓名、性别、年龄、住院号、
     * 组织类型 / 类器官类型、代数（类器官，CR-20260924-10）、备注随核验一起保存（FIX V02 / issue #147）。
     */
    @Schema(description = "送检段（可选；带了就与核验结论同一事务整段保存，不带 = 送检段不动）")
    private SampleSubmitSegmentBo submitSegment;

}
