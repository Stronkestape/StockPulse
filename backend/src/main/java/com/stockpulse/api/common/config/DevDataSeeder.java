package com.stockpulse.api.common.config;

import com.stockpulse.api.identity.domain.User;
import com.stockpulse.api.identity.domain.UserWarehouseRole;
import com.stockpulse.api.identity.domain.WarehouseRole;
import com.stockpulse.api.identity.repository.UserRepository;
import com.stockpulse.api.identity.repository.UserWarehouseRoleRepository;
import com.stockpulse.api.warehouse.domain.Warehouse;
import com.stockpulse.api.warehouse.repository.WarehouseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("!prod")
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final WarehouseRepository warehouseRepository;
    private final UserRepository userRepository;
    private final UserWarehouseRoleRepository userWarehouseRoleRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(
        WarehouseRepository warehouseRepository,
        UserRepository userRepository,
        UserWarehouseRoleRepository userWarehouseRoleRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.warehouseRepository = warehouseRepository;
        this.userRepository = userRepository;
        this.userWarehouseRoleRepository = userWarehouseRoleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Warehouse bp = warehouseRepository.findByCode("WH-BP")
            .orElseGet(() -> warehouseRepository.save(new Warehouse(
                "WH-BP",
                "Budapest Központi Raktár",
                "1117 Budapest, Budafoki út 56."
            )));

        Warehouse szf = warehouseRepository.findByCode("WH-SZF")
            .orElseGet(() -> warehouseRepository.save(new Warehouse(
                "WH-SZF",
                "Székesfehérvár Logisztikai Központ",
                "8000 Székesfehérvár, Seregélyesi út 96."
            )));

        userRepository.findByEmail("admin@stockpulse.hu")
            .orElseGet(() -> userRepository.save(new User(
                "admin@stockpulse.hu",
                "Rendszer Admin",
                passwordEncoder.encode("Admin123!"),
                true,
                bp.getId()
            )));

        User operator = userRepository.findByEmail("operator@stockpulse.hu")
            .orElseGet(() -> userRepository.save(new User(
                "operator@stockpulse.hu",
                "Fehérvári Operátor",
                passwordEncoder.encode("Operator123!"),
                false,
                szf.getId()
            )));

        ensureRole(operator.getId(), szf.getId(), WarehouseRole.OPERATOR);
        ensureRole(operator.getId(), bp.getId(), WarehouseRole.VIEWER);

        log.info("DevDataSeeder verified baseline warehouses and demo users.");
    }

    private void ensureRole(Long userId, Long warehouseId, WarehouseRole role) {
        userWarehouseRoleRepository.findByUserIdAndWarehouseId(userId, warehouseId)
            .orElseGet(() -> userWarehouseRoleRepository.save(new UserWarehouseRole(userId, warehouseId, role)));
    }
}
