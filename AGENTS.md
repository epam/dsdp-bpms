# AGENTS.md

Guidance for agentic coding tools working in this repository.

## Build & Test Commands

```shell
# Full build: compile + unit tests + integration tests
mvn verify

# Build without tests
mvn package -DskipTests

# Unit tests only
mvn test

# Integration tests only (*IT classes in src/it/java, run by Failsafe)
mvn failsafe:integration-test

# Single unit test class or method
mvn test -Dtest=YourTestClass
mvn test -Dtest=YourTestClass#yourMethod

# Single integration test class
mvn failsafe:integration-test -Dit.test=YourIT

# Build a single module and its dependencies
mvn -pl ddm-bpm-rest -am package
```

After `mvn package`, stage the runnable jar before running docker-compose:

```shell
mkdir -p target && cp ddm-bpm/target/ddm-bpm-1.0.0-SNAPSHOT.jar target/
docker-compose up -d
# force rebuild: docker rmi bpms-business-process-management-service -f && docker-compose up -d
```

Local entry points: Swagger at `http://localhost:8080/openapi`, remote debug on `5005`,
Redis Commander on `8081` (root/qwerty), WireMock admin UIs on ports `8082/8100/8200/8877/9999`.

There is **no checkstyle or SpotBugs** configured — enforce style manually.

## Architecture

Spring Boot 4.1.x / Java 21 multi-module Maven build on top of **Camunda Platform 7.24.0**.
The service *extends* Camunda — almost every module hooks into a Camunda extension point.

Active modules (`ddm-bpm-integration-tests` is currently commented out in the parent `pom.xml`):

- `ddm-bpm` — assembly module, `BpmsApplication`, `application.yml`. The only runnable jar.
- `ddm-bpm-api` — shared DTOs (no Spring). Used by both `ddm-bpm-client` and `ddm-bpm-rest`.
- `ddm-bpm-rest` — JAX-RS (Jersey) controllers under `/extended/...`, MapStruct mappers, services.
- `ddm-bpm-client` — Feign clients for cross-service HTTP (OkHttp transport).
- `ddm-bpm-engine` — BPMN parser hooks, process synchronization.
- `ddm-bpm-extension` — `JavaDelegate`s, execution listeners, Kafka listeners (business logic in BPMN).
- `ddm-bpm-juel-function` — custom JUEL EL functions (`initiator`, `completer`, `system_user`, `submission`, `sign_submission`, `get_variable`, `set_variable`, `set_transient_variable`, `set_external_variable`, `get_external_variable`, `save_digital_document`, `save_digital_document_from_url`, `load_digital_document`, `get_digital_document_metadata`, `message_payload`, `registry`, `process_caller`) registered via `JuelJavaFunctionsProcessEnginePlugin`.
- `ddm-bpm-data-accessor` — typed process-variable access; use this instead of raw `execution.getVariable(...)`.
- `ddm-bpm-security` — `CamundaAuthProvider`, `CamundaAuthorizationFilter`, impersonation helpers.
- `ddm-bpm-storage` — Redis-backed form/file payload storage during process execution.
- `ddm-bpm-history-event-handler` — `HistoryEventHandler` that fans out to Kafka.
- `ddm-bpm-observation-plugin` — Camunda plugin exporting Prometheus metrics.
- `ddm-bpm-spi-ext-api` — SPI surface for external engine extensions.

**Request flow:** REST controller → Camunda engine (parser/EL extensions) → `JavaDelegate`s →
variables via `ddm-bpm-data-accessor` → form data via `ddm-bpm-storage` (Redis) →
history events via `ddm-bpm-history-event-handler` (Kafka).

**Starters:** `ddm-starter-security`, `ddm-starter-error-handler`, `ddm-starter-logger`,
`ddm-starter-kafka`, `ddm-starter-notifications`, `ddm-starter-juel-function`, `ddm-starter-actuator`.
Prefer extending starter-provided beans over redefining them.

**Kafka topics:** `bpm-history-process`, `bpm-history-task`, `user-notifications`,
`bpm-lowcode-file-storage-cleanup`, `data-load.csv.incoming`, `data-load.csv.outcoming`.
Consumer group: `bpms`. Trusted deserialization package: `com.epam.digital.data.platform.bpms.extension.delegate.dto`.

## Security

Keycloak/JWT via `ddm-starter-security`; Camunda authorization layered on top.
JWT **must** include the `preferred_username` claim — Camunda uses it as the user id.
`application-local.yml` disables auth for local/Swagger use.
In ITs, use WireMock-stubbed Keycloak — do not disable the security filter.

## Code Style

### General
- Java 21. Use `var` for all local variable declarations where the type is obvious.
- 2-space indentation. Max line length: 120 characters.
- **Never** use fully qualified class names in code (`java.util.List`, `java.util.Map`, etc.).
  Always add an import and use the short name.
- Follow Google Java Style Guide.

### Lombok
- `@Slf4j` on every class that logs.
- `@RequiredArgsConstructor` for constructor injection — never `@Autowired` on fields.
- DTOs: `@Data @Builder @AllArgsConstructor @NoArgsConstructor`.
- `lombok.config` propagates `@Value`, `@Qualifier`, and `@Lazy` into generated constructors
  — use these annotations directly on the field when needed.

### Spring & Camunda Annotations
- `@Component` / `@Service` / `@Repository` / `@Configuration` as appropriate.
- `@ConditionalOnProperty` / `@ConditionalOnBean` for feature-flagged or optional beans.
- `@SystemVariable` (custom, in `ddm-bpm-data-accessor`) for process-variable injection
  into `JavaDelegate`s — use it instead of manual `execution.getVariable(...)`.
- Never add `@EnableKafka` or register stock Spring Kafka beans directly;
  Kafka is wired through `ddm-starter-kafka` and `KafkaAutoConfiguration` is excluded.

### Javadoc (mandatory)
- **All classes and interfaces** — purpose, responsibilities, key design decisions.
- **All public and package-private methods** — what it does, `@param`, `@return`, `@throws`.
- **Non-obvious fields** — units, constraints, edge cases.
- Use `{@link}`, `{@code}`, `<p>`, `<pre>` tags for clarity in complex docs.
- Use `/** */` (Javadoc) — **never** `//` to describe what a class or method does.
- `//` is acceptable only for short inline clarifications **inside** method bodies.

### Logging
- `log.debug(...)` for auth and low-level flow; `log.info(...)` at service boundaries;
  `log.trace(...)` for detailed data; `log.error("...", throwable)` for exceptions.

### Error Handling
- Domain exceptions should extend standard runtime exceptions.
- REST layer: implement JAX-RS `ExceptionMapper<T>` per exception family (see `CamundaRestExceptionMapper`).
- Use `ExceptionUtils.getRootCause(throwable)` to inspect root cause before mapping status codes.

### Environment-Specific Configuration
- **Never** hardcode defaults for environment-specific values (URLs, bucket names, credentials)
  in Java code or `application.yml` placeholders.
- Use `${ENV_VAR}` — **no** `:default` fallback (e.g., `${CEPH_BUCKET_NAME}`, not `${CEPH_BUCKET_NAME:bucket}`).
- `@ConfigurationProperties` fields for env-specific values must stay `null`; let Spring fail fast.
- Exception: `application-local.yml` and `application-test.yml` may use hardcoded localhost values.

### Deployment Templates
When adding or changing `application.yml` values, three files must be updated simultaneously:

1. **`deploy-templates/values.yaml`** — add the new Helm value with its default.
2. **`deploy-templates/templates/configmaps/application-config.yaml`** — wire the value into the
   ConfigMap that is mounted as `application.yml` inside the container. Use `{{ .Values.config.* }}`
   references for plain config values.
3. **`deploy-templates/README.md`** — document the new key (alphabetical order, `config.` prefix for
   Java-config-related keys, description column left blank).

**Secrets must never appear in the ConfigMap.** Sensitive values (passwords, client secrets, TLS keys,
S3 credentials, etc.) must be sourced from Kubernetes Secrets and exposed to the application as
environment variables via `secretKeyRef` in `deploy-templates/templates/deployment.yaml`.
In `application-config.yaml` reference them with `${ENV_VAR}` placeholders (no `:default` fallback)
so Spring reads the value from the environment at runtime.

## Testing Conventions

- **Unit tests:** `src/test/java`, `*Test.java`, JUnit 5 + Mockito (`@ExtendWith(MockitoExtension.class)`).
  No Spring context. Pure logic. Use `var`, AssertJ `assertThat(...)`. No Javadoc in test classes.
- **Integration tests:** `src/it/java`, `*IT.java`, run by Failsafe (`mvn failsafe:integration-test`).
  Use `@ExtendWith(SpringExtension.class)` + `@SpringBootTest`.
- IT infrastructure: Zonky embedded Postgres (`@AutoConfigureEmbeddedDatabase(provider = ZONKY)`),
  embedded Redis, `@EmbeddedKafka`, WireMock per external service. No external services needed.
- Surefire stops on first failure (`skipAfterFailureCount=1`) — fix tests in the order they break.
- `ddm-bpm-integration-tests` is commented out (pending ApplicationContextService migration).
  Do not re-enable without addressing that migration.
- On macOS, accept the OS prompt for incoming connections to `redis-server` during IT runs.

## Things That Bite

- Runnable jar lives in `ddm-bpm/target/` but `Dockerfile`/`docker-compose.yml` expect it
  at `target/` in the repo root — the `cp` step above is mandatory.
- `tenant_id` must be `null` (not empty string) for `POST /deployment/create`.
  In Swagger: uncheck "Send empty value". File extension must be `.bpmn`.
- Form and start-form data must be **pre-loaded into Redis** before starting a process or
  completing a task — it is not sent in the request body. A missing Redis entry looks like a process bug.
- `spring.main.allow-bean-definition-overriding=true` is set globally — duplicate beans silently
  resolve by load order. Spring will not catch the mistake.
- Never create git worktrees or use interactive git commands (`rebase -i`, `add -i`).
