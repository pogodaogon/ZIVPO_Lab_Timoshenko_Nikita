package ru.mfa.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.mfa.model.Device;
import ru.mfa.model.User;
import ru.mfa.repository.DeviceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class DeviceService {
    private final DeviceRepository deviceRepository;

    public Device getDeviceByMac(String mac) {
        return deviceRepository.findByMacAddress(mac).orElse(null);
    }

    public Device getDeviceByMacOrFail(String mac) {
        return deviceRepository.findByMacAddress(mac)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "device not found"));
    }

    public Device registerDevice(User user, String name, String mac) {
        Device device = new Device();
        device.setUser(user);
        device.setName(name);
        device.setMacAddress(mac);
        return deviceRepository.save(device);
    }
}
