package ru.mfa.dto;

import lombok.Data;

@Data
public class LicenseCheckRequest {
    private String deviceMac;
    private Long productId;
}
