package com.mycompany.sinar_mart.model;

import java.time.LocalDateTime;

public class AuditLog {
    private int id;
    private LocalDateTime waktu;
    private Integer penggunaId;
    private String username;
    private String role;
    private String aksi;
    private String entitas;
    private String entitasId;
    private String detail;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }

    public Integer getPenggunaId() { return penggunaId; }
    public void setPenggunaId(Integer penggunaId) { this.penggunaId = penggunaId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getAksi() { return aksi; }
    public void setAksi(String aksi) { this.aksi = aksi; }

    public String getEntitas() { return entitas; }
    public void setEntitas(String entitas) { this.entitas = entitas; }

    public String getEntitasId() { return entitasId; }
    public void setEntitasId(String entitasId) { this.entitasId = entitasId; }

    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
}
