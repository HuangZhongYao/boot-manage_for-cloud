package org.github.bm.example.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.github.bm.base.base.response.ApiResponse;
import org.github.bm.base.exception.UserFriendlyException;
import org.github.bm.base.util.ModelMapperUtil;
import org.github.bm.example.convert.BusOrderConvert;
import org.github.bm.example.dto.AddBusOrderInputDTO;
import org.github.bm.example.entity.BusOrderEntity;
import org.github.bm.example.vo.BusOrderVO;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 演示对象转换（ModelMapperUtil / Mapstruct）与全局异常统一返回。
 *
 * <p>对象转换：框架提供两条路径——静态工具 {@link ModelMapperUtil} 与编译期 Mapstruct Convert，
 * 均能一行实现 Entity / DTO / VO 互转。</p>
 * <p>全局异常：业务代码抛出 {@link UserFriendlyException}，由 {@code GlobalErrorController}
 * 统一兜底为 {@code ErrorResponse}，无需在 Controller 写 try-catch。</p>
 *
 * @Desc Created by IntelliJ IDEA.
 * @Author ZhongYao.Huang
 */
@Tag(name = "演示对象转换与全局异常", description = "演示使用")
@RestController
@RequestMapping("/test/convert")
@RequiredArgsConstructor
public class ExampleConvertAndExceptionController {

    private final BusOrderConvert busOrderConvert;

    /**
     * 构造一个演示用的订单 DTO
     */
    private AddBusOrderInputDTO buildDemoDTO() {
        return AddBusOrderInputDTO.builder()
                .orderNo("DEMO20260101")
                .commodity("演示商品")
                .orderTime(LocalDateTime.now())
                .address("演示收货地址")
                .consignee("演示收货人")
                .consigneePhone("13800138000")
                .payState((byte) 1)
                .build();
    }

    /**
     * 演示 ModelMapperUtil 静态工具转换：DTO -> Entity
     */
    @Operation(summary = "ModelMapperUtil：DTO转Entity", description = "演示 ModelMapperUtil.map 静态方法一行转换")
    @PostMapping(value = "/modelMapperDtoToEntity", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<BusOrderEntity> modelMapperDtoToEntity(@RequestBody AddBusOrderInputDTO inputDTO) {
        // 一行实现 DTO -> Entity（反射，按属性名严格匹配）
        BusOrderEntity entity = ModelMapperUtil.map(inputDTO, BusOrderEntity.class);
        return ApiResponse.ok(entity);
    }

    /**
     * 演示 ModelMapperUtil 列表转换：Entity 列表 -> VO 列表
     */
    @Operation(summary = "ModelMapperUtil：Entity列表转VO列表", description = "演示 ModelMapperUtil.mapList 列表转换")
    @PostMapping(value = "/modelMapperListToVO", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<List<BusOrderVO>> modelMapperListToVO(@RequestBody List<BusOrderEntity> entityList) {
        List<BusOrderVO> voList = ModelMapperUtil.mapList(entityList, BusOrderVO.class);
        return ApiResponse.ok(voList);
    }

    /**
     * 演示 Mapstruct Convert 转换：DTO -> Entity -> VO
     */
    @Operation(summary = "Mapstruct：DTO转Entity转VO", description = "演示 Mapstruct Convert 编译期生成的转换方法")
    @PostMapping(value = "/mapstructDtoToVO", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<BusOrderVO> mapstructDtoToVO(@RequestBody AddBusOrderInputDTO inputDTO) {
        BusOrderEntity entity = busOrderConvert.toEntity(inputDTO);
        BusOrderVO vo = busOrderConvert.toVO(entity);
        return ApiResponse.ok(vo);
    }

    /**
     * 演示全局异常统一返回：业务主动抛出用户友好异常
     */
    @Operation(summary = "全局异常：业务主动抛异常", description = "抛出 UserFriendlyException，由 GlobalErrorController 统一兜底返回 ErrorResponse")
    @GetMapping(value = "/businessException", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<String> businessException(@RequestParam(name = "message",defaultValue = "演示业务异常信息") String message) {
        // 无需 try-catch，直接抛，框架统一处理并返回 ErrorResponse
        throw new UserFriendlyException(message);
    }

    /**
     * 演示参数校验失败：@Validated 校验不通过时由全局异常统一返回
     */
    @Operation(summary = "全局异常：参数校验失败", description = "不传必填字段触发 @Validated 校验失败，演示校验异常统一返回")
    @PostMapping(value = "/validationException", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<String> validationException(@RequestBody @Validated AddBusOrderInputDTO inputDTO) {
        return ApiResponse.ok("校验通过：" + inputDTO.getOrderNo());
    }
}
