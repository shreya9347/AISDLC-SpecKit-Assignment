# Research: Deterministic Expense Splitter

## Decisions

### Java and Spring Boot baseline

- **Decision**: Use Java 17 and a maintained Spring Boot 3.x patch release, pinned in the Maven
  project. Use Spring Boot dependency management rather than independently versioning Spring
  libraries. Configure the Maven compiler `release` as 17 and check in a Maven Wrapper with a
  pinned Maven distribution.
- **Rationale**: This follows the requested runtime while allowing Maven builds to reproduce
  the same toolchain and dependency graph. The Spring Boot 3.5 requirements page identifies
  Java 17 as its minimum; confirm the selected 3.x patch remains supported when implementation
  starts.
- **Alternatives considered**: Spring Boot 4.x is not selected because the assignment
  explicitly requests Spring Boot 3.x. Individually pinning Spring dependencies is unnecessary
  when the Spring Boot dependency management already supplies compatible versions.
- **References**:
  - [Spring Boot 3.5 system requirements](https://docs.spring.io/spring-boot/3.5/system-requirements.html)
  - [Spring Boot build systems and dependency management](https://docs.spring.io/spring-boot/3.5/reference/using/build-systems.html)
  - [Maven Compiler Plugin: `release`](https://maven.apache.org/guides/mini/guide-java-target.html)

### Exact monetary allocation

- **Decision**: Keep monetary and percentage calculations in `BigDecimal`. Accept only
  positive expense amounts with no more than two fractional digits. For equal splits, divide
  at scale two using `RoundingMode.DOWN`, compute the remaining amount with `BigDecimal`, and
  add one paise to each earliest participant until the remainder is zero. For percentage
  splits, calculate each exact quota as `amount × percentage ÷ 100`, round each quota down to
  two decimal places, then distribute remaining paise by descending fractional remainder;
  ties follow request order. Compare percentage totals numerically with 100 rather than using
  scale-sensitive `BigDecimal.equals`.
- **Rationale**: These rules preserve the total exactly, meet the constitution's specified
  tie-breaking behavior, and avoid floating-point arithmetic. Positive amounts make
  `RoundingMode.DOWN` equivalent to flooring at the paise boundary. Dividing by 100 has a
  terminating decimal representation for finite decimal percentages.
- **Alternatives considered**: Rounding every share independently is simpler but can lose or
  create paise unless its residual is reconciled. Integer minor-unit arithmetic is another
  exact approach, but the project constitution requires `BigDecimal` for monetary
  calculations, so the calculation and residual remain in `BigDecimal`.
- **References**:
  - [Java 17 `BigDecimal`](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/math/BigDecimal.html)
  - [Java 17 `RoundingMode`](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/math/RoundingMode.html)

### Validation and error responses

- **Decision**: Apply Jakarta Bean Validation to request DTO fields for local constraints,
  such as positive amount, non-empty participant list, nonblank identifiers, and bounded
  percentages. Validate cross-participant constraints (unique identifiers and percentage sum
  exactly 100%) in the service before calculating shares. Return RFC 9457 Problem Details for
  client validation failures, with stable `code` and optional `field` extension members and
  the human-readable explanation in `detail`.
- **Rationale**: DTO constraints keep simple field rules near the request shape; the service
  owns rules that depend on multiple participants and is independently testable. Problem
  Details provides a standard HTTP error structure while extensions meet the specification's
  code and field requirements.
- **Alternatives considered**: A wholly custom error envelope would work but would duplicate
  a standard format. A single catch-all exception handler without explicit mappings risks
  losing field details or returning internal exception text.
- **References**:
  - [Spring MVC validation](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-validation.html)
  - [Jakarta Bean Validation 3.0](https://jakarta.ee/specifications/bean-validation/3.0/)
  - [Spring MVC error responses](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html)
  - [RFC 9457: Problem Details for HTTP APIs](https://www.rfc-editor.org/rfc/rfc9457.html)

### Project and test structure

- **Decision**: Use one Spring Boot web module with a root application package and focused
  `controller`, `dto`, `service`, and `exception` packages. Keep the splitting service
  stateless and omit a repository layer. Use plain JUnit 5 service tests for arithmetic and
  MVC-focused tests for HTTP status, validation, and JSON response contracts.
- **Rationale**: This is the smallest structure that separates HTTP concerns, request/response
  data, calculation rules, and error mapping while supporting independent and end-to-end
  verification.
- **Alternatives considered**: A persistence layer, separate domain module, and full
  application context for every test add complexity without a persistence or scaling
  requirement.
- **References**:
  - [Spring Boot code structure](https://docs.spring.io/spring-boot/3.5/reference/using/structuring-your-code.html)
  - [Spring Boot testing](https://docs.spring.io/spring-boot/3.5/reference/testing/index.html)
  - [Maven standard directory layout](https://maven.apache.org/guides/introduction/introduction-to-the-standard-directory-layout.html)
  - [JUnit 5 User Guide](https://junit.org/junit5/docs/5.11.4/user-guide/)

## Build and Verification

Use the Maven Wrapper pinned to a specific Maven distribution for reproducible harness
execution. Run the following commands from the `Part-1A/` project directory. Keep the standard
Maven commands required by the constitution available as well:

- `mvn test`
- `mvn clean verify`
- `./mvnw test` and `./mvnw clean verify` on POSIX shells
- `.\mvnw.cmd test` and `.\mvnw.cmd clean verify` in Windows PowerShell

## Resolved Unknowns

No blocking technical unknowns remain. The exact Spring Boot 3.x patch and Maven Wrapper
distribution are implementation-time version selections and must be pinned in the build
files.
