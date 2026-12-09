package com.infosys.procurement.masterdata;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/settings")
public class ProcurementSettingController {

    private final ProcurementSettingService service;

    public ProcurementSettingController(ProcurementSettingService service) {
        this.service = service;
    }

    @GetMapping
    public ProcurementSetting getSettings() {
        return service.getSettings();
    }

    @PutMapping
    public ProcurementSetting updateSettings(@Valid @RequestBody ProcurementSettingRequest request) {
        return service.updateSettings(request);
    }
}
