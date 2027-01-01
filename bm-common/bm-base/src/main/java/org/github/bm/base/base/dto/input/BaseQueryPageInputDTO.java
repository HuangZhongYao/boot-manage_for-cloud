package org.github.bm.base.base.dto.input;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.github.bm.base.base.dto.BaseDTO;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * @Desc 分页查询DTO基类 抽象常用分页查询条件
 * @Time 2024-07-11 14:49
 * @Author HuangZhongYao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BaseQueryPageInputDTO extends BaseDTO {

    @Serial
    private static final long serialVersionUID = -2789045699043909727L;

    /**
     * 最小查询条数
     */
    private static final long MIN_SIZE = 10L;

    /**
     * 最大查询条数，防止深分页拖垮数据库
     */
    private static final long MAX_SIZE = 500L;

    /**
     * 最小查询页数
     */
    private static final long MIN_PAGE_NO = 1L;

    /**
     * 关键字查询
     */
    @Schema(name = "keyword", description = "关键字查询", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String keyword;

    @Schema(name = "beginTime", description = "时间段查询开始时间;格式: YYYY-MM-dd HH:mm:ss", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private LocalDateTime beginTime;

    @Schema(name = "endTime", description = "时间段查询结束时间;格式: YYYY-MM-dd HH:mm:ss", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private LocalDateTime endTime;

    @Schema(name = "pageSize", description = "每页显示条数", requiredMode = Schema.RequiredMode.REQUIRED, defaultValue = "10", example = "10")
    private long pageSize = MIN_SIZE;

    @Schema(name = "pageNo", description = "当前页码", requiredMode = Schema.RequiredMode.REQUIRED, defaultValue = "1", example = "1")
    private long pageNo = MIN_PAGE_NO;

    public BaseQueryPageInputDTO() {
    }

    public BaseQueryPageInputDTO(long current, long pageSize) {
        // 页码：传入值须 >= 1，否则回落到默认 1
        if (current >= MIN_PAGE_NO) {
            this.pageNo = current;
        }

        // 每页条数：合法区间为 [1, MAX_SIZE]，超出上限钳制到 MAX_SIZE，非法值回落到默认
        if (pageSize >= 1) {
            this.pageSize = Math.min(pageSize, MAX_SIZE);
        }
    }

    /**
     * 校验查询时间区间合法性（beginTime 不得晚于 endTime）
     *
     * @return true 表示区间合法
     */
    public boolean isTimeRangeValid() {
        if (beginTime != null && endTime != null) {
            return !beginTime.isAfter(endTime);
        }
        return true;
    }

    /**
     * 转换为mybatis-plus分页查询对象
     *
     * @return Page mybatis分页查询对象
     */
    public Page toMybatisPageObject() {
        return new Page<>(this.pageNo, this.pageSize);
    }

}
