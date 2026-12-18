# Energy Sharing

This page shows how an eligible party that operates a Collective Energy Sharing Unit (CESU), such as an energy community, manages its members' metering points with EDDIE.
It lists the steps to set up and integrate EDDIE for this use case and links the general pages for details.

## How EDDIE enables energy sharing

Energy sharing is the self-consumption of renewable energy that is generated or stored by a facility the participants own, lease or rent, either on their own sites or offsite.
A CESU groups the metering points that share this energy.
The CESU operator organises the settlement and billing of the CESU.

With EDDIE, the CESU operator acts as the eligible party.
It asks a final customer to add a metering point to an existing CESU by creating a [permission request](../permission-requests.md) for a [CESU data need](../data-needs.md#cesujoinrequestdataneed).
The final customer starts the request with the [EDDIE button](../../1-running/eddie-button/eddie-button.md) in the eligible party's application.
The region connector sends the request to the permission administrator, where the final customer gives consent.

Once the metering point has joined the CESU, the eligible party receives:

- the status of the permission request as [connection status messages](../messages/agnostic.md#connection-status-messages) and [permission market documents](../messages/cim/permission-market-documents.md),
- the participation of the metering point in the CESU as an [energy sharing reference data market document](../messages/cim/energy-sharing-reference-data-market-documents.md),
- the metered data of the metering point as [validated historical data market documents](../messages/cim/validated-historical-data-market-documents.md).

To remove the metering point from the CESU, the eligible party terminates the permission request.
The final customer can remove it by revoking the permission at the permission administrator.

The following diagram shows the three processes EDDIE supports for energy sharing:

1. **Join:** the CESU operator adds a metering point to the CESU, with the final customer's consent.
2. **Removal by the CESU operator:** the eligible party terminates the permission request.
3. **Removal by the final customer:** the final customer revokes the permission at the permission administrator.

```mermaid
sequenceDiagram
    actor FC as Final customer
    participant EP as Eligible party (CESU operator)
    participant E as EDDIE (region connector)
    participant PA as Permission administrator

    Note over FC,PA: 1. Join: add a metering point to the CESU
    FC->>EP: Opens the eligible party application
    EP->>FC: Shows the EDDIE button for the CESU data need
    FC->>E: Enters the metering point (and energy direction and participation factor, if not preset)
    E->>PA: Requests to add the metering point to the CESU
    PA->>FC: Asks for consent
    FC->>PA: Accepts or rejects
    PA-->>E: Answers the request
    E-->>EP: Status messages (accepted or rejected)
    E-->>EP: Energy sharing reference data market document
    E-->>EP: Validated historical data market documents

    Note over FC,PA: 2. Removal by the CESU operator
    EP->>E: Termination document
    E->>PA: Requests to remove the metering point from the CESU
    E-->>EP: Status messages (terminated)

    Note over FC,PA: 3. Removal by the final customer
    FC->>PA: Revokes the permission
    PA-->>E: Notifies about the revocation
    E-->>EP: Status messages (revoked)
```

## Create a CESU data need

A permission request for energy sharing needs a data need of type `cesu-join-request`.
Create it like any other data need, either in the data needs file or in the database, as described in [data need configuration](../data-needs.md#data-need-configuration).

| Attribute             | Required | Description                                                                                       |
|-----------------------|----------|---------------------------------------------------------------------------------------------------|
| `minGranularity`      | yes      | Lowest granularity of the metered data, for example `PT15M`.                                      |
| `maxGranularity`      | yes      | Highest granularity of the metered data, for example `P1D`.                                       |
| `participationFactor` | no       | Factor between `1` and `100` with which the metering point participates in the CESU.              |
| `energyDirection`     | no       | `CONSUMPTION` or `PRODUCTION`: whether the metering point consumes or produces energy in the CESU. |

The common attributes of all data needs, such as `id`, `name` and `purpose`, are described on the [data needs](../data-needs.md) page.

If the data need sets `participationFactor` and `energyDirection`, the final customer sees them as fixed values in the EDDIE dialog.
If it leaves them out, the final customer enters them.
The following examples show both variants and are taken from the [example data needs](https://github.com/eddie-energy/eddie/blob/main/data-needs/data-needs.json).

::: code-group

```json [Preset values]
{
  "type": "cesu-join-request",
  "id": "3dd39c06-253e-4c95-a255-e3eefc69f613",
  "name": "CESU Join Request data need",
  "description": "Adds the accounting point of a final customer to a CESU",
  "purpose": "Some purpose",
  "policyLink": "https://example.com/toc",
  "participationFactor": 1,
  "energyDirection": "CONSUMPTION",
  "minGranularity": "PT15M",
  "maxGranularity": "P1D"
}
```

```json [Entered by the final customer]
{
  "type": "cesu-join-request",
  "id": "3dd39c06-253e-4c95-a255-e3eefc69f614",
  "name": "CESU Join Request data need without participation factor and energy direction",
  "description": "Adds the accounting point of a final customer to a CESU",
  "purpose": "Some purpose",
  "policyLink": "https://example.com/toc",
  "minGranularity": "PT15M",
  "maxGranularity": "P1D"
}
```

:::

## Configure the EDDIE button

Embed the [EDDIE button](../../1-running/eddie-button/eddie-button.md) in your application and set `data-need-id` to the ID of your CESU data need.

<!-- prettier-ignore -->
```html
<script
  type="module"
  src="${eddieUrl}/lib/eddie-components.js"></script>
<!-- ... -->
<eddie-connect-button
  connection-id="1"
  data-need-id="3dd39c06-253e-4c95-a255-e3eefc69f613"
></eddie-connect-button>
```

`${eddieUrl}` is the public base URL of your EDDIE instance.
The `connection-id` is generated by your application and identifies the messages that belong to this button, as described on the [EDDIE button](../../1-running/eddie-button/eddie-button.md) page.

> [!NOTE]
> A permission request can contain only one CESU data need.
> The button passes the participation factor and energy direction of this data need to the region connector.

If your application already knows the metering point, pass its ID in the `accounting-point-id` attribute.
The EDDIE dialog then shows this ID as a fixed value, and the final customer doesn't have to enter it.
All other attributes, events and styling options are listed on the [EDDIE button](../../1-running/eddie-button/eddie-button.md) page.

## Supported region connectors

| Region connector                                                    | Country | Granularities  | Energy sharing reference data |
|---------------------------------------------------------------------|---------|----------------|-------------------------------|
| [EDA](../../1-running/region-connectors/region-connector-at-eda.md) | Austria | `PT15M`, `P1D` | yes                           |

The EDA region connector offers the CESU data need only if `region-connector.at.eda.energy-community-id` is set.
For energy communities, `region-connector.at.eda.eligibleparty.id` can be the energy community partner ID.
Both properties are described in the [configuration of the EDA region connector](../../1-running/region-connectors/region-connector-at-eda.md#configuration-of-the-region-connector).

Memberships that were agreed outside EDDIE can be [imported as permission requests](../../1-running/region-connectors/region-connector-at-eda.md#importing-permission-requests).
Other region connectors don't support the CESU data need.

## Reference model implementation

EDDIE implements parts of the collective energy sharing reference model of the INSIEME project.
The following table lists the procedures of the reference model and their status in EDDIE.

> [!WARNING]
> This section shows the current development state and planned work.
> Only procedures marked as **Available** can be used today.
> The status of all other procedures may change.

| #   | Procedure                                                                 | Status in EDDIE                            |
|-----|---------------------------------------------------------------------------|--------------------------------------------|
| 1   | Register a CESU                                                           | Outside EDDIE                              |
| 2   | CESU operator checks if a metering point may join a CESU                  | Outside EDDIE, see note below              |
| 3   | Final customer checks if a metering point may join a CESU                 | Outside EDDIE, see note below              |
| 4   | CESU operator adds a metering point to a CESU, optionally with a share    | **Available**                              |
| 5   | CESU operator shares CESU data of a metering point with an eligible party | Under evaluation                           |
| 6   | CESU operator removes a metering point from a CESU                        | **Available**                              |
| 7   | Final customer removes a metering point from a CESU                       | **Available**                              |
| 8   | Support of short-term flexibility markets                                 | Not yet planned                            |
| 9   | Energy management with or without flexibility provision                   | Not yet planned                            |
| 10  | Flexibility verification and settlement                                   | Not yet planned                            |
| 11a | Self-consumption information without CESU intervention                    | Under evaluation                           |
| 11b | Self-consumption information from dynamic allocation                      | In progress                                |
| 12  | CESU internal settlement                                                  | Under evaluation                           |
| 13  | Direct access of a CESU member to its own data                            | **Available** as validated historical data |
| 14  | Change the allocation mechanism of a CESU                                 | Planned                                    |
| 15  | Company qualification for flexibility markets                             | Outside EDDIE                              |
| 16  | Asset qualification for flexibility markets                               | Not yet planned                            |

> [!NOTE]
> In Austria, the grid operator answers whether a metering point may join an energy community (procedures 2 and 3) with a proximity check ("Nahebereichsauskunft").
> By law (§70 Abs 6 Z4 ElWG), the grid operator has to give this information within 14 days.
> The official Austrian guides describe the check for each type of community:
> [renewable energy community (EEG)](https://energiegemeinschaften.gv.at/eeg-erste-ueberlegungen-konzept/),
> [citizen energy community (BEG)](https://energiegemeinschaften.gv.at/beg-erste-ueberlegungen-konzept/) and
> [peer-to-peer contract](https://energiegemeinschaften.gv.at/1-teilnahmekreis-von-peer-to-peer-vertraegen/).

The roles of the reference model map to EDDIE as follows:

| Reference model                                      | EDDIE                                                                                                                               |
|------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------|
| CESU operator                                        | Eligible party that integrates EDDIE                                                                                                |
| Final customer, CESU member                          | Final customer who uses the [EDDIE button](../../1-running/eddie-button/eddie-button.md)                                            |
| Permission administrator, metered data administrator | Permission administrator and metered data administrator, reached through the region connector                                       |
| Share of the energy allocation                       | `participationFactor` and `energyDirection` of the [CESU data need](#create-a-cesu-data-need)                                       |
| Adding a metering point (procedure 4)                | Permission request for the CESU data need                                                                                           |
| Removal by the CESU operator (procedure 6)           | [Termination](../messages/cim/permission-market-documents.md#termination-documents) of the permission request by the eligible party |
| Removal by the final customer (procedure 7)          | Revocation of the permission by the final customer, reported as status `REVOKED`                                                    |
