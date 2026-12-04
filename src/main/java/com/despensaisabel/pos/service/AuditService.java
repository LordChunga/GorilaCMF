package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.AuditDao;
import com.despensaisabel.pos.model.AuditLog;

import java.util.List;

public class AuditService {

    private final AuditDao auditDao;

    public AuditService(AuditDao auditDao) {
        this.auditDao = auditDao;
    }

    public void record(String accion, String entidad, String detalle) {
        try {
            auditDao.log(accion, entidad, detalle, "Isabel");
        } catch (Exception ignored) {
        }
    }

    public List<AuditLog> getRecentLogs(int limit) {
        return auditDao.findRecent(limit);
    }
}
