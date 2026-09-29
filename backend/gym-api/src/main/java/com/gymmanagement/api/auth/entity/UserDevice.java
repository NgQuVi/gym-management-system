package com.gymmanagement.api.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_devices")
public class UserDevice {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(name = "device_id", nullable = false, length = 100)
    private String deviceId;

    @Column(name = "device_name", length = 100)
    private String deviceName;

    @Column(name = "fcm_token", length = 255)
    private String fcmToken;

    @Column(length = 20)
    private String os;

    @Column(name = "app_version", length = 20)
    private String appVersion;

    @Column(name = "last_active_at")
    private Instant lastActiveAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserDevice() {}

    public UserDevice(AppUser user, String deviceId, String deviceName, String fcmToken, String os, String appVersion) {
        this.user = user;
        this.deviceId = deviceId;
        this.deviceName = deviceName;
        this.fcmToken = fcmToken;
        this.os = os;
        this.appVersion = appVersion;
        this.lastActiveAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
    
    public void updateInfo(String deviceName, String fcmToken, String os, String appVersion) {
        if (deviceName != null) this.deviceName = deviceName;
        if (fcmToken != null) this.fcmToken = fcmToken;
        if (os != null) this.os = os;
        if (appVersion != null) this.appVersion = appVersion;
        this.lastActiveAt = Instant.now();
    }

    public UUID getId() { return id; }
    public AppUser getUser() { return user; }
    public String getDeviceId() { return deviceId; }
    public String getDeviceName() { return deviceName; }
    public String getFcmToken() { return fcmToken; }
    public String getOs() { return os; }
    public String getAppVersion() { return appVersion; }
    public Instant getLastActiveAt() { return lastActiveAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
