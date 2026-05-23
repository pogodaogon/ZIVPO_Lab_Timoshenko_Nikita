package ru.mfa.web;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.mfa.dto.*;
import ru.mfa.model.License;
import ru.mfa.model.User;
import ru.mfa.service.LicenseService;

@RestController
@RequestMapping("/api/license")
@RequiredArgsConstructor
public class LicenseController {

    private final LicenseService licenseService;

    @PostMapping("/create")
    public ResponseEntity<License> createLicense(@RequestBody LicenseCreateRequest request, @AuthenticationPrincipal User admin) {
        License license = licenseService.createLicense(request, admin.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(license);
    }

    @PostMapping("/activate")
    public ResponseEntity<TicketResponse> activateLicense(@RequestBody LicenseActivateRequest request, @AuthenticationPrincipal User user) {
        TicketResponse response = licenseService.activateLicense(request, user.getId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/renew")
    public ResponseEntity<TicketResponse> renewLicense(@RequestBody LicenseRenewRequest request, @AuthenticationPrincipal User user) {
        TicketResponse response = licenseService.renewLicense(request, user.getId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/check")
    public ResponseEntity<TicketResponse> checkLicense(@RequestBody LicenseCheckRequest request, @AuthenticationPrincipal User user) {
        TicketResponse response = licenseService.checkLicense(request, user.getId());
        return ResponseEntity.ok(response);
    }
}
