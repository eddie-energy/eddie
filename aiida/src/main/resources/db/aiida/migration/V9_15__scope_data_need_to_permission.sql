--  SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
--  SPDX-License-Identifier: Apache-2.0

-- Each permission stores its own copy of the data need instead of sharing one row per EDDIE data need id.
-- Existing data needs are copied once per permission, using the permission id as the id of the copy.
-- Data needs without a permission are removed.

-- Remove the constraints that rely on the data need id being unique
ALTER TABLE permission
    DROP CONSTRAINT permission_data_need_id_fkey;
ALTER TABLE aiida_local_data_need_data_tags
    DROP CONSTRAINT aiida_local_data_need_data_tags_data_need_id_fkey,
    DROP CONSTRAINT aiida_local_data_need_data_tags_pkey;
ALTER TABLE aiida_local_data_need_schemas
    DROP CONSTRAINT aiida_local_data_need_schemas_data_need_id_fkey,
    DROP CONSTRAINT aiida_local_data_need_schemas_pkey;
ALTER TABLE aiida_local_data_need_permission_commands
    DROP CONSTRAINT aiida_local_data_need_permission_commands_data_need_id_fkey,
    DROP CONSTRAINT aiida_local_data_need_permission_commands_pkey;
ALTER TABLE aiida_local_data_need_contexts
    DROP CONSTRAINT aiida_local_data_need_contexts_data_need_id_fkey,
    DROP CONSTRAINT aiida_local_data_need_contexts_pkey;
ALTER TABLE aiida_local_data_need_assets
    DROP CONSTRAINT aiida_local_data_need_assets_data_need_id_fkey,
    DROP CONSTRAINT aiida_local_data_need_assets_pkey;
ALTER TABLE aiida_local_data_need
    DROP CONSTRAINT aiida_local_data_need_pkey;

-- Copy the data needs once per permission
ALTER TABLE aiida_local_data_need
    ADD COLUMN id uuid;

INSERT INTO aiida_local_data_need (id, data_need_id, type, name, purpose, policy_link, transmission_schedule,
                                   acknowledgement_required)
SELECT p.permission_id,
       dn.data_need_id,
       dn.type,
       dn.name,
       dn.purpose,
       dn.policy_link,
       dn.transmission_schedule,
       dn.acknowledgement_required
FROM permission p
         JOIN aiida_local_data_need dn ON dn.data_need_id = p.data_need_id
WHERE dn.id IS NULL;

-- Copy the values of the subtables once per permission
ALTER TABLE aiida_local_data_need_data_tags
    ADD COLUMN aiida_local_data_need_id uuid;
INSERT INTO aiida_local_data_need_data_tags (aiida_local_data_need_id, data_need_id, data_tag)
SELECT p.permission_id, s.data_need_id, s.data_tag
FROM permission p
         JOIN aiida_local_data_need_data_tags s ON s.data_need_id = p.data_need_id
WHERE s.aiida_local_data_need_id IS NULL;
DELETE
FROM aiida_local_data_need_data_tags
WHERE aiida_local_data_need_id IS NULL;

ALTER TABLE aiida_local_data_need_schemas
    ADD COLUMN aiida_local_data_need_id uuid;
INSERT INTO aiida_local_data_need_schemas (aiida_local_data_need_id, data_need_id, schema)
SELECT p.permission_id, s.data_need_id, s.schema
FROM permission p
         JOIN aiida_local_data_need_schemas s ON s.data_need_id = p.data_need_id
WHERE s.aiida_local_data_need_id IS NULL;
DELETE
FROM aiida_local_data_need_schemas
WHERE aiida_local_data_need_id IS NULL;

ALTER TABLE aiida_local_data_need_permission_commands
    ADD COLUMN aiida_local_data_need_id uuid;
INSERT INTO aiida_local_data_need_permission_commands (aiida_local_data_need_id, data_need_id, permission_command)
SELECT p.permission_id, s.data_need_id, s.permission_command
FROM permission p
         JOIN aiida_local_data_need_permission_commands s ON s.data_need_id = p.data_need_id
WHERE s.aiida_local_data_need_id IS NULL;
DELETE
FROM aiida_local_data_need_permission_commands
WHERE aiida_local_data_need_id IS NULL;

ALTER TABLE aiida_local_data_need_contexts
    ADD COLUMN aiida_local_data_need_id uuid;
INSERT INTO aiida_local_data_need_contexts (aiida_local_data_need_id, data_need_id, context)
SELECT p.permission_id, s.data_need_id, s.context
FROM permission p
         JOIN aiida_local_data_need_contexts s ON s.data_need_id = p.data_need_id
WHERE s.aiida_local_data_need_id IS NULL;
DELETE
FROM aiida_local_data_need_contexts
WHERE aiida_local_data_need_id IS NULL;

ALTER TABLE aiida_local_data_need_assets
    ADD COLUMN aiida_local_data_need_id uuid;
INSERT INTO aiida_local_data_need_assets (aiida_local_data_need_id, data_need_id, asset)
SELECT p.permission_id, s.data_need_id, s.asset
FROM permission p
         JOIN aiida_local_data_need_assets s ON s.data_need_id = p.data_need_id
WHERE s.aiida_local_data_need_id IS NULL;
DELETE
FROM aiida_local_data_need_assets
WHERE aiida_local_data_need_id IS NULL;

-- Remove the shared data needs
DELETE
FROM aiida_local_data_need
WHERE id IS NULL;

ALTER TABLE aiida_local_data_need
    ALTER COLUMN id SET NOT NULL,
    ADD PRIMARY KEY (id);

-- Key the subtables by the copied data need
ALTER TABLE aiida_local_data_need_data_tags
    DROP COLUMN data_need_id,
    ALTER COLUMN aiida_local_data_need_id SET NOT NULL,
    ADD PRIMARY KEY (aiida_local_data_need_id, data_tag),
    ADD FOREIGN KEY (aiida_local_data_need_id) REFERENCES aiida_local_data_need (id);
ALTER TABLE aiida_local_data_need_schemas
    DROP COLUMN data_need_id,
    ALTER COLUMN aiida_local_data_need_id SET NOT NULL,
    ADD PRIMARY KEY (aiida_local_data_need_id, schema),
    ADD FOREIGN KEY (aiida_local_data_need_id) REFERENCES aiida_local_data_need (id);
ALTER TABLE aiida_local_data_need_permission_commands
    DROP COLUMN data_need_id,
    ALTER COLUMN aiida_local_data_need_id SET NOT NULL,
    ADD PRIMARY KEY (aiida_local_data_need_id, permission_command),
    ADD FOREIGN KEY (aiida_local_data_need_id) REFERENCES aiida_local_data_need (id);
ALTER TABLE aiida_local_data_need_contexts
    DROP COLUMN data_need_id,
    ALTER COLUMN aiida_local_data_need_id SET NOT NULL,
    ADD PRIMARY KEY (aiida_local_data_need_id, context),
    ADD FOREIGN KEY (aiida_local_data_need_id) REFERENCES aiida_local_data_need (id);
ALTER TABLE aiida_local_data_need_assets
    DROP COLUMN data_need_id,
    ALTER COLUMN aiida_local_data_need_id SET NOT NULL,
    ADD PRIMARY KEY (aiida_local_data_need_id, asset),
    ADD FOREIGN KEY (aiida_local_data_need_id) REFERENCES aiida_local_data_need (id);

--  SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
--  SPDX-License-Identifier: Apache-2.0

-- Reference the copied data need from its permission
ALTER TABLE permission
    ADD COLUMN aiida_local_data_need_id uuid;

UPDATE permission
SET aiida_local_data_need_id = permission_id;

ALTER TABLE permission
    DROP COLUMN data_need_id,
    ALTER COLUMN aiida_local_data_need_id SET NOT NULL,
    ADD UNIQUE (aiida_local_data_need_id),
    ADD FOREIGN KEY (aiida_local_data_need_id) REFERENCES aiida_local_data_need (id);
