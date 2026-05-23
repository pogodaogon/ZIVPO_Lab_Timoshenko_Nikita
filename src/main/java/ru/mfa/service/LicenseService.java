package ru.mfa.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.mfa.dto.*;
import ru.mfa.model.*;
import ru.mfa.repository.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Calendar;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LicenseService {

    private final LicenseRepository licenseRepository;
    private final LicenseHistoryRepository licenseHistoryRepository;
    private final DeviceLicenseRepository deviceLicenseRepository;
    private final UserRepository userRepository;
    
    private final ProductService productService;
    private final LicenseTypeService licenseTypeService;
    private final DeviceService deviceService;

    @Value("${secret.hmac.key:MySecretSuperKeyForTicketSignature}")
    private String hmacSecretKey;

    @Transactional
    public License createLicense(LicenseCreateRequest request, Long adminId) {
        Product product = productService.getProductOrFail(request.getProductId());
        LicenseType type = licenseTypeService.getTypeOrFail(request.getTypeId());
        
        User owner = userRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "owner not found"));
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "admin not found"));

        License license = new License();
        license.setCode(UUID.randomUUID().toString());
        license.setProduct(product);
        license.setType(type);
        license.setOwner(owner);
        license.setUser(null); // Will be set on first activation
        license.setDeviceCount(request.getDeviceCount());
        license.setBlocked(false);
        license.setDescription(request.getDescription());

        license = licenseRepository.save(license);

        LicenseHistory history = new LicenseHistory();
        history.setLicense(license);
        history.setUser(admin);
        history.setStatus(LicenseHistoryStatus.CREATED);
        history.setChangeDate(new Date());
        history.setDescription("License created by admin");
        licenseHistoryRepository.save(history);

        return license;
    }

    @Transactional
    public TicketResponse activateLicense(LicenseActivateRequest request, Long userId) {
        License license = licenseRepository.findByCode(request.getActivationKey())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "license not found"));

        if (license.getUser() != null && !license.getUser().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "license owned by another user");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "user not found"));

        Device device = deviceService.getDeviceByMac(request.getDeviceMac());
        if (device == null) {
            device = deviceService.registerDevice(user, request.getDeviceName(), request.getDeviceMac());
        }

        if (license.getUser() == null) {
            // First activation
            license.setUser(user);
            license.setFirstActivationDate(new Date());
            
            Calendar cal = Calendar.getInstance();
            cal.setTime(license.getFirstActivationDate());
            cal.add(Calendar.DAY_OF_YEAR, license.getType().getDefaultDurationInDays());
            license.setEndingDate(cal.getTime());
            
            licenseRepository.save(license);
        } else {
            // Repeated activation
            long currentDeviceCount = deviceLicenseRepository.countByLicenseId(license.getId());
            boolean alreadyActivatedOnDevice = deviceLicenseRepository.existsByLicenseIdAndDeviceId(license.getId(), device.getId());
            if (!alreadyActivatedOnDevice && currentDeviceCount >= license.getDeviceCount()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "device limit reached");
            }
        }

        if (!deviceLicenseRepository.existsByLicenseIdAndDeviceId(license.getId(), device.getId())) {
            DeviceLicense deviceLicense = new DeviceLicense();
            deviceLicense.setLicense(license);
            deviceLicense.setDevice(device);
            deviceLicense.setActivationDate(new Date());
            deviceLicenseRepository.save(deviceLicense);
        }

        LicenseHistory history = new LicenseHistory();
        history.setLicense(license);
        history.setUser(user);
        history.setStatus(LicenseHistoryStatus.ACTIVATED);
        history.setChangeDate(new Date());
        history.setDescription("License activated on device " + device.getMacAddress());
        licenseHistoryRepository.save(history);

        return buildTicketResponse(license, device.getMacAddress());
    }

    @Transactional
    public TicketResponse renewLicense(LicenseRenewRequest request, Long userId) {
        License license = licenseRepository.findByCode(request.getActivationKey())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "license not found"));

        if (license.getUser() == null || !license.getUser().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "license not owned by user");
        }

        User user = userRepository.findById(userId).orElseThrow();

        // Optional check for renewability e.g. active or expired <= 7 days
        // Assuming always renewable for this demo

        Calendar cal = Calendar.getInstance();
        if (license.getEndingDate() != null && license.getEndingDate().after(new Date())) {
            cal.setTime(license.getEndingDate());
        } else {
            cal.setTime(new Date());
        }
        cal.add(Calendar.DAY_OF_YEAR, license.getType().getDefaultDurationInDays());
        license.setEndingDate(cal.getTime());
        licenseRepository.save(license);

        LicenseHistory history = new LicenseHistory();
        history.setLicense(license);
        history.setUser(user);
        history.setStatus(LicenseHistoryStatus.RENEWED);
        history.setChangeDate(new Date());
        history.setDescription("License renewed");
        licenseHistoryRepository.save(history);

        // Not associated with a specific device in renew request, leaving deviceId null or placeholder
        return buildTicketResponse(license, "N/A"); 
    }

    @Transactional(readOnly = true)
    public TicketResponse checkLicense(LicenseCheckRequest request, Long userId) {
        Device device = deviceService.getDeviceByMacOrFail(request.getDeviceMac());

        License license = licenseRepository.findActiveByDeviceUserAndProduct(device.getId(), userId, request.getProductId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "active license not found"));

        return buildTicketResponse(license, device.getMacAddress());
    }

    private TicketResponse buildTicketResponse(License license, String deviceId) {
        Ticket ticket = new Ticket();
        ticket.setServerDate(new Date());
        ticket.setTicketLifetime(3600L); // e.g. 1 hour ticket validity
        ticket.setActivationDate(license.getFirstActivationDate());
        ticket.setExpirationDate(license.getEndingDate());
        ticket.setUserId(license.getUser() != null ? license.getUser().getId() : null);
        ticket.setDeviceId(deviceId);
        ticket.setBlocked(license.isBlocked());

        String signature = signTicket(ticket);
        return new TicketResponse(ticket, signature);
    }

    private String signTicket(Ticket ticket) {
        try {
            String data = ticket.getUserId() + ":" + ticket.getDeviceId() + ":" + 
                          ticket.getExpirationDate().getTime() + ":" + ticket.isBlocked();
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(hmacSecretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hmacBytes);
        } catch (Exception e) {
            throw new RuntimeException("Failed to sign ticket", e);
        }
    }
}
