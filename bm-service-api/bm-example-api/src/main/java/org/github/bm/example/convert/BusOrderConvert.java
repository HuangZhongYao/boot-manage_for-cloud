package org.github.bm.example.convert;

import org.github.bm.example.dto.AddBusOrderInputDTO;
import org.github.bm.example.entity.BusOrderEntity;
import org.github.bm.example.vo.BusOrderVO;
import org.mapstruct.Mapper;

import java.util.List;

/**
 * 商城订单对象转换器（Mapstruct 实现）
 * 演示 Mapstruct 的 Entity / DTO / VO 相互转换，编译期生成实现类。
 * Time 2025-09-17 10:00
 * CreatedBy IntelliJ IDEA By HuangZhongYao
 */
// 最好禁用disableBuilder 否则可能父类属性无法赋值
@Mapper(componentModel = "spring", builder = @org.mapstruct.Builder(disableBuilder = true))
public interface BusOrderConvert {

    /**
     * 新增 DTO 转实体
     */
    BusOrderEntity toEntity(AddBusOrderInputDTO dto);

    /**
     * 实体转 VO
     */
    BusOrderVO toVO(BusOrderEntity entity);

    /**
     * 实体列表转 VO 列表
     */
    List<BusOrderVO> toVOList(List<BusOrderEntity> entityList);

    /**
     * 编辑 DTO 转实体
     */
    BusOrderEntity toEntity(org.github.bm.example.dto.EditBusOrderInputDTO dto);
}
