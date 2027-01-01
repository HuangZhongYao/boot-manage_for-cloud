-- Seata TCC 模式开启 useTCCFence = true 时，事务参与者所在库必须创建该表
-- 用于保证 Confirm / Cancel 幂等、防止空回滚与防悬挂
CREATE TABLE IF NOT EXISTS `tcc_fence_log` (
    `xid`          VARCHAR(128)  NOT NULL COMMENT 'global transaction id',
    `branch_id`    BIGINT        NOT NULL COMMENT 'branch transaction id',
    `action_name`  VARCHAR(128)  NOT NULL COMMENT 'action name',
    `status`       TINYINT       NOT NULL COMMENT '1: tried, 2: committed, 3: rollbacked, 4: suspended',
    `gmt_create`   DATETIME(6)   NOT NULL COMMENT 'create time',
    `gmt_modified` DATETIME(6)   NOT NULL COMMENT 'modify time',
    PRIMARY KEY (`xid`, `branch_id`),
    KEY `idx_gmt_modified` (`gmt_modified`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'Seata TCC fence log table';
