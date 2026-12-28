--  SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
--  SPDX-License-Identifier: Apache-2.0

-- CIM coding scheme of the EDDIE framework, received during the handshake.
ALTER TABLE permission
    ADD COLUMN eddie_coding_scheme TEXT;

-- Unknown for permissions accepted before EDDIE sent its coding scheme, assume Austria
UPDATE permission
SET eddie_coding_scheme = 'NAT';

ALTER TABLE permission
    ALTER COLUMN eddie_coding_scheme SET NOT NULL;
