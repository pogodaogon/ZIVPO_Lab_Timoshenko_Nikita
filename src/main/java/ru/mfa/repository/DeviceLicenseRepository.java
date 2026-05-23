package ru.mfa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.mfa.model.DeviceLicense;

@Repository
public interface DeviceLicenseRepository extends JpaRepository<DeviceLicense, Long> {
    long countByLicenseId(Long licenseId);
    boolean existsByLicenseIdAndDeviceId(Long licenseId, Long deviceId);
}
