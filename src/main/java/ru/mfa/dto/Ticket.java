package ru.mfa.dto;

import lombok.Data;
import java.util.Date;

@Data
public class Ticket {
    private Date serverDate;
    private Long ticketLifetime;
    private Date activationDate;
    private Date expirationDate;
    private Long userId;
    private String deviceId; // device mac or unique identifier
    private boolean isBlocked;
}
