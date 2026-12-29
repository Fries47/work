package com.example.maintenance.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.maintenance.common.PageResult;
import com.example.maintenance.common.ResultCode;
import com.example.maintenance.common.enums.OrderStatusEnum;
import com.example.maintenance.common.exception.BusinessException;
import com.example.maintenance.dto.OrderAssignRequest;
import com.example.maintenance.dto.OrderCreateRequest;
import com.example.maintenance.dto.OrderRejectRequest;
import com.example.maintenance.entity.Device;
import com.example.maintenance.entity.MaintenanceOrder;
import com.example.maintenance.entity.SysUser;
import com.example.maintenance.mapper.DeviceMapper;
import com.example.maintenance.mapper.MaintenanceOrderMapper;
import com.example.maintenance.mapper.SysUserMapper;
import com.example.maintenance.security.SecurityUtils;
import com.example.maintenance.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 维修工单服务
 *
 * 状态流转（后端强制校验，非法跳转拒绝）：
 *   pending(待派单)  --派单(supervisor/admin)--> assigned(已派单维修中)
 *   pending(待派单)  --驳回(supervisor/admin)--> rejected(已驳回)
 *   rejected(已驳回) --派单(supervisor/admin)--> assigned(已派单维修中)  （重新派单）
 *   assigned(已派单) --完成(assignee/admin/supervisor)--> completed(已完成)
 *   completed 为终态，不可再变更
 *
 * 数据归属校验（防水平越权）：
 *   普通工人(worker)只能查看/修改/删除自己报修或被指派的工单；
 *   管理员/主管(manager)可操作全部工单。
 */
@Service
@RequiredArgsConstructor
public class MaintenanceOrderService {

    private final MaintenanceOrderMapper orderMapper;
    private final DeviceMapper deviceMapper;
    private final SysUserMapper sysUserMapper;

    private static final DateTimeFormatter CODE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    // ==================== 查询 ====================

    public PageResult<OrderVO> page(String title, String status, Long deviceId, boolean mine,
                                    Long current, Long size) {
        Long mineUserId = null;
        if (mine || !isManager()) {
            // 非管理员/主管只能看自己的工单
            mineUserId = SecurityUtils.getCurrentUserId();
        }
        IPage<OrderVO> page = orderMapper.selectOrderPage(
                new Page<>(current, size), title, status, deviceId, mineUserId);
        return PageResult.of(page.getTotal(), page.getRecords(), current, size);
    }

    public OrderVO getById(Long id) {
        MaintenanceOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        // 数据归属校验：非管理员/主管只能查看自己相关的工单
        if (!isManager() && !isRelatedToCurrentUser(order)) {
            throw new BusinessException(ResultCode.NO_PERMISSION_TO_OPERATE);
        }
        return buildOrderVO(order);
    }

    // ==================== 创建/修改/删除 ====================

    @Transactional(rollbackFor = Exception.class)
    public Long create(OrderCreateRequest request) {
        Device device = deviceMapper.selectById(request.getDeviceId());
        if (device == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND.getCode(), "设备不存在");
        }
        MaintenanceOrder order = new MaintenanceOrder();
        order.setOrderCode(generateOrderCode());
        order.setTitle(request.getTitle());
        order.setDescription(request.getDescription());
        order.setDeviceId(request.getDeviceId());
        order.setReporterId(SecurityUtils.getCurrentUserId());
        order.setPriority(StringUtils.hasText(request.getPriority()) ? request.getPriority() : "normal");
        order.setStatus(OrderStatusEnum.PENDING.getCode());
        orderMapper.insert(order);
        return order.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, OrderCreateRequest request) {
        MaintenanceOrder order = getOrderAndCheckOwnership(id);
        // 已派单/已完成的工单不允许随意修改（主管除外）
        if (!isManager() && !OrderStatusEnum.PENDING.getCode().equals(order.getStatus())
                && !OrderStatusEnum.REJECTED.getCode().equals(order.getStatus())) {
            throw new BusinessException(ResultCode.ILLEGAL_STATE_TRANSITION.getCode(),
                    "当前工单状态不允许修改");
        }
        if (request.getDeviceId() != null) {
            Device device = deviceMapper.selectById(request.getDeviceId());
            if (device == null) {
                throw new BusinessException(ResultCode.DATA_NOT_FOUND.getCode(), "设备不存在");
            }
            order.setDeviceId(request.getDeviceId());
        }
        if (StringUtils.hasText(request.getTitle())) {
            order.setTitle(request.getTitle());
        }
        order.setDescription(request.getDescription());
        if (StringUtils.hasText(request.getPriority())) {
            order.setPriority(request.getPriority());
        }
        orderMapper.updateById(order);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        MaintenanceOrder order = getOrderAndCheckOwnership(id);
        // 已完成的工单不允许删除
        if (OrderStatusEnum.COMPLETED.getCode().equals(order.getStatus())) {
            throw new BusinessException(ResultCode.ILLEGAL_STATE_TRANSITION.getCode(),
                    "已完成的工单不允许删除");
        }
        orderMapper.deleteById(id);
    }

    // ==================== 状态流转 ====================

    /**
     * 派单：pending / rejected → assigned，并将设备置为维修中
     */
    @Transactional(rollbackFor = Exception.class)
    public void assign(Long id, OrderAssignRequest request) {
        MaintenanceOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        String status = order.getStatus();
        if (!OrderStatusEnum.PENDING.getCode().equals(status)
                && !OrderStatusEnum.REJECTED.getCode().equals(status)) {
            throw new BusinessException(ResultCode.ILLEGAL_STATE_TRANSITION.getCode(),
                    "只有待派单或已驳回的工单才能派单");
        }
        SysUser assignee = sysUserMapper.selectById(request.getAssigneeId());
        if (assignee == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND.getCode(), "维修人不存在");
        }
        order.setAssigneeId(request.getAssigneeId());
        order.setStatus(OrderStatusEnum.ASSIGNED.getCode());
        order.setRejectReason(null);
        orderMapper.updateById(order);

        // 设备置为维修中
        Device device = deviceMapper.selectById(order.getDeviceId());
        if (device != null) {
            device.setStatus("maintain");
            deviceMapper.updateById(device);
        }
    }

    /**
     * 完成工单：assigned → completed，并将设备恢复为正常
     * 仅被指派人、主管或管理员可操作
     */
    @Transactional(rollbackFor = Exception.class)
    public void complete(Long id) {
        MaintenanceOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        if (!OrderStatusEnum.ASSIGNED.getCode().equals(order.getStatus())) {
            throw new BusinessException(ResultCode.ILLEGAL_STATE_TRANSITION.getCode(),
                    "只有维修中的工单才能完成");
        }
        // 数据归属：只有被指派人或管理员/主管能完成
        if (!isManager() && !SecurityUtils.getCurrentUserId().equals(order.getAssigneeId())) {
            throw new BusinessException(ResultCode.NO_PERMISSION_TO_OPERATE);
        }
        order.setStatus(OrderStatusEnum.COMPLETED.getCode());
        orderMapper.updateById(order);

        Device device = deviceMapper.selectById(order.getDeviceId());
        if (device != null) {
            device.setStatus("normal");
            deviceMapper.updateById(device);
        }
    }

    /**
     * 驳回工单：pending → rejected
     */
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long id, OrderRejectRequest request) {
        MaintenanceOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        if (!OrderStatusEnum.PENDING.getCode().equals(order.getStatus())) {
            throw new BusinessException(ResultCode.ILLEGAL_STATE_TRANSITION.getCode(),
                    "只有待派单的工单才能驳回");
        }
        order.setStatus(OrderStatusEnum.REJECTED.getCode());
        order.setRejectReason(request.getRejectReason());
        orderMapper.updateById(order);
    }

    // ==================== 内部工具 ====================

    private boolean isManager() {
        return SecurityUtils.isAdmin() || SecurityUtils.hasAuthority("order:assign");
    }

    private boolean isRelatedToCurrentUser(MaintenanceOrder order) {
        Long uid = SecurityUtils.getCurrentUserId();
        return uid.equals(order.getReporterId()) || uid.equals(order.getAssigneeId());
    }

    /**
     * 取工单并校验数据归属：非管理员/主管只能操作自己报修的工单
     */
    private MaintenanceOrder getOrderAndCheckOwnership(Long id) {
        MaintenanceOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        if (!isManager() && !order.getReporterId().equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException(ResultCode.NO_PERMISSION_TO_OPERATE);
        }
        return order;
    }

    private OrderVO buildOrderVO(MaintenanceOrder order) {
        OrderVO vo = new OrderVO();
        BeanUtils.copyProperties(order, vo);
        Device device = deviceMapper.selectById(order.getDeviceId());
        if (device != null) {
            vo.setDeviceName(device.getDeviceName());
            vo.setDeviceCode(device.getDeviceCode());
        }
        if (order.getReporterId() != null) {
            SysUser reporter = sysUserMapper.selectById(order.getReporterId());
            if (reporter != null) {
                vo.setReporterName(reporter.getNickname());
            }
        }
        if (order.getAssigneeId() != null) {
            SysUser assignee = sysUserMapper.selectById(order.getAssigneeId());
            if (assignee != null) {
                vo.setAssigneeName(assignee.getNickname());
            }
        }
        return vo;
    }

    private String generateOrderCode() {
        return "WO-" + LocalDate.now().format(CODE_FMT) + "-"
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
