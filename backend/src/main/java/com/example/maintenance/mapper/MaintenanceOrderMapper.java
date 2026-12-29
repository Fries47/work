package com.example.maintenance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.maintenance.entity.MaintenanceOrder;
import com.example.maintenance.vo.OrderVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MaintenanceOrderMapper extends BaseMapper<MaintenanceOrder> {

    /**
     * 分页查询工单（关联设备、报修人、维修人名称），支持标题模糊搜索、状态筛选、设备筛选、仅看本人
     */
    @Select("<script>" +
            "SELECT o.id, o.order_code, o.title, o.description, o.device_id, o.reporter_id, o.assignee_id, " +
            "o.priority, o.status, o.reject_reason, o.created_at, o.updated_at, " +
            "d.device_name, d.device_code, ru.nickname AS reporter_name, au.nickname AS assignee_name " +
            "FROM maintenance_order o " +
            "LEFT JOIN device d ON o.device_id = d.id " +
            "LEFT JOIN sys_user ru ON o.reporter_id = ru.id " +
            "LEFT JOIN sys_user au ON o.assignee_id = au.id " +
            "WHERE o.deleted = 0 " +
            "<if test='title != null and title != \"\"'> AND o.title LIKE CONCAT('%', #{title}, '%') </if>" +
            "<if test='status != null and status != \"\"'> AND o.status = #{status} </if>" +
            "<if test='deviceId != null'> AND o.device_id = #{deviceId} </if>" +
            "<if test='mineUserId != null'> AND (o.reporter_id = #{mineUserId} OR o.assignee_id = #{mineUserId}) </if>" +
            " ORDER BY o.id DESC" +
            "</script>")
    IPage<OrderVO> selectOrderPage(IPage<OrderVO> page,
                                   @Param("title") String title,
                                   @Param("status") String status,
                                   @Param("deviceId") Long deviceId,
                                   @Param("mineUserId") Long mineUserId);
}
