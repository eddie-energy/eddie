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

- the status of the permission request as [permission market documents](../messages/cim/permission-market-documents.md),
- the participation of the metering point in the CESU as an [energy sharing reference data market document](../messages/cim/energy-sharing-reference-data-market-documents.md),
- the metered data of the metering point as [validated historical data market documents](../messages/cim/validated-historical-data-market-documents.md).

To remove the metering point from the CESU, the eligible party terminates the permission request.
The final customer can remove it by revoking the permission at the permission administrator.

The [CIM messages](#cim-messages) section shows these processes and the exchanged documents as a sequence diagram.

## Supported region connectors

| Country | Region connector | Details                                                                                               |
|---------|------------------|-------------------------------------------------------------------------------------------------------|
| Austria | EDA              | [Energy communities](../../1-running/region-connectors/region-connector-at-eda.md#energy-communities) |

The linked region connector page describes which energy sharing functions are available, how to configure the region connector and what to consider in that country.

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

Embed the EDDIE button in your application as described on the [EDDIE button](../../1-running/eddie-button/eddie-button.md) page, and set `data-need-id` to the ID of your CESU data need.
That page also describes all attributes, events and styling options.

<!-- prettier-ignore -->
```html
<eddie-connect-button
  connection-id="1"
  data-need-id="3dd39c06-253e-4c95-a255-e3eefc69f613"
></eddie-connect-button>
```

> [!NOTE]
> A permission request can contain only one CESU data need.
> The button passes the participation factor and energy direction of this data need to the region connector.

## CIM messages

The following documents are exchanged for energy sharing.
The [message flow](../messages/messages.md#message-flow) page describes how messages are exchanged in general.

| #   | Document                                                                                                           | Direction               | When                                                                 |
|-----|--------------------------------------------------------------------------------------------------------------------|-------------------------|----------------------------------------------------------------------|
| (1) | [Permission market document](../messages/cim/permission-market-documents.md)                                       | EDDIE to eligible party | On every status change of the permission request                     |
| (2) | [Energy sharing reference data market document](../messages/cim/energy-sharing-reference-data-market-documents.md) | EDDIE to eligible party | Announces the participation factor of the metering point in the CESU |
| (3) | [Validated historical data market document](../messages/cim/validated-historical-data-market-documents.md)         | EDDIE to eligible party | When metered data of the metering point is available                 |
| (4) | [Termination document](../messages/cim/permission-market-documents.md#termination-documents)                       | Eligible party to EDDIE | To remove the metering point from the CESU                           |

To parse the documents, use the [client libraries](../messages/cim/client-libraries.md).

The following diagram shows the three processes EDDIE supports for energy sharing and where each document of the table is sent:

- **Join:** the CESU operator adds a metering point to the CESU, with the final customer's consent.
- **Removal by the CESU operator:** the eligible party terminates the permission request.
- **Removal by the final customer:** the final customer revokes the permission at the permission administrator.

```mermaid
sequenceDiagram
    actor FC as Final customer
    participant EP as Eligible party (CESU operator)
    participant E as EDDIE (region connector)
    participant PA as Permission administrator

    Note over FC,PA: Join: add a metering point to the CESU
    FC->>EP: Opens the eligible party application
    EP->>FC: Shows the EDDIE button for the CESU data need
    FC->>E: Enters the metering point (and energy direction and participation factor, if not preset)
    E->>PA: Requests to add the metering point to the CESU
    PA->>FC: Asks for consent
    FC->>PA: Accepts or rejects
    PA-->>E: Answers the request
    E-->>EP: Permission market document (accepted or rejected) (1)
    E-->>EP: Energy sharing reference data market document (2)
    E-->>EP: Validated historical data market documents (3)

    Note over FC,PA: Removal by the CESU operator
    EP->>E: Termination document (4)
    E->>PA: Requests to remove the metering point from the CESU
    E-->>EP: Permission market document (terminated) (1)

    Note over FC,PA: Removal by the final customer
    FC->>PA: Revokes the permission
    PA-->>E: Notifies about the revocation
    E-->>EP: Permission market document (revoked) (1)
```

## Outbound connector topics

The [outbound connectors](../../1-running/outbound-connectors/outbound-connectors.md) deliver the documents to the eligible party and receive its termination documents.
`<eddie-id>` is the EDDIE ID configured for the outbound connector.

::: code-group

```text [Kafka]
ep.<eddie-id>.cim_0_82.permission-md
ep.<eddie-id>.cim_1_12.energy-sharing-reference-data-md
ep.<eddie-id>.cim_1_12.validated-historical-data-md
fw.<eddie-id>.cim_0_82.termination-md
```

```text [AMQP]
ep.<eddie-id>.cim_0_82.permission-md
ep.<eddie-id>.cim_1_12.energy-sharing-reference-data-md
ep.<eddie-id>.cim_1_12.validated-historical-data-md
fw.<eddie-id>.cim_0_82.termination-md
```

```text [REST]
/cim_0_82/permission-md                       cim-permission-md:read
/cim_1_12/energy-sharing-reference-data-md    cim-energy-sharing-reference-data-md:read
/cim_1_12/validated-historical-data-md        cim-validated-historical-data-md:read
/cim_0_82/termination-md                      cim-termination-md:write
```

:::

The REST tab lists each endpoint with the scope it requires.
Use validated historical data in CIM v1.12, because older CIM versions don't carry the energy community related data.
All topics, endpoints and their configuration are listed on the [Kafka](../../1-running/outbound-connectors/outbound-connector-kafka.md#topology), [AMQP](../../1-running/outbound-connectors/outbound-connector-amqp.md#topology) and [REST](../../1-running/outbound-connectors/outbound-connector-rest.md#scopes) pages.

## Further information and references

### Legislation

- [Directive (EU) 2019/944](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32019L0944) on common rules for the internal market for electricity, which defines energy sharing, active customers and citizen energy communities
- [Directive (EU) 2018/2001](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32018L2001) on the promotion of the use of energy from renewable sources, which defines renewable energy communities
- [Implementing Regulation (EU) 2023/1162](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32023R1162) on interoperability requirements for access to metering and consumption data

### Related pages

- [Data needs](../data-needs.md)
- [Permission requests](../permission-requests.md)
- [EDDIE button](../../1-running/eddie-button/eddie-button.md)
- [Region connectors](../../1-running/region-connectors/region-connectors.md)
- [Energy sharing reference data market documents](../messages/cim/energy-sharing-reference-data-market-documents.md)
- [Outbound connectors](../../1-running/outbound-connectors/outbound-connectors.md)
