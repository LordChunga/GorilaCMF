package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.AuditLog;

import java.util.List;

public interface AuditDao {

    void log(String accion, String entidad, String detalle, String usuario);

    List<AuditLog> findRecent(int limit);
}
