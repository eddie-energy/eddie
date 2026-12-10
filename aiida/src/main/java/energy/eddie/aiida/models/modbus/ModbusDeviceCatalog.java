// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.models.modbus;

import jakarta.annotation.Nullable;

import java.util.List;
import java.util.UUID;

public record ModbusDeviceCatalog(@Nullable List<Vendor> vendors) {

    public List<Vendor> getVendors() {
        return vendors != null ? vendors : List.of();
    }

    public record Vendor(UUID id, String name, @Nullable List<Model> models) {
        public List<Model> getModels() {
            return models != null ? models : List.of();
        }
    }

    public record Model(UUID id, String name, @Nullable List<DeviceEntry> devices) {
        public List<DeviceEntry> getDevices() {
            return devices != null ? devices : List.of();
        }
    }

    public record DeviceEntry(UUID id, String name) {
    }
}
