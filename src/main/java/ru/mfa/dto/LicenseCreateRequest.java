package ru.mfa.dto;

import lombok.Data;

@Data
public class LicenseCreateRequest {
    private Long productId;
    private Long typeId;
    private Long ownerId;
    private Integer deviceCount;
    private String description;
}
