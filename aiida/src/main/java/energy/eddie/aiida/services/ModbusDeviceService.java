// SPDX-FileCopyrightText: 2025-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.services;

import energy.eddie.aiida.errors.datasource.modbus.ModbusDeviceConfigException;
import energy.eddie.aiida.models.modbus.*;
import jakarta.annotation.Nullable;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ModbusDeviceService {

    private static final String CATALOG_LOCATION = "modbus-configs/modbus-general-config.yml";
    private static final ObjectMapper YAML_MAPPER = YAMLMapper.builder()
                                                              .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                                                              .build();

    private final List<ModbusVendor> vendors;
    private final List<ModbusModel> modbusModels;
    private final List<Device> devices;

    public ModbusDeviceService() {
        ModbusDeviceCatalog catalog = catalog();
        List<ModbusVendor> configuredVendors = new ArrayList<>();
        List<ModbusModel> configuredModels = new ArrayList<>();
        List<Device> configuredDevices = new ArrayList<>();

        for (ModbusDeviceCatalog.Vendor vendor : catalog.getVendors()) {
            configuredVendors.add(new ModbusVendor(vendor.id(), vendor.name()));
            for (ModbusDeviceCatalog.Model model : vendor.getModels()) {
                configuredModels.add(new ModbusModel(model.id(), model.name(), vendor.id()));
                for (ModbusDeviceCatalog.DeviceEntry device : model.getDevices()) {
                    configuredDevices.add(new Device(device.id(), device.name(), model.id()));
                }
            }
        }

        this.vendors = List.copyOf(configuredVendors);
        this.modbusModels = List.copyOf(configuredModels);
        this.devices = List.copyOf(configuredDevices);
    }

    public static ModbusDevice loadConfig(@Nullable UUID deviceId) {
        if (deviceId == null) {
            throw new ModbusDeviceConfigException("Device UUID must not be null");
        }
        if (!isConfiguredDevice(deviceId)) {
            throw new ModbusDeviceConfigException("Device " + deviceId + " is not configured in " + CATALOG_LOCATION);
        }
        try {
            String filename = "modbus-configs/" + deviceId + ".yml";
            ClassPathResource resource = new ClassPathResource(filename);

            DeviceConfigWrapper configWrapper = readYaml(resource, DeviceConfigWrapper.class);

            if (configWrapper == null || configWrapper.devices() == null || configWrapper.devices().isEmpty()) {
                throw new IllegalStateException("Failed to load device config for " + deviceId);
            }

            return configWrapper.devices().getFirst();
        } catch (IOException e) {
            throw new ModbusDeviceConfigException("Failed to load device config for " + deviceId, e);
        }
    }

    public List<ModbusVendor> vendors() {
        return this.vendors;
    }

    public List<ModbusModel> models(UUID vendorId) {
        return modbusModels.stream()
                           .filter(m -> m.vendorId().equals(vendorId))
                           .toList();
    }

    public List<ModbusModel> models(String vendorId) {
        return models(UUID.fromString(vendorId));
    }

    public List<Device> devices(UUID modelId) {
        return devices.stream()
                      .filter(m -> m.modelId().equals(modelId))
                      .toList();
    }

    public List<Device> devices(String modelId) {
        return devices(UUID.fromString(modelId));
    }

    private static ModbusDeviceCatalog catalog() {
        return CatalogHolder.CATALOG;
    }

    private static boolean isConfiguredDevice(UUID deviceId) {
        for (ModbusDeviceCatalog.Vendor vendor : catalog().getVendors()) {
            for (ModbusDeviceCatalog.Model model : vendor.getModels()) {
                for (ModbusDeviceCatalog.DeviceEntry device : model.getDevices()) {
                    if (device.id().equals(deviceId)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static <T> T readYaml(Resource resource, Class<T> valueType) throws IOException {
        try (InputStream input = resource.getInputStream()) {
            return YAML_MAPPER.readValue(input, valueType);
        }
    }

    private static final class CatalogHolder {
        private static final ModbusDeviceCatalog CATALOG = loadCatalog();

        private CatalogHolder() {
        }

        private static ModbusDeviceCatalog loadCatalog() {
            try {
                ModbusDeviceCatalog catalog = readYaml(
                        new ClassPathResource(CATALOG_LOCATION), ModbusDeviceCatalog.class
                );
                if (catalog.getVendors().isEmpty()) {
                    throw new ModbusDeviceConfigException("No Modbus vendors configured in " + CATALOG_LOCATION);
                }
                return catalog;
            } catch (IOException e) {
                throw new ModbusDeviceConfigException("Failed to load Modbus device catalog " + CATALOG_LOCATION, e);
            }
        }
    }
}
