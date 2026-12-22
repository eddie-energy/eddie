// SPDX-FileCopyrightText: 2024-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.dataneeds.services;

import energy.eddie.api.agnostic.aiida.AiidaAsset;
import energy.eddie.dataneeds.needs.AccountingPointDataNeed;
import energy.eddie.dataneeds.needs.DataNeed;
import energy.eddie.dataneeds.needs.aiida.InboundAiidaDataNeed;
import energy.eddie.dataneeds.persistence.DataNeedsRepository;
import org.hibernate.proxy.HibernateProxy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration/data-needs",
        "spring.flyway.schemas=data_needs",
        "spring.jpa.properties.jakarta.persistence.validation.mode=none"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class DataNeedsDbServiceIntegrationTest {
    @SuppressWarnings("unused")
    @Container
    @ServiceConnection
    private static final PostgreSQLContainer postgresqlContainer = new PostgreSQLContainer("postgres:15-alpine");
    @Autowired
    private DataNeedsRepository repository;
    @Autowired
    private TestEntityManager entityManager;

    public static DataNeed createDataNeed() {
        return new AccountingPointDataNeed("ac", "desc", "purpose", "https://localhost", true, null);
    }

    @Test
    void testGetDataNeedIdsAndNames_returnsUnproxiedImplementation() {
        // Given
        var service = new DataNeedsDbService(repository);
        repository.save(createDataNeed());

        // When
        var res = service.getDataNeedIdsAndNames();

        // Then
        assertThat(res).singleElement().isNotInstanceOf(HibernateProxy.class);
    }

    @Test
    void testFindById_returnsUnproxiedImplementation() {
        // Given
        var service = new DataNeedsDbService(repository);
        var dn = repository.save(createDataNeed());

        // When
        var res = service.findById(dn.id());

        // Then
        assertThat(res).isNotEmpty().isNotInstanceOf(HibernateProxy.class);
    }

    @Test
    void testGetById_returnsUnproxiedImplementation() {
        // Given
        var service = new DataNeedsDbService(repository);
        var dn = repository.save(createDataNeed());

        // When
        var res = service.getById(dn.id());

        // Then
        assertThat(res).isNotInstanceOf(HibernateProxy.class);
    }

    @Test
    void testSaveNewDataNeed_returnsUnproxiedImplementation() {
        // Given
        var service = new DataNeedsDbService(repository);

        // When
        var res = service.saveNewDataNeed(createDataNeed());

        // Then
        assertThat(res).isNotInstanceOf(HibernateProxy.class);
    }

    @Test
    void testFindAll_returnsUnproxiedImplementation() {
        // Given
        var service = new DataNeedsDbService(repository);
        repository.save(createDataNeed());

        // When
        var res = service.findAll();

        // Then
        assertThat(res).singleElement().isNotInstanceOf(HibernateProxy.class);
    }

    @Test
    void givenInboundAiidaDataNeedWithAssets_whenSaved_thenAssetsArePersisted() {
        // Given
        var dataNeed = JsonMapper.builder().build().readValue("""
                {
                  "type": "inbound-aiida",
                  "id": "f7698978-b9fe-40c8-aebe-c997f7f58f2f",
                  "name": "Inbound",
                  "description": "Description",
                  "purpose": "Purpose",
                  "policyLink": "https://example.com/toc",
                  "duration": {"type": "relativeDuration", "start": "P0D", "end": "P10D"},
                  "transmissionSchedule": "*/5 * * * * *",
                  "schemas": ["OPAQUE"],
                  "assets": ["CONTROLLABLE-UNIT", "SUBMETER"]
                }
                """, DataNeed.class);
        var service = new DataNeedsDbService(repository);
        var saved = service.saveNewDataNeed(dataNeed);
        entityManager.flush();
        entityManager.clear();

        // When
        var res = service.findById(saved.id());

        // Then
        assertThat(res).get()
                       .isInstanceOfSatisfying(InboundAiidaDataNeed.class,
                                               inbound -> assertThat(inbound.assets()).isEqualTo(Set.of(
                                                       AiidaAsset.CONTROLLABLE_UNIT,
                                                       AiidaAsset.SUBMETER)));
    }
}
