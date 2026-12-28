# Flexible Connection Agreements

A flexible connection agreement (FCA) is an agreement between a customer and a network operator.
It lets the customer connect more flexible power than the fixed grid capacity, within limits that the operator can change.
AIIDA supports this use case with the features described in [Connection Limits](connection-limits.md).
See the [INSIEME reference model](https://architecture.insieme.energy/reference-models/regulated-domain/T4-4_01-flexible-connection-agreements/T4-4_01-flexible-connection-agreements.html) for the FCA concept.

## Context Awareness

The eligible party (EP) marks a permission request as part of an FCA.
The EP adds `FLEXIBLE-CONNECTION-AGREEMENT` to the `contexts` field of the data need.
See [Data Needs](../1-running/data-need.md).

```json
{
  "type": "inbound-aiida",
  "schemas": ["MIN-MAX-ENVELOPE-CIM-V1-12"],
  "contexts": ["FLEXIBLE-CONNECTION-AGREEMENT"]
}
```

This context makes AIIDA apply the FCA-specific behavior described on this page.
Without the context, AIIDA treats the permission as a regular connection limit permission.

## Connection Agreement Point

AIIDA links the permissions of an FCA by the physical meter ID.
The EP passes the meter ID with the permission request using the `meter-id` button attribute.
See the [EDDIE button](https://architecture.eddie.energy/framework/1-running/eddie-button/eddie-button.html).

The meter ID is optional.
If it is absent, AIIDA cannot link the permissions and skips the checks below.

## FCA Permissions

An FCA can use two permissions in AIIDA:

- An inbound permission. The EP sends the min-max envelopes that define the limits.
- An outbound permission. The AIIDA user shares the measured power with the EP.

AIIDA allows at most one active inbound and one active outbound FCA permission per meter ID.
AIIDA rejects a second permission for the same meter ID and direction.
It marks the request as unfulfillable and shows an error.

FCA permissions show an `FCA` badge in the permissions list.

![Screenshot of FCA badge in permissions list](../images/integration/fca/fca-badge.png)

## Data Source Selection

When the AIIDA user accepts the outbound FCA permission, they select the data source that sends the measured power.
If the permission has a meter ID, AIIDA lists only the data sources with that meter ID.
This helps the user select the correct data source.

See [Permissions](../1-running/permission.md) and [Data Sources](../1-running/data-sources/data-sources.md).

## Process

The following diagram shows the FCA process.

![Sequence diagram visualizing the FCA processes](../diagrams/fca-sequence-diagram.png)

## Related Features

An FCA uses these connection limit features:

- [Defaults](connection-limits.md#defaults): a fallback limit while no envelope arrived.
- [Provisioning](connection-limits.md#provisioning): how the AIIDA user retrieves the limit messages.
- [Inbound message format](connection-limits.md#inbound-message-format): deliver envelopes as CIM or OpenADR.
- [Effective Limits](connection-limits.md#effective-limits): how AIIDA computes the limits that apply.
- [Monitoring](connection-limits.md#monitoring-and-violations): how the AIIDA user detects violations and receives notifications.

## Related Documentation

- [Connection Limits](connection-limits.md)
- [Data Needs](../1-running/data-need.md)
- [Permissions](../1-running/permission.md)
- [Data Sources](../1-running/data-sources/data-sources.md)
- [EDDIE button](https://architecture.eddie.energy/framework/1-running/eddie-button/eddie-button.html)
- [INSIEME FCA reference model](https://architecture.insieme.energy/reference-models/regulated-domain/T4-4_01-flexible-connection-agreements/T4-4_01-flexible-connection-agreements.html)
