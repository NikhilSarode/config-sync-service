package com.configsync.sync;


import com.configsync.model.IpMapping;
import com.configsync.model.IpMappingKey;
import com.configsync.repository.IpMappingRepository;
import com.couchbase.client.java.Cluster;
import com.couchbase.client.java.Collection;
import com.couchbase.client.java.Scope;
import com.couchbase.client.java.json.JsonObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GeoIpSyncService {

    private final IpMappingRepository mysqlRepo;
    private final Cluster couchbaseCluster;
    private final String bucketName;

    public GeoIpSyncService(IpMappingRepository mysqlRepo, Cluster couchbaseCluster,
                            @Value("${spring.couchbase.bucket-name:config_data}") String bucketName) {
        this.mysqlRepo = mysqlRepo;
        this.couchbaseCluster = couchbaseCluster;
        this.bucketName = bucketName;
    }

    public void fullReloadToCouchbase() {
        System.out.println("ConfigSync: starting full reload to Couchbase");

        // 1) Delete all documents in collection (safe for bulk reload)
        String deleteStmt = "DELETE FROM `config_data`.`reference_data`.`geoip_data`";
        couchbaseCluster.query(deleteStmt);
        System.out.println("ConfigSync: cleared Couchbase collection");

        // 2) Stream MySQL rows in pages to avoid memory
        int page = 0;
        int pageSize = 10_000;
        while (true) {
            int offset = page * pageSize;
            List<IpMapping> pageRows = mysqlRepo.findAll(org.springframework.data.domain.PageRequest.of(page, pageSize)).getContent();
            if (pageRows.isEmpty()) break;

            Scope scope = couchbaseCluster.bucket(bucketName).scope("reference_data");
            Collection collection = scope.collection("geoip_data");

            pageRows.forEach(m -> {
                IpMappingKey k = m.getKey();
                long from = k.getFromIp();
                long to = k.getToIp();
                JsonObject obj = JsonObject.create()
                        .put("from", from)
                        .put("to", to)
                        .put("country", m.getCountry())
                        .put("state", m.getState());
                String docId = "geoip_" + from + "_" + to;
                collection.upsert(docId, obj);
            });

            System.out.println("ConfigSync: wrote page " + page + " rows: " + pageRows.size());
            page++;
        }

        System.out.println("ConfigSync: finished full reload to Couchbase");
    }
}
