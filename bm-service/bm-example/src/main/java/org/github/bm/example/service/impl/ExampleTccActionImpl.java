package org.github.bm.example.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.seata.core.context.RootContext;
import org.apache.seata.rm.tcc.api.BusinessActionContext;
import org.github.bm.example.entity.BusOrderEntity;
import org.github.bm.example.entity.BusTruckEntity;
import org.github.bm.example.repository.BusOrderRepository;
import org.github.bm.example.repository.BusTruckRepository;
import org.github.bm.example.service.ExampleTccAction;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Seata TCC 模式演示实现。
 *
 * <p>利用项目现有的 {@code bus_order} / {@code bus_truck} 表模拟业务资源预留：
 * Try 写入状态为「预留」的记录，Confirm 将状态改为「生效」，Cancel 删除预留记录。</p>
 *
 * <p>注意：真实业务中 Try 通常不会直接写入最终业务表，而是通过独立的冻结字段/冻结表实现资源预留，
 * 且 Confirm / Cancel 需要基于业务唯一键做幂等控制；本例已开启 {@code useTCCFence = true}，
 * 由 Seata 的 {@code tcc_fence_log} 表兜底幂等、空回滚与防悬挂。</p>
 *
 * Time 2026-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExampleTccActionImpl implements ExampleTccAction {

    private static final byte PAY_STATE_RESERVED = 0;
    private static final byte PAY_STATE_CONFIRMED = 1;
    private static final int TRUCK_QUALITY_RESERVED = 0;
    private static final int TRUCK_QUALITY_CONFIRMED = 100;

    private final BusOrderRepository busOrderRepository;
    private final BusTruckRepository busTruckRepository;

    @Override
    public boolean prepareOrder(String orderNo, String commodity) {
        BusOrderEntity entity = BusOrderEntity.builder()
                .orderNo(orderNo)
                .commodity(commodity)
                .payState(PAY_STATE_RESERVED)
                .orderTime(LocalDateTime.now())
                .address("TccDemo")
                .consignee("TccDemo")
                .consigneePhone("13800138000")
                .build();
        busOrderRepository.insert(entity);
        log.info("[TCC Try] 预留订单成功, xid={}, orderNo={}", RootContext.getXID(), orderNo);
        return true;
    }

    @Override
    public boolean commitOrder(BusinessActionContext context) {
        String orderNo = (String) context.getActionContext("orderNo");
        busOrderRepository.update(null, Wrappers.<BusOrderEntity>lambdaUpdate()
                .eq(BusOrderEntity::getOrderNo, orderNo)
                .set(BusOrderEntity::getPayState, PAY_STATE_CONFIRMED));
        log.info("[TCC Confirm] 确认订单成功, xid={}, orderNo={}", context.getXid(), orderNo);
        return true;
    }

    @Override
    public boolean rollbackOrder(BusinessActionContext context) {
        String orderNo = (String) context.getActionContext("orderNo");
        busOrderRepository.delete(Wrappers.<BusOrderEntity>lambdaQuery()
                .eq(BusOrderEntity::getOrderNo, orderNo)
                .eq(BusOrderEntity::getPayState, PAY_STATE_RESERVED));
        log.info("[TCC Cancel] 释放预留订单成功, xid={}, orderNo={}", context.getXid(), orderNo);
        return true;
    }

    @Override
    public boolean prepareTruck(String plateNo, String brand) {
        BusTruckEntity entity = BusTruckEntity.builder()
                .plateNo(plateNo)
                .brand(brand)
                .quality(TRUCK_QUALITY_RESERVED)
                .regDate(LocalDateTime.now())
                .build();
        busTruckRepository.insert(entity);
        log.info("[TCC Try] 预留车辆成功, xid={}, plateNo={}", RootContext.getXID(), plateNo);
        return true;
    }

    @Override
    public boolean commitTruck(BusinessActionContext context) {
        String plateNo = (String) context.getActionContext("plateNo");
        busTruckRepository.update(null, Wrappers.<BusTruckEntity>lambdaUpdate()
                .eq(BusTruckEntity::getPlateNo, plateNo)
                .set(BusTruckEntity::getQuality, TRUCK_QUALITY_CONFIRMED));
        log.info("[TCC Confirm] 确认车辆成功, xid={}, plateNo={}", context.getXid(), plateNo);
        return true;
    }

    @Override
    public boolean rollbackTruck(BusinessActionContext context) {
        String plateNo = (String) context.getActionContext("plateNo");
        busTruckRepository.delete(Wrappers.<BusTruckEntity>lambdaQuery()
                .eq(BusTruckEntity::getPlateNo, plateNo)
                .eq(BusTruckEntity::getQuality, TRUCK_QUALITY_RESERVED));
        log.info("[TCC Cancel] 释放预留车辆成功, xid={}, plateNo={}", context.getXid(), plateNo);
        return true;
    }
}
