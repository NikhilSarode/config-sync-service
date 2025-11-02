package com.configsync.repository;

import com.configsync.model.IpMapping;
import com.configsync.model.IpMappingKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IpMappingRepository extends JpaRepository<IpMapping, IpMappingKey> {
}
