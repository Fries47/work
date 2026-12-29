package com.example.maintenance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.maintenance.common.PageResult;
import com.example.maintenance.common.ResultCode;
import com.example.maintenance.common.exception.BusinessException;
import com.example.maintenance.dto.DeviceSaveRequest;
import com.example.maintenance.entity.Device;
import com.example.maintenance.mapper.DeviceMapper;
import com.example.maintenance.vo.DeviceVO;
import com.example.maintenance.vo.OptionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 设备管理服务
 */
@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceMapper deviceMapper;

    public PageResult<DeviceVO> page(String keyword, String status, Long current, Long size) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Device::getDeviceCode, keyword)
                    .or().like(Device::getDeviceName, keyword));
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(Device::getStatus, status);
        }
        wrapper.orderByDesc(Device::getId);
        Page<Device> page = deviceMapper.selectPage(new Page<>(current, size), wrapper);
        List<DeviceVO> voList = page.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), voList, current, size);
    }

    public List<OptionVO> listOptions() {
        return deviceMapper.selectList(new LambdaQueryWrapper<Device>().orderByAsc(Device::getDeviceCode))
                .stream().map(d -> new OptionVO(d.getId(), d.getDeviceName()))
                .collect(Collectors.toList());
    }

    public DeviceVO getById(Long id) {
        Device device = deviceMapper.selectById(id);
        if (device == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        return toVO(device);
    }

    @Transactional(rollbackFor = Exception.class)
    public void create(DeviceSaveRequest request) {
        Long count = deviceMapper.selectCount(
                new LambdaQueryWrapper<Device>().eq(Device::getDeviceCode, request.getDeviceCode()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.DATA_EXISTS.getCode(), "设备编码已存在");
        }
        Device device = new Device();
        BeanUtils.copyProperties(request, device);
        if (!StringUtils.hasText(device.getStatus())) {
            device.setStatus("normal");
        }
        deviceMapper.insert(device);
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DeviceSaveRequest request) {
        Device device = deviceMapper.selectById(id);
        if (device == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        if (!device.getDeviceCode().equals(request.getDeviceCode())) {
            Long count = deviceMapper.selectCount(
                    new LambdaQueryWrapper<Device>().eq(Device::getDeviceCode, request.getDeviceCode()));
            if (count != null && count > 0) {
                throw new BusinessException(ResultCode.DATA_EXISTS.getCode(), "设备编码已存在");
            }
        }
        BeanUtils.copyProperties(request, device);
        deviceMapper.updateById(device);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Device device = deviceMapper.selectById(id);
        if (device == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND);
        }
        deviceMapper.deleteById(id);
    }

    private DeviceVO toVO(Device device) {
        DeviceVO vo = new DeviceVO();
        BeanUtils.copyProperties(device, vo);
        return vo;
    }
}
