# Connection Limits

AIIDA can receive connection limits from an eligible party (EP).
A connection limit is a minimum and a maximum power in kilowatts (kW) that applies to a meter for a time interval.
The EP sends the limits as a [min-max envelope](https://architecture.eddie.energy/framework/2-integrating/messages/cim/min-max-envelope.html) document.

An AIIDA user can use the limits in two ways:

- Retrieve the limit messages directly through [provisioning](#provisioning).
- Check which [effective limits](#effective-limits) applies when, [monitor for violations](#monitoring-and-violations), and receive violation notifications when configured.

## Data Need and Permission Request

To set up a limit [permission](../1-running/permission.md), the EP first defines an [inbound data need](../1-running/data-need.md#inbound) featuring the `MIN-MAX-ENVELOPE-CIM-V1-12` schema.
Relevant fields for limit data needs are:

| Field                       | Use                                                                                                            |
|-----------------------------|----------------------------------------------------------------------------------------------------------------|
| `schemas`                   | Must include `MIN-MAX-ENVELOPE-CIM-V1-12`.                                                                     |
| `acknowledgementRequired`   | Set to `true` to request an [acknowledgement](#acknowledgement).                                               |
| `allowedPermissionCommands` | Include `UPDATE_LIMIT_DEFAULTS` to allow the EP to update the [default limits](#defaults).                    |
| `contexts`                  | Optional. Set `FLEXIBLE-CONNECTION-AGREEMENT` for [additional FCA support](flexible-connection-agreements.md). |

When creating a permission request with the [EDDIE button](https://architecture.eddie.energy/framework/1-running/eddie-button/eddie-button.html), the EP can pass:

| Attribute      | Use                                     |
|----------------|-----------------------------------------|
| `meter-id`     | The physical meter the limits apply to. |
| `min-limit-kw` | A default minimum limit.                |
| `max-limit-kw` | A default maximum limit.                |

The AIIDA user can accept the permission request in the AIIDA UI.
AIIDA then creates the inbound data source automatically.

The inbound permission details show the meter ID, default limits, and inbound message format.

![Connection limit context information in permission details](../images/integration/limits/limit-context.png)

## Min-Max Envelopes

To send connection limits to an AIIDA user, the EP publishes [min-max envelope](https://architecture.eddie.energy/framework/2-integrating/messages/cim/min-max-envelope.html) documents to an EDDIE [outbound connector](https://architecture.eddie.energy/framework/1-running/outbound-connectors/outbound-connectors.html).
AIIDA subscribes to the corresponding topic and receives each document as an inbound record.
The user can retrieve these records directly through [provisioning](#provisioning).
See [Inbound Data Source](../1-running/data-sources/mqtt/inbound/inbound-data-source.md) for the topic and the supported schemas.

### Acknowledgement

If the data need sets `acknowledgementRequired` to `true`, AIIDA sends an acknowledgement after it processes each document.
For connection limits, AIIDA first validates and stores the limits, then reports `A01` (accepted), `B70` (partly accepted), or `A02` (rejected).
See [Acknowledgements](acknowledgements.md) for a complete list of codes and rejection reasons.

## Defaults

The EP can set a default fallback limit on a permission.
AIIDA uses the default when no market document covers the requested time when calculating effective limits.
This fallback is useful when a limit document arrives late or is absent.

The EP sets a default in two ways:

- In the permission request, with the `min-limit-kw` and `max-limit-kw` button attributes.
- Later, with the `UPDATE_LIMIT_DEFAULTS` [permission command](../1-running/data-need.md#permission-commands).

Defaults are optional.
AIIDA accepts defaults only on inbound permissions that support connection limits.
The minimum must be below the maximum.
If a default is invalid, AIIDA marks the permission request as unfulfillable.

## Provisioning

Provisioning defines how AIIDA makes the latest limit message(s) available to an external system.
The AIIDA user selects a provisioning mode in the permission details.
See [Inbound Provisioning](inbound-provisioning.md).

### Inbound Message Format

The AIIDA user can choose how AIIDA delivers the inbound messages in the permission details.

- `CIM 1.12`: AIIDA returns the min-max envelope as is.
- `OpenADR 3.1`: Maps the min-max envelope to an OpenADR 3.1 event.

The change applies immediately and does not need a restart.

## Effective Limits

AIIDA uses received limits to compute effective limits.
An effective limit is the minimum and maximum that apply to a permission and meter at a given time.

When multiple limits overlap, the most recently created limit wins.
When no document limit covers an interval, the [default limit](#defaults) applies.

Compared to raw limit documents, effective limits can be easier to process by an energy management system (EMS).
The AIIDA user can also use them to [monitor a data source](#monitored-data-source) for violations.

The AIIDA user queries current and future limits from the `/connection-limits` endpoint.
The endpoint returns the limits of the authenticated user.
Without a time frame, the endpoint returns the limits that apply now.
With a future time frame, it returns the upcoming limits.
The user can filter the response by `permissionId`, `meterId`, and a time frame.

`from` and `to` accept a UTC instant (`2026-07-10T08:00:00Z`) or an ISO duration relative to now (`-P1D`).

```bash
curl "{AIIDA_URL}/connection-limits?permissionId={PERMISSION_ID}&meterId={METER_ID}&from=-P1D&to=P1D"
```

Each entry has this shape:

```json
[
  {
    "permissionId": "9aef0000-0000-0000-0000-000000000000",
    "meterId": "003114735",
    "documentId": "5dc71d7e-e8cd-4403-a3a8-d3c095c97a12",
    "intervalStart": "2026-07-10T08:45:00Z",
    "intervalEnd": "2026-07-10T09:00:00Z",
    "minLimitKw": 3.0,
    "maxLimitKw": 8.0
  }
]
```

`documentId` is the market document that produced the limit.
It is `null` when the default limit applies.

## Monitoring and Violations

AIIDA can monitor a data source and detect when the measured power leaves the effective limits.
The measured power is the imported minus the exported instantaneous power.
AIIDA stores each violation and returns it from the `/connection-limits/{permissionId}/violations` endpoint.

### Monitored Data Source

The AIIDA user assigns an [outbound data source](../1-running/data-sources/data-sources.md) to a limit permission.
AIIDA then checks the records of that data source against the limits.
AIIDA cannot monitor an inbound data source.

The AIIDA user assigns the data source in the permission details, or using the API:

```bash
# Set data source
curl -X PUT "{AIIDA_URL}/connection-limit-monitoring/{PERMISSION_ID}" \
  --data '{"dataSourceId": "{DATA_SOURCE_ID}"}'
```

Clear the assignment with `DELETE /connection-limit-monitoring/{PERMISSION_ID}`.

AIIDA monitors only active permissions with an assigned data source.

### Violation Notifications

AIIDA can send an email when a violation starts and when the measured power returns within the limits.
To send emails, two settings are required:

- The AIIDA instance has a [mail server configured](../1-running/OPERATION.md#email-notifications).
- The user sets a contact email in the account settings.

The email contains the time, the measured power, and the allowed limits.
AIIDA waits for the recovery hold before it ends a violation.
This hold prevents many emails when the power oscillates around a limit.
See the [operation](../1-running/OPERATION.md#email-notifications) page for the hold and the detection settings.

## GUI

The Connection Monitor shows the limits of a permission and highlights violations.
The AIIDA user opens it from the permission details.

The user selects a limit permission and a time range.
By default, the range is one day before to one day after now.
Upcoming limits are therefore visible.

The chart shows the minimum and the maximum limit as lines.
The chart highlights violations below the minimum or above the maximum.
A list below the chart shows each violation with its start, end, and power.

![Screenshot of the connection limit GUI](../images/integration/limits/limit-ui.png)

## Related Documentation

- [Data Needs](../1-running/data-need.md)
- [Permissions](../1-running/permission.md)
- [Inbound Data Source](../1-running/data-sources/mqtt/inbound/inbound-data-source.md)
- [Inbound Provisioning](inbound-provisioning.md)
- [Inbound Forwarding](inbound-forwarding.md)
- [Acknowledgements](acknowledgements.md)
- [Min-Max Envelope](https://architecture.eddie.energy/framework/2-integrating/messages/cim/min-max-envelope.html)
