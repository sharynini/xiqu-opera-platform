package com.xiqu.xiquplatform.mapper;

import com.xiqu.xiquplatform.entity.AdminAuditLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

/**
 * 管理后台审计日志 Mapper
 */
@Mapper
public interface AdminAuditLogMapper {

    @Insert("INSERT INTO admin_audit_log (admin_id, admin_name, method, path, duration, success, error_message, created_at) " +
            "VALUES (#{adminId}, #{adminName}, #{method}, #{path}, #{duration}, #{success}, #{errorMessage}, #{createdAt})")
    void insert(AdminAuditLog log);
}
