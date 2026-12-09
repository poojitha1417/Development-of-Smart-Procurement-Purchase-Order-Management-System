package com.infosys.procurement.masterdata;

import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class MasterDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(MasterDataInitializer.class);

    private final DepartmentRepository departmentRepository;
    private final ProcurementCategoryRepository categoryRepository;
    private final ProcurementSettingRepository settingRepository;

    public MasterDataInitializer(DepartmentRepository departmentRepository,
                                 ProcurementCategoryRepository categoryRepository,
                                 ProcurementSettingRepository settingRepository) {
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
        this.settingRepository = settingRepository;
    }

    @Override
    public void run(String... args) {
        if (settingRepository.count() == 0) {
            ProcurementSetting setting = new ProcurementSetting();
            setting.setId(1L);
            settingRepository.save(setting);
            log.info("Initialized default procurement workflow settings.");
        }

        if (departmentRepository.count() == 0) {
            List<Department> defaults = List.of(
                new Department("IT", "Information Technology", "CC-1001", "David Kim", "david@procura.com", new BigDecimal("250000.00"), 2, true),
                new Department("OPS", "Operations", "CC-1002", "Marcus Vance", "marcus@procura.com", new BigDecimal("180000.00"), 2, true),
                new Department("HR", "Human Resources", "CC-1003", "Elena Rostova", "hr@procura.com", new BigDecimal("75000.00"), 1, true),
                new Department("RND", "Research & Development", "CC-1004", "Dr. Alan Grant", "rnd@procura.com", new BigDecimal("320000.00"), 3, true),
                new Department("FIN", "Finance & Accounting", "CC-1005", "Rachel Zane", "finance@procura.com", new BigDecimal("120000.00"), 2, true),
                new Department("MKT", "Marketing & Sales", "CC-1006", "Claire Bennett", "marketing@procura.com", new BigDecimal("140000.00"), 1, true),
                new Department("FAC", "Facilities & Admin", "CC-1007", "Liam Mercer", "facilities@procura.com", new BigDecimal("95000.00"), 1, true)
            );
            departmentRepository.saveAll(defaults);
            log.info("Seeded {} default departments.", defaults.size());
        }

        if (categoryRepository.count() == 0) {
            List<ProcurementCategory> defaults = List.of(
                new ProcurementCategory("CAT-OFF", "Office Supplies", "Stationery, workplace consumables, and daily office essentials", 1, true),
                new ProcurementCategory("CAT-IND", "Industrial Equipment", "Machinery, manufacturing hardware, and facility tools", 2, true),
                new ProcurementCategory("CAT-IT", "IT Equipment", "Workstations, monitors, servers, networking, and SaaS licenses", 2, true),
                new ProcurementCategory("CAT-RAW", "Raw Materials", "Production inputs, components, and bulk materials", 2, true),
                new ProcurementCategory("CAT-LOG", "Logistics", "Freight, warehousing, and last-mile shipping partners", 1, true),
                new ProcurementCategory("CAT-PRO", "Professional Services", "Consulting, legal, auditing, and external advisory services", 2, true),
                new ProcurementCategory("CAT-OTH", "Other", "Miscellaneous approved vendor categories", 1, true)
            );
            categoryRepository.saveAll(defaults);
            log.info("Seeded {} default procurement categories.", defaults.size());
        }
    }
}
