# Inbound Provisioning

AIIDA stores every record that it receives through an [inbound permission](../1-running/data-sources/mqtt/inbound/inbound-data-source.md).
Provisioning defines how AIIDA makes the latest record available to an external system.
This could be an energy management system (EMS) or IOT device.

The AIIDA user selects a provisioning mode supported by their system in the permission details.

## Configure Provisioning

1. Open the "Permissions" section.
2. Open the details of the inbound permission.
3. Select **Configure Provisioning**.
4. Select a provisioning mode.
5. For an MQTT mode, enter the connection data.
6. Save the configuration.

![Configure provisioning for an inbound permission](../images/data-sources/mqtt/inbound/img-inbound-provisioning-configuration.png)

The permission details show the active mode and, for MQTT, the connection data.
AIIDA does not show the MQTT password again.

![Provisioning information in the inbound permission details](../images/data-sources/mqtt/inbound/img-inbound-provisioning-details.png)

## Provisioning Modes

| Mode             | Retrieval method                                                                          |
|------------------|-------------------------------------------------------------------------------------------|
| `NONE`           | AIIDA does not publish any records.                                                       |
| `REST_API_TOKEN` | The client retrieves the latest record through REST with an API key in a query parameter. |
| `REST_BEARER`    | The client retrieves the latest record through REST with an API key in a request header.  |
| `MQTT_CLIENT`    | AIIDA publishes the latest record to an external MQTT broker.                             |
| `MQTT_SERVER`    | AIIDA publishes the latest record to the MQTT broker that AIIDA manages.                  |

### REST Modes

The REST modes return the latest record of the permission from an API endpoint.
- `{AIIDA_URL}` is the base URL of the AIIDA instance, for example `http://192.168.0.12`.
- `{PERMISSION_ID}` is the ID of the inbound permission.
- `{API_KEY}` is the API key that AIIDA shows in the UI.

REST API Token:

```bash
curl {AIIDA_URL}/inbound/latest/{PERMISSION_ID}?apiKey={API_KEY}
```

REST Bearer:

```bash
curl {AIIDA_URL}/inbound/latest/{PERMISSION_ID} \
  --header "X-API-Key: {API_KEY}"
```

### MQTT Modes

For MQTT Client, the client supplies the host, username, password, and topic.
AIIDA connects to that broker and publishes each inbound record to the topic.

For MQTT Server, AIIDA supplies the host, username, password, and topic.
The client uses these credentials to subscribe to the topic.
Save the password when AIIDA shows it.
AIIDA stores only a hash and cannot show the password again.

### Semantic Acknowledgements

For connection-limit permissions that request acknowledgements, an EMS can report whether it accepted or rejected a
provisioned document. The acknowledgement identifies the original document by permission ID, market-document mRID, and
revision number. Not sending an acknowledgement is allowed and leaves the outcome unknown.

For REST provisioning, post the result using the same API key that is used to retrieve inbound data:

```http
POST /inbound/{PERMISSION_ID}/semantic-acknowledgements
X-API-Key: {API_KEY}
Content-Type: application/json
```

For MQTT provisioning, publish the same JSON document to the `semanticAcknowledgementTopic` returned with the MQTT
connection details. The original provisioned MinMaxEnvelope is not modified.

```json
{
  "permissionId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "documentId": "connection-limit-document-1",
  "revisionNumber": 2,
  "status": "ACCEPTED",
  "reason": null
}
```

The currently supported statuses are `ACCEPTED` and `REJECTED`. The semantic acknowledgement is separate from the
acknowledgement that AIIDA sends to the eligible party after AIIDA itself processes an inbound document. AIIDA validates
semantic acknowledgements and forwards them directly to EDDIE without persisting them. It uses the permission's
acknowledgement connection and the dedicated
`acknowledgement/semantic-acknowledgement` topic path; consumers must tolerate duplicate MQTT deliveries.

## Record Format

The REST modes return a record with the following fields:

| Field           | Description                                    |
|-----------------|------------------------------------------------|
| `timestamp`     | Time at which AIIDA received the record.       |
| `userId`        | ID of the AIIDA user that owns the permission. |
| `dataSourceId`  | ID of the inbound data source.                 |
| `asset`         | Asset of the record.                           |
| `meterId`       | Meter ID of the record.                        |
| `operatorId`    | Operator ID of the record.                     |
| `schema`        | Schema of the payload.                         |
| `messageFormat` | Format of the payload.                         |
| `payload`       | Data of the record.                            |

### Example Response

```json
{
  "timestamp": "2025-10-16T11:39:37.495Z",
  "userId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "dataSourceId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "asset": "CONNECTION-AGREEMENT-POINT",
  "meterId": "123456789",
  "operatorId": "123456789",
  "schema": "MIN-MAX-ENVELOPE-CIM-V1-12",
  "messageFormat": "CIM_1_12",
  "payload": "{\"MessageDocumentHeader\":{..."
}
```

## Rotate Credentials

The permission details allow the AIIDA user to rotate the REST API key and the MQTT Server password.
AIIDA shows the new credential one time.
The old credential stops working immediately.

## Related Documentation

- [Inbound Data Source](../1-running/data-sources/mqtt/inbound/inbound-data-source.md)
- [Inbound Forwarding](inbound-forwarding.md)
- [Permissions](../1-running/permission.md)
