--  SPDX-FileCopyrightText: 2024-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
--  SPDX-License-Identifier: Apache-2.0

INSERT INTO public.aiida_local_data_need(data_need_id,
                                         name,
                                         policy_link,
                                         purpose,
                                         transmission_schedule,
                                         type)
VALUES ('6609a9b3-0718-4082-935d-6a98c0f8c5a2',
        'FUTURE_NEAR_REALTIME_DATA_OUTBOUND',
        'https://example.com/toc',
        'purpose',
        '*/5 * * * * *',
        'outbound-aiida');

INSERT INTO public.aiida_local_data_need_assets(data_need_id, asset)
VALUES ('6609a9b3-0718-4082-935d-6a98c0f8c5a2', 'CONNECTION_AGREEMENT_POINT');

INSERT INTO public.data_source (id, user_id, asset, country_code, enabled, icon, name, type)
VALUES ('5609a9b3-0718-4082-935d-6a98c0f8c5a2',
        'b69f9bc2-e16c-4de4-8c3e-00d219dcd819',
        'CONNECTION_AGREEMENT_POINT',
        'AT',
        TRUE,
        'METER',
        'simulation',
        'SIMULATION');

INSERT INTO public.data_source_interval (id, polling_interval)
VALUES ('5609a9b3-0718-4082-935d-6a98c0f8c5a2', 5);

INSERT INTO public.permission (permission_id,
                               eddie_id,
                               data_need_id,
                               access_token,
                               connection_id,
                               expiration_time,
                               grant_time,
                               handshake_url,
                               revoke_time,
                               service_name,
                               display_name,
                               eddie_coding_scheme,
                               start_time,
                               status,
                               user_id,
                               data_source_id,
                               type,
                               transmission_enabled)
VALUES ('7609a9b3-0718-4082-935d-6a98c0f8c5a2',
        '9609a9b3-0718-4082-935d-6a98c0f8c5a2',
        '6609a9b3-0718-4082-935d-6a98c0f8c5a2',
        'accessToken', 'TEST2',
        '2023-09-19 03:47:20.650669 +00:00',
        '2023-09-13 08:52:20.650679 +00:00',
        'https://fake-handshake.com',
        NULL,
        'Test IntelliJ2',
        'Test IntelliJ2',
        'NAT',
        '2023-09-14 12:39:00.650669 +00:00',
        'ACCEPTED', 'b69f9bc2-e16c-4de4-8c3e-00d219dcd819',
        '5609a9b3-0718-4082-935d-6a98c0f8c5a2',
        'outbound',
        TRUE),
       ('8609a9b3-0718-4082-935d-6a98c0f8c5a2',
        '9609a9b3-0718-4082-935d-6a98c0f8c5a2',
        '6609a9b3-0718-4082-935d-6a98c0f8c5a2',
        'accessToken',
        'NewAiidaRandomConnectionId',
        '2023-09-30 13:39:52.610385 +00:00',
        '2023-09-20 13:39:42.610389 +00:00',
        'https://fake-handshake.com',
        NULL,
        'My NewAIIDA Test Service',
        'My NewAIIDA Test Service',
        'NAT',
        '2023-09-20 13:39:42.610385 +00:00',
        'ACCEPTED',
        'b69f9bc2-e16c-4de4-8c3e-00d219dcd819',
        '5609a9b3-0718-4082-935d-6a98c0f8c5a2',
        'outbound',
        TRUE);

INSERT INTO public.mqtt_streaming_config (permission_id,
                                          password,
                                          server_uri,
                                          data_topic,
                                          status_topic,
                                          command_topic)
VALUES ('7609a9b3-0718-4082-935d-6a98c0f8c5a2',
        'password',
        'tcp://localhost:1883',
        'aiida/v1/7609a9b3-0718-4082-935d-6a98c0f8c5a2/data/outbound/+',
        'aiida/v1/7609a9b3-0718-4082-935d-6a98c0f8c5a2/status',
        'aiida/v1/7609a9b3-0718-4082-935d-6a98c0f8c5a2/command/+'),
       ('8609a9b3-0718-4082-935d-6a98c0f8c5a2',
        'password',
        'tcp://localhost:1883',
        'aiida/v1/8609a9b3-0718-4082-935d-6a98c0f8c5a2/data/outbound/+',
        'aiida/v1/8609a9b3-0718-4082-935d-6a98c0f8c5a2/status',
        'aiida/v1/8609a9b3-0718-4082-935d-6a98c0f8c5a2/command/+');
