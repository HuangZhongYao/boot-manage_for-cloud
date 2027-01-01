package org.github.bm.example.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.apache.seata.spring.annotation.GlobalLock;
import org.github.bm.example.entity.BusOrderEntity;
import org.github.bm.example.repository.BusOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seata {@link GlobalLock} 演示服务。
 *
 * <p>{@code @GlobalLock} 用于「本地事务」而非全局事务：执行前会向 TC 检查目标记录是否被
 * 活跃的 AT 全局事务持有全局锁，若存在锁冲突则按 {@code lockRetryTimes / lockRetryInterval}
 * 重试，避免与 AT 分支产生脏写。</p>
 *
 * <p>注意事项：</p>
 * <ul>
 *     <li>{@code @GlobalLock} 不会开启 XID，也不会注册全局分支，必须配合 {@code @Transactional} 使用；</li>
 *     <li>只对被 Seata 数据源代理（AT 模式）管理的表生效，XA 模式由数据库 XA 锁保证隔离；</li>
 *     <li>它只校验「当前是否被全局锁定」，如需在 AT 全局事务内读最新已提交数据，
 *         请在查询 SQL 中使用 {@code SELECT ... FOR UPDATE} 或在事务方法上叠加 {@code @GlobalLock}；</li>
 *     <li>本方法需通过 Spring 代理对象调用（不能同类内部 self-invocation），否则注解不生效。</li>
 * </ul>
 *
 * Time 2026-01-01
 */
@Service
@RequiredArgsConstructor
public class ExampleTransactionService {

    private final BusOrderRepository busOrderRepository;

    /**
     * 演示 @GlobalLock + @Transactional：本地事务更新订单前检查 AT 全局锁
     *
     * @param orderNo  订单号
     * @param payState 支付状态
     * @return 是否更新成功
     */
    @GlobalLock(lockRetryTimes = 30, lockRetryInterval = 100)
    @Transactional(rollbackFor = Exception.class)
    public boolean updateOrderPayStateWithGlobalLock(String orderNo, byte payState) {
        return busOrderRepository.update(null, Wrappers.<BusOrderEntity>lambdaUpdate()
                .eq(BusOrderEntity::getOrderNo, orderNo)
                .set(BusOrderEntity::getPayState, payState)) > 0;
    }
}
