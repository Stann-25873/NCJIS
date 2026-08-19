package com.ncjis.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Base class for every test that touches the database.
 *
 * <p>The tests run against the PostgreSQL instance installed on the machine, using
 * the dedicated {@code ncjis_test} database configured in
 * {@code application-test.properties}. A real PostgreSQL is required rather than an
 * in-memory substitute because the schema depends on features no other engine has:
 * native enum types, functional indexes, {@code gen_random_uuid()} and the Flyway
 * migrations themselves — a test passing against H2 would prove nothing about
 * whether this application starts for real.
 *
 * <p>The test database is separate from the development database, so a run never
 * touches development data.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {
}
