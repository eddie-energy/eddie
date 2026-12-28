// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.repositories;

import energy.eddie.aiida.models.connectionlimit.ConnectionLimit;
import energy.eddie.aiida.models.permission.InboundPermission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {"spring.jpa.hibernate.ddl-auto=create"})
@Testcontainers
class ConnectionLimitRepositoryIntegrationTest {
    private static final String TIMESCALEDB_IMAGE = "timescale/timescaledb:latest-pg17";
    private static final String TIMESCALEDB_CREATE_AIIDA_DB_AND_EMQX_USER_FILE = "timescaledb/create-aiida-db-and-emqx-user.sql";
    private static final String TIMESCALEDB_CONTAINER_PATH = "/docker-entrypoint-initdb.d/create-aiida-db-and-emqx-user.sql";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer timescale =
            new PostgreSQLContainer(DockerImageName.parse(TIMESCALEDB_IMAGE)
                                                   .asCompatibleSubstituteFor("postgres"))
                    .withCopyFileToContainer(
                            MountableFile.forClasspathResource(TIMESCALEDB_CREATE_AIIDA_DB_AND_EMQX_USER_FILE),
                            TIMESCALEDB_CONTAINER_PATH
                    );

    private static final UUID USER_A = UUID.fromString("b8fac77d-75d9-4ebe-9f3d-b64ffb43ea00");
    private static final UUID USER_B = UUID.fromString("e4b6d77a-1d35-4bf2-bc2e-eaf0f5a5757d");
    private static final UUID PERMISSION_A1 = UUID.fromString("c7bca673-ef90-4f47-a6f6-42d0b47bb109");
    private static final UUID PERMISSION_A2 = UUID.fromString("7c981f8f-a3f0-4c59-aa43-185958758b50");
    private static final UUID PERMISSION_A3 = UUID.fromString("5298bfa2-fb44-4f84-b95f-c2a5af76844d");
    private static final UUID PERMISSION_B1 = UUID.fromString("752f0e41-0cea-4a3e-a1ee-8f12f27f7d8e");
    private static final UUID DATA_NEED_ID = UUID.fromString("f6d2054e-174d-4637-ae8b-cfdb205f462a");
    private static final String METER_1 = "meter-1";
    private static final String METER_2 = "meter-2";

    @Autowired
    private ConnectionLimitRepository connectionLimitRepository;
    @Autowired
    private PermissionRepository permissionRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        savePermission(PERMISSION_A1, USER_A);
        savePermission(PERMISSION_A2, USER_A);
        savePermission(PERMISSION_A3, USER_A);
        savePermission(PERMISSION_B1, USER_B);

        saveLimit(PERMISSION_A1, METER_1, "2026-07-10T09:45:00Z", "2026-07-10T10:00:00Z");
        saveLimit(PERMISSION_A1, METER_1, "2026-07-10T10:00:00Z", "2026-07-10T10:15:00Z");
        saveLimit(PERMISSION_A1, METER_1, "2026-07-10T10:10:00Z", "2026-07-10T10:25:00Z");
        saveLimit(PERMISSION_A1, null, "2026-07-10T10:15:00Z", "2026-07-10T10:30:00Z");
        saveLimit(PERMISSION_A1, METER_2, "2026-07-10T10:30:00Z", "2026-07-10T10:45:00Z");
        saveLimit(PERMISSION_A2, METER_1, "2026-07-10T10:00:00Z", "2026-07-10T10:15:00Z");
        saveLimit(PERMISSION_A2, METER_1, "2026-07-10T10:25:00Z", "2026-07-10T10:40:00Z");
        saveLimit(PERMISSION_B1, METER_1, "2026-07-10T10:00:00Z", "2026-07-10T10:15:00Z");
    }

    @Test
    void findByUserIdAndFiltersFromTo_withUserFilter_returnsOnlyUserRows() {
        var userPermissions = Set.of(PERMISSION_A1, PERMISSION_A2);
        var result = connectionLimitRepository.findByUserIdAndFiltersFromTo(
                USER_A,
                null,
                null,
                Instant.parse("2026-07-10T10:00:00Z"),
                Instant.parse("2026-07-10T12:00:00Z")
        );

        assertEquals(6, result.size());
        for (var limit : result) {
            assertTrue(userPermissions.contains(limit.permissionId()));
        }
    }

    @Test
    void findByUserIdAndFiltersFromTo_withMeterFilter_returnsOnlyMeterRows() {
        var result = connectionLimitRepository.findByUserIdAndFiltersFromTo(
                USER_A,
                null,
                METER_1,
                Instant.parse("2026-07-10T10:00:00Z"),
                Instant.parse("2026-07-10T10:20:00Z")
        );

        assertEquals(3, result.size());
        for (var limit : result) {
            assertEquals(METER_1, limit.meterId());
        }
    }

    @Test
    void findByUserIdAndFiltersFromTo_withPermissionFilter_returnsOnlyPermissionRows() {
        var result = connectionLimitRepository.findByUserIdAndFiltersFromTo(
                USER_A,
                PERMISSION_A1,
                null,
                Instant.parse("2026-07-10T10:00:00Z"),
                Instant.parse("2026-07-10T10:20:00Z")
        );

        assertEquals(3, result.size());
        for (var limit : result) {
            assertEquals(PERMISSION_A1, limit.permissionId());
        }
    }

    @Test
    void findByUserIdAndFiltersFromTo_withFromTo_returnsOverlappingIntervals() {
        var from = Instant.parse("2026-07-10T10:05:00Z");
        var to = Instant.parse("2026-07-10T10:20:00Z");
        var result = connectionLimitRepository.findByUserIdAndFiltersFromTo(
                USER_A,
                null,
                null,
                from,
                to
        );

        assertEquals(4, result.size());
        for (var limit : result) {
            assertTrue(limit.intervalEnd().isAfter(from) && !limit.intervalStart().isAfter(to));
        }
    }

    @Test
    void findByUserIdAndFiltersFromTo_withMismatchedMeter_returnsEmpty() {
        var result = connectionLimitRepository.findByUserIdAndFiltersFromTo(
                USER_A,
                null,
                "unknown-meter",
                Instant.parse("2026-07-10T10:00:00Z"),
                null
        );

        assertEquals(0, result.size());
    }

    @Test
    void findByUserIdAndFiltersFromTo_withFromEqualIntervalEnd_excludesIntervalEndAtStart() {
        var result = connectionLimitRepository.findByUserIdAndFiltersFromTo(
                USER_A,
                PERMISSION_A1,
                METER_1,
                Instant.parse("2026-07-10T10:00:00Z"),
                Instant.parse("2026-07-10T10:05:00Z")
        );

        // Should only hit the 10:00 to 10:15 and not 9:45 to 10:00 limit
        assertEquals(1, result.size());
    }

    @Test
    void save_withNanosecondPrecisionAndExistingKey_overwritesLimit() {
        var start = Instant.parse("2026-08-01T10:00:00.123456789Z");
        var end = start.plusSeconds(900);

        connectionLimitRepository.saveAndFlush(limit(PERMISSION_A3, start, end, "first-mrid", "3.0"));
        entityManager.clear();
        connectionLimitRepository.saveAndFlush(limit(PERMISSION_A3, start, end, "second-mrid", "-10.0"));

        assertTrue(connectionLimitRepository.findMaxRevisionNumberByMrid("second-mrid").isPresent());
        assertTrue(connectionLimitRepository.findMaxRevisionNumberByMrid("first-mrid").isEmpty());
    }

    @Test
    void permission_minAndMaxLimitKw_resolveNewestOpenDefaultFromDatabase() {
        saveDefault(PERMISSION_A1, "2026-07-10T10:00:00Z", BigDecimal.ONE, BigDecimal.TEN, null);
        saveDefault(PERMISSION_A1, "2026-07-11T10:00:00Z", BigDecimal.valueOf(2), BigDecimal.valueOf(20), null);
        saveDefault(PERMISSION_A1,
                    "2026-07-12T10:00:00Z",
                    BigDecimal.valueOf(9),
                    BigDecimal.valueOf(90),
                    "2026-07-13T10:00:00Z");

        var permission = inboundPermission(PERMISSION_A1);

        assertEquals(0, BigDecimal.valueOf(2).compareTo(permission.minLimitKw()));
        assertEquals(0, BigDecimal.valueOf(20).compareTo(permission.maxLimitKw()));
    }

    @Test
    void permission_minAndMaxLimitKw_correlateToOwningPermission() {
        saveDefault(PERMISSION_A1, "2026-07-10T10:00:00Z", BigDecimal.ONE, BigDecimal.TEN, null);
        saveDefault(PERMISSION_A2, "2026-07-11T10:00:00Z", BigDecimal.valueOf(99), BigDecimal.valueOf(99), null);

        var permissionA1 = inboundPermission(PERMISSION_A1);
        var permissionA2 = inboundPermission(PERMISSION_A2);

        assertEquals(0, BigDecimal.ONE.compareTo(permissionA1.minLimitKw()));
        assertEquals(0, BigDecimal.TEN.compareTo(permissionA1.maxLimitKw()));
        assertEquals(0, BigDecimal.valueOf(99).compareTo(permissionA2.minLimitKw()));
        assertEquals(0, BigDecimal.valueOf(99).compareTo(permissionA2.maxLimitKw()));
    }

    @Test
    void permission_withoutOpenDefault_minAndMaxLimitKw_returnNull() {
        saveDefault(PERMISSION_A1, "2026-07-10T10:00:00Z", BigDecimal.ONE, BigDecimal.TEN, "2026-07-11T10:00:00Z");

        var permission = inboundPermission(PERMISSION_A1);

        assertNull(permission.minLimitKw());
        assertNull(permission.maxLimitKw());
    }

    private void saveDefault(
            UUID permissionId,
            String start,
            BigDecimal minLimitKw,
            BigDecimal maxLimitKw,
            String end
    ) {
        jdbcTemplate.update("""
                                    INSERT INTO connection_limit_default (
                                        permission_id,
                                        meter_id,
                                        start,
                                        replaced_at,
                                        min_limit_kw,
                                        max_limit_kw
                                    )
                                    VALUES (?, ?, ?, ?, ?, ?)
                                    """,
                            permissionId,
                            "",
                            Timestamp.from(Instant.parse(start)),
                            end == null ? null : Timestamp.from(Instant.parse(end)),
                            minLimitKw,
                            maxLimitKw);
    }

    private void savePermission(UUID permissionId, UUID userId) {
        saveDataNeed(permissionId);
        var eddieId = UUID.fromString("ab8ef940-8f7a-4994-a626-c63bbf4f99c7");
        jdbcTemplate.update("""
                                    INSERT INTO permission (
                                        permission_id,
                                        eddie_id,
                                        status,
                                        handshake_url,
                                        access_token,
                                        user_id,
                                        aiida_local_data_need_id,
                                        type,
                                        connection_id,
                                        start_time,
                                        expiration_time,
                                        grant_time,
                                        service_name,
                                        display_name,
                                        eddie_coding_scheme
                                    )
                                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'connection-id', now(), now() + INTERVAL '1 day',
                                            now(), 'TEST_DATA_NEED', 'TEST_DATA_NEED', 'NAT')
                                    """,
                            permissionId,
                            eddieId,
                            "ACCEPTED",
                            "https://example.org",
                            "token",
                            userId,
                            permissionId,
                            InboundPermission.DISCRIMINATOR_VALUE);
    }

    private InboundPermission inboundPermission(UUID permissionId) {
        return (InboundPermission) permissionRepository.findById(permissionId).orElseThrow();
    }

    private void saveDataNeed(UUID id) {
        jdbcTemplate.update("""
                                    INSERT INTO aiida_local_data_need (
                                        id,
                                        data_need_id,
                                        type,
                                        name,
                                        purpose,
                                        policy_link,
                                        transmission_schedule,
                                        acknowledgement_required
                                    )
                                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                                    """,
                            id,
                            DATA_NEED_ID,
                            "inbound-aiida",
                            "TEST_DATA_NEED",
                            "test",
                            "https://example.org/policy",
                            "*/5 * * * * *",
                            false);
    }

    private ConnectionLimit limit(UUID permissionId, Instant start, Instant end, String mrid, String minLimitKw) {
        return new ConnectionLimit(permissionId,
                                   METER_1,
                                   start,
                                   end,
                                   new BigDecimal(minLimitKw),
                                   new BigDecimal("8.0"),
                                   mrid,
                                   1,
                                   Instant.parse("2026-07-10T00:00:00Z"));
    }

    private void saveLimit(
            UUID permissionId,
            String meterId,
            String intervalStart,
            String intervalEnd
    ) {
        var limit = new ConnectionLimit(permissionId,
                                        meterId,
                                        Instant.parse(intervalStart),
                                        Instant.parse(intervalEnd),
                                        new BigDecimal("3.0"),
                                        new BigDecimal("8.0"),
                                        "mrid-" + permissionId,
                                        1,
                                        Instant.parse("2026-07-10T00:00:00Z"));
        connectionLimitRepository.saveAndFlush(limit);
    }
}
