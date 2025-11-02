package com.configsync.kafka;

import com.common.ConfigUpdateEvent;
import com.configsync.sync.GeoIpSyncService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ConfigUpdateListener {

    private final GeoIpSyncService syncService;
    public ConfigUpdateListener(GeoIpSyncService syncService) { this.syncService = syncService; }

    @KafkaListener(topics = "config-updates", groupId = "config-sync-group")
    public void onConfigUpdate(ConfigUpdateEvent event) {
        if (event == null || event.getType() == null) return;
        if ("GEOIP".equalsIgnoreCase(event.getType())) {
            System.out.println("ConfigSync: received GEOIP event, starting sync...");
            syncService.fullReloadToCouchbase();
        } else {
            System.out.println("ConfigSync: ignoring event type: " + event.getType());
        }
    }
}
