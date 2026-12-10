# Data Source: Tasmota (International)

> [Data Sources](../../data-sources.md) / [MQTT-based](../mqtt-data-sources.md)

> [!WARNING]
> When not using the official smart meter data, measurement accuracy may vary, and billing-relevant values cannot be guaranteed.
> Plugs with a built-in energy meter are often not calibrated, see [Calibration](#calibration).

[Tasmota](https://tasmota.github.io/docs/) is an open-source firmware for ESP-based smart home devices.
Many smart plugs and relays with an energy meter run Tasmota or can be flashed with it. Tasmota has native MQTT support.

The Tasmota data source allows the integration of such devices into AIIDA, for example to measure the consumption of a single appliance.
AIIDA reads energy values the device publishes and also supports multiple Tasmota devices.

### Tested Devices

| Device   | Category   | Phases       | Tasmota version | Image                                                                              |
| -------- | ---------- | ------------ | --------------- | ---------------------------------------------------------------------------------- |
| Nous A1T | Smart plug | Single-phase | 16.0.0          | ![Nous A1T](../../../../images/data-sources/mqtt/tasmota/img-tasmota-nous-a1t.png) |

Theoretically, every single-phase Tasmota device that publishes an `ENERGY` object (see below) is supported. However, multi-phase devices, whose values are arrays, are only partially supported, see [Limitation](#limitation).

### Supported Data Signals

Tasmota publishes its measurements periodically on the topic `<FullTopic>/tele/<Topic>/SENSOR`.
AIIDA reads the following fields of the `ENERGY` object and ignores irrelevant ones (such as `Today`, `Yesterday`, `Period` or `TotalStartTime`):

| Tasmota field   | Description           | Unit (device) | Stored as                               | Unit (AIIDA) |
| --------------- | --------------------- | ------------- | --------------------------------------- | ------------ |
| `Power`         | Active power          | W             | `POSITIVE_ACTIVE_INSTANTANEOUS_POWER`   | kW           |
| `Total`         | Total energy consumed | kWh           | `POSITIVE_ACTIVE_ENERGY`                | kWh          |
| `ApparentPower` | Apparent power        | VA            | `APPARENT_INSTANTANEOUS_POWER`          | kVA          |
| `ReactivePower` | Reactive power        | var           | `POSITIVE_REACTIVE_INSTANTANEOUS_POWER` | kvar         |
| `Current`       | Current               | A             | `INSTANTANEOUS_CURRENT_IN_PHASE_L1`     | A            |
| `Voltage`       | Voltage               | V             | `INSTANTANEOUS_VOLTAGE_IN_PHASE_L1`     | V            |
| `Factor`        | Power factor          | none          | `INSTANTANEOUS_POWER_FACTOR`            | none         |

- Each message produces one record containing every field of the table that is present.
- Only plain numbers are used. Missing fields, or fields that are not a single number (for example the arrays of multi-phase devices), are skipped.
- Single-phase devices are assigned to phase L1.
- The timestamp of a record is the time the message arrives at AIIDA. The `Time` field of the device is ignored.
- Messages on other topics (for example `LWT`, `STATE` or `RESULT`) and `SENSOR` messages without an `ENERGY` object are ignored.

## Integration with AIIDA

### Data Source Configuration

> [!WARNING]
> Devices that are connected to the mains must only be modified by a qualified person.

The device must run Tasmota and be connected to the local network.
It is configured through its built-in web interface (open the IP address of the device in a browser).
For the Nous A1T and other Tasmota devices, see the setup guide in the [Tasmota documentation](https://tasmota.github.io/docs/Getting-Started/).

### Setup in AIIDA

The same inputs have to be entered as described in the [general data source documentation](../../data-sources.md).
Select the data source type **Tasmota**.
Create one data source per device.

### Connect with AIIDA

Same with all the other [MQTT-based data sources](../mqtt-data-sources.md), AIIDA provides the broker URL, topic, username, and password.
The password is only shown once, copy it (it can be reset later).

![Tasmota Data Source in AIIDA UI](../../../../images/data-sources/mqtt/tasmota/img-tasmota-aiida.png)

Enter these details in the web interface of the device under Configuration -> MQTT:

| Tasmota setting | Value                                                                   |
| --------------- | ----------------------------------------------------------------------- |
| Host            | Address of the MQTT broker as reachable by the device (not `localhost`) |
| Port            | Port of the broker (for example `1883`)                                 |
| User            | MQTT username shown by AIIDA (the data source id)                       |
| Password        | MQTT password shown by AIIDA                                            |
| Topic           | The data source id (any value works, see the note below)                |
| Full Topic      | `aiida/<data source id>/%prefix%/%topic%/`                              |

![Tasmota MQTT configuration](../../../../images/data-sources/mqtt/tasmota/img-tasmota-web-mqtt.png)

> [!NOTE]
> Enter the **Full Topic** exactly as shown, including the placeholders `%prefix%` and `%topic%` (Tasmota replaces them itself): `aiida/<data source id>/%prefix%/%topic%/`.
> Only the part `aiida/<data source id>/` is added to Tasmota's default `%prefix%/%topic%/`. AIIDA only allows the device to publish below that topic. With the default alone, the device publishes to `tele/...`, the broker rejects it and no data arrives.
> Tasmota replaces `%prefix%` with `tele` (and `cmnd`, `stat` for other messages) and `%topic%` with the **Topic** field. The device then publishes to `aiida/<data source id>/tele/<Topic>/SENSOR`.
> AIIDA does not check the **Topic** value, any name works. The data source id is only used here as an example as it is a unique value.

Changing the Full Topic restarts the device after clicking _Save_.

#### Telemetry period

Tasmota publishes the `SENSOR` message every `TelePeriod` seconds, **300 s by default**.
AIIDA reports a data source as `WARNING` if the latest message is older than 90 s and as `DOWN` after 180 s, so with the default the data source is shown as down most of the time.
Set the period to **60 seconds or less**, for example in Tools -> Console:

```
TelePeriod 60
```

#### Verify the connection

The status of the data source in the AIIDA UI changes to `Up` as soon as the first message was received.

## Additional things to consider

### Limitation

Multi-phase meters (for example three-phase Modbus meters) are only partially supported. Tasmota publishes most of their values per phase as a list, which AIIDA skips. By default, `Total` is published as the sum of all phases and `Voltage` as a single value (if it is the same on all phases). AIIDA stores only these values, so the data source shows `Up`, although most values are missing. If no value is a single number (for example after the device has been configured with `SetOption129 1`, which splits `Total` per phase, and different voltages per phase), no record is created and the data source is shown as `DOWN` after 180 s.

### Calibration

The values are passed through as the device reports them.
Smart plugs with an energy meter are often not calibrated, and a wrong calibration is not noticeable in AIIDA.
An indication for this is a power that is higher than voltage times current, which is not possible physically.
In that case Tasmota's energy driver can report `ApparentPower` equal to `Power`, `Factor` equal to `1.0` and `ReactivePower` equal to `0`, so these three fields then are not measured values.
Compare the readings with a reference meter and correct them with the Tasmota commands `VoltageSet` and `PowerSet`, see the [Tasmota documentation](https://tasmota.github.io/docs/Power-Monitoring-Calibration/).

### Payloads

<details>
<summary>SENSOR</summary>

Topic: `aiida/12345678-1234-1234-1234-123456789abc/tele/12345678-1234-1234-1234-123456789abc/SENSOR`

```json
{
  "Time": "2026-10-20T12:00:00",
  "ENERGY": {
    "TotalStartTime": "2026-10-01T08:00:00",
    "Total": 3.705,
    "Yesterday": 0.5,
    "Today": 0.1,
    "Period": 0,
    "Power": 45,
    "ApparentPower": 46,
    "ReactivePower": 10,
    "Factor": 0.97,
    "Voltage": 231,
    "Current": 0.2
  }
}
```

</details>

<details>
<summary>LWT</summary>

Published by the device when it connects (`Online`) or disconnects (`Offline`). AIIDA ignores it.

Topic: `aiida/12345678-1234-1234-1234-123456789abc/tele/12345678-1234-1234-1234-123456789abc/LWT`

```
Online
```

</details>

## Sources

https://tasmota.github.io/docs/MQTT/

https://tasmota.github.io/docs/Commands/

https://tasmota.github.io/docs/Power-Monitoring-Calibration/
