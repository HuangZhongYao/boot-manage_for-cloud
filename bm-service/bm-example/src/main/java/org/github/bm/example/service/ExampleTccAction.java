package org.github.bm.example.service;

import org.apache.seata.rm.tcc.api.BusinessActionContext;
import org.apache.seata.rm.tcc.api.BusinessActionContextParameter;
import org.apache.seata.rm.tcc.api.LocalTCC;
import org.apache.seata.rm.tcc.api.TwoPhaseBusinessAction;

/**
 * Seata TCC 模式演示：订单与车辆资源两阶段动作接口。
 *
 * <p>TCC（Try-Confirm-Cancel）不依赖数据库 undo_log，而是由业务代码显式实现三个阶段的逻辑：</p>
 * <ul>
 *     <li><b>Try</b>：预留业务资源（本例向 bus_order / bus_truck 写入「预留」状态记录）；</li>
 *     <li><b>Confirm</b>：全局事务提交时由 TC 回调，将预留记录确认为生效状态；</li>
 *     <li><b>Cancel</b>：全局事务回滚时由 TC 回调，释放预留资源。</li>
 * </ul>
 *
 * <p>关键点：</p>
 * <ul>
 *     <li>{@code @LocalTCC} 标注在接口上，{@code @TwoPhaseBusinessAction} 标注在 Try 方法上，并指定
 *         commitMethod / rollbackMethod，Seata 会自动拦截 Try 并向 TC 注册 TCC 分支；</li>
 *     <li>{@code @BusinessActionContextParameter} 的参数会被放入 {@link BusinessActionContext}，
 *         供 Confirm / Cancel 阶段读取，因此建议只传可序列化的轻量业务键（如订单号）；</li>
 *     <li>{@code useTCCFence = true} 开启 TCC 防悬挂/空回滚/幂等控制，需在参与者库中建
 *         {@code tcc_fence_log} 表（见 doc/seata/tcc_fence_log.sql）；</li>
 *     <li>Confirm / Cancel 必须由业务自身保证幂等，且必须返回 true 表示执行成功，
 *         返回 false 或抛异常时 TC 会持续重试。</li>
 * </ul>
 *
 * Time 2026-01-01
 */
@LocalTCC
public interface ExampleTccAction {

    /**
     * Try 阶段：预留订单资源（pay_state = 0）
     *
     * @param orderNo   订单号（全局事务内唯一，用于 Confirm/Cancel 定位记录）
     * @param commodity 商品
     * @return 预留是否成功
     */
    @TwoPhaseBusinessAction(
            name = "exampleOrderTccAction",
            commitMethod = "commitOrder",
            rollbackMethod = "rollbackOrder",
            useTCCFence = true
    )
    boolean prepareOrder(@BusinessActionContextParameter(paramName = "orderNo") String orderNo,
                         @BusinessActionContextParameter(paramName = "commodity") String commodity);

    /**
     * Confirm 阶段：确认订单，将预留记录置为已支付（pay_state = 1）
     */
    boolean commitOrder(BusinessActionContext context);

    /**
     * Cancel 阶段：释放预留订单，删除未确认的预留记录
     */
    boolean rollbackOrder(BusinessActionContext context);

    /**
     * Try 阶段：预留车辆资源（quality 用于标记预留状态，0 = 预留，100 = 确认）
     *
     * @param plateNo 车牌号
     * @param brand   品牌
     * @return 预留是否成功
     */
    @TwoPhaseBusinessAction(
            name = "exampleTruckTccAction",
            commitMethod = "commitTruck",
            rollbackMethod = "rollbackTruck",
            useTCCFence = true
    )
    boolean prepareTruck(@BusinessActionContextParameter(paramName = "plateNo") String plateNo,
                         @BusinessActionContextParameter(paramName = "brand") String brand);

    /**
     * Confirm 阶段：确认车辆预留
     */
    boolean commitTruck(BusinessActionContext context);

    /**
     * Cancel 阶段：释放车辆预留
     */
    boolean rollbackTruck(BusinessActionContext context);
}
