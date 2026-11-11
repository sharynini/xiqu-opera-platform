package com.xiqu.xiquplatform.entity;

import java.time.LocalDateTime;

/**
 * 管理后台操作审计日志
 */
public class AdminAuditLog {
    private Long id;
    private Long adminId;
    private String adminName;
    /** HTTP 方法：GET/POST/PUT/DELETE */
    private String method;
    /** 接口路径，如 /api/admin/opera/1/status */
    private String path;
    /** 耗时毫秒 */
    private Long duration;
    /** 是否成功 */
    private Boolean success;
    /** 失败原因（简略） */
    private String errorMessage;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAdminId() { return adminId; }
    public void setAdminId(Long adminId) { this.adminId = adminId; }
    public String getAdminName() { return adminName; }
    public void setAdminName(String adminName) { this.adminName = adminName; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }
    public Long getDuration() { return duration; }
    public void setDuration(Long duration) { this.duration = duration; }
    public Boolean getSuccess() { return success; }
    public void setSuccess(Boolean success) { this.success = success; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
