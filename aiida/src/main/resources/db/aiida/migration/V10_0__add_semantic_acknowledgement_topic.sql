--  SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
--  SPDX-License-Identifier: Apache-2.0

ALTER TABLE data_source_mqtt_inbound_provisioning
    ADD COLUMN semantic_acknowledgement_mqtt_acl_id bigint UNIQUE REFERENCES data_source_mqtt_acl (id);

INSERT INTO data_source_mqtt_acl (acl_type, action, topic, username)
SELECT 'ALLOW', 'PUBLISH', data_acl.topic || '/semantic-acknowledgement', data_acl.username
FROM data_source_mqtt_inbound_provisioning provisioning
         JOIN data_source_mqtt_acl data_acl ON data_acl.id = provisioning.mqtt_acl_id;

UPDATE data_source_mqtt_inbound_provisioning provisioning
SET semantic_acknowledgement_mqtt_acl_id = acknowledgement_acl.id FROM data_source_mqtt_acl data_acl,
     data_source_mqtt_acl acknowledgement_acl
WHERE data_acl.id = provisioning.mqtt_acl_id
  AND acknowledgement_acl.username = data_acl.username
  AND acknowledgement_acl.topic = data_acl.topic || '/semantic-acknowledgement';

ALTER TABLE data_source_mqtt_inbound_provisioning
    ALTER COLUMN semantic_acknowledgement_mqtt_acl_id SET NOT NULL;
