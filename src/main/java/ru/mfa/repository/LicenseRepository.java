package ru.mfa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.mfa.model.License;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

@Repository
public interface LicenseRepository extends JpaRepository<License, Long> {
    Optional<License> findByCode(String code);

    @Query("SELECT l FROM License l JOIN DeviceLicense dl ON dl.license.id = l.id WHERE dl.device.id = :deviceId AND l.user.id = :userId AND l.product.id = :productId AND l.blocked = false AND l.endingDate >= CURRENT_DATE")
    Optional<License> findActiveByDeviceUserAndProduct(@Param("deviceId") Long deviceId, @Param("userId") Long userId, @Param("productId") Long productId);
}
