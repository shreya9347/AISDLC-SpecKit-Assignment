# Research: AI Expense Categorizer

**Date**: 2026-11-19  
**Scope**: Resolve provider, Java integration, validation, errors, prompt safety, and
evaluation design before implementation.

## Google Gemini Developer API and Java integration

**Decision**: Use Google's Gemini Developer API through the official
`com.google.genai:google-genai:2.5.0` Java SDK. Use one configured client, stable API version,
and a generally available model selected in deployment configuration. Supply the API key
through `GOOGLE_API_KEY`; configure model ID, optional base URL, and request timeout through
Spring properties/environment.

**Rationale**: The official SDK supports Java 17, structured JSON output, and configurable
HTTP options including base URL and timeout. It avoids hand-maintaining provider HTTP
serialization while keeping integration to one adapter. SDK retries must be disabled or
limited to one physical attempt so the application can enforce exactly one retry.

**Alternatives considered**:

- OpenAI Responses API and its official Java SDK: strong structured-output and Java support;
  not selected because the Gemini Java SDK exposes the needed configuration for this
  assignment with a small integration surface.
- Anthropic Messages API: supports JSON-schema output and Java; not selected to keep one
  provider and SDK.
- Direct Spring `WebClient`/`RestClient`: offers direct HTTP control but adds manual provider
  request/response and error mapping without a current requirement to avoid the official SDK.

**Sources**:

- [Google Gen AI Java SDK README](https://raw.githubusercontent.com/googleapis/java-genai/main/README.md)
- [Gemini structured output](https://ai.google.dev/gemini-api/docs/structured-output)
- [Gemini API key guidance](https://ai.google.dev/gemini-api/docs/api-key)
- [Gemini rate limits](https://ai.google.dev/gemini-api/docs/rate-limits)
- [Maven Central artifact](https://central.sonatype.com/artifact/com.google.genai/google-genai)

## JSON Schema and application validation

**Decision**: Use NetworkNT `json-schema-validator` 2.0.8 with JSON Schema Draft 2020-12
and Jackson 2, pinning the dependency. Keep the authoritative local schema as a classpath
resource. Validate parsed output against it, then independently run Java invariant checks.

**Rationale**: NetworkNT 2.0.8 supports Draft 2020-12 and Jackson 2, which fits Spring Boot
3.5's Jackson 2 stack. NetworkNT 3.x uses Jackson 3 and should not be mixed into this Boot 3
application without a deliberate migration. The provider's structured-output feature is an
additional generation constraint, not a substitute for local validation.

**Alternatives considered**: Jackson DTO binding alone is insufficient to enforce the full
schema contract independently. NetworkNT 3.x would be reconsidered only if the application
migrates to a compatible Jackson 3 stack.

**Sources**:

- [NetworkNT 2.0.8 POM](https://raw.githubusercontent.com/networknt/json-schema-validator/2.0.8/pom.xml)
- [NetworkNT supported drafts](https://github.com/networknt/json-schema-validator)
- [NetworkNT 3.0.9 POM](https://raw.githubusercontent.com/networknt/json-schema-validator/3.0.9/pom.xml)
- [Spring Boot 3.5 JSON support](https://docs.spring.io/spring-boot/3.5/reference/features/json.html)

## Request validation and API errors

**Decision**: Use Jakarta Bean Validation on request DTOs and Spring MVC `ProblemDetail`
responses following RFC 9457. Return a stable machine-readable `code`; include field errors
for invalid requests. Do not expose model payloads or internal exception messages.

**Rationale**: Spring Boot 3 supports Jakarta validation and Spring MVC error response
handling. RFC 9457 gives a standard error envelope while allowing stable extensions.

**Sources**:

- [Spring Boot validation](https://docs.spring.io/spring-boot/3.5/reference/io/validation.html)
- [Spring MVC error responses](https://docs.spring.io/spring-framework/reference/6.2/web/webmvc/mvc-ann-rest-exceptions.html)
- [RFC 9457: Problem Details for HTTP APIs](https://www.rfc-editor.org/rfc/rfc9457)

## Prompt-injection safeguards

**Decision**: Treat the user description strictly as data, separate it from trusted
instructions, provide no tools or secrets to the model, and validate all output. Do not rely
on keyword filters or delimiters as the security boundary.

**Rationale**: Prompt-injection detection is not reliably solved by string matching.
Least privilege, data/instruction separation, and output validation limit the consequences
of an injected instruction.

**Sources**:

- [OWASP Prompt Injection Prevention Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/LLM_Prompt_Injection_Prevention_Cheat_Sheet.html)
- [Anthropic prompt-injection guidance](https://platform.claude.com/docs/en/test-and-evaluate/strengthen-guardrails/mitigate-jailbreaks)

## Evaluation and reproducibility

**Decision**: Own the evaluation runner and scoring in the repository rather than depending
on a provider-hosted evaluation service. Capture provider/model, prompt and schema versions,
dataset hash, per-case outcomes, retry count, and sanitized response evidence for each run.
Use fixed cases and deterministic scoring while acknowledging that model generations are
nondeterministic.

**Rationale**: A project-owned harness preserves the approved assignment thresholds and
failure-to-repair evidence independent of provider tooling. A real-model run is repeatable
in inputs and criteria, not guaranteed to return identical output.

**Sources**:

- [OpenAI evaluation guidance](https://developers.openai.com/api/docs/guides/evals)
- [NIST AI Risk Management Framework Playbook: Measure](https://airc.nist.gov/airmf-resources/playbook/measure/)
- [OpenAI text-generation guidance](https://developers.openai.com/api/docs/guides/text)
- [Reproducible output caveat](https://developers.openai.com/cookbook/examples/reproducible_outputs_with_the_seed_parameter)

## Retry and output-failure policy

**Decision**: The application owns the retry policy: retry once for retryable transient
provider failures and once for schema-invalid model output. Do not retry invalid client input,
permanent authentication/configuration errors, or schema-valid output that fails an
independent invariant. Exhausted provider failures produce sanitized Problem Details;
schema-valid invariant-invalid output fails as an upstream contract error, not a success.

**Rationale**: This preserves the specification's one-retry limit and makes it impossible for
an SDK retry loop to multiply calls. An invariant violation is a deterministic contract
failure after parsing, not an outage signal.

**Sources**:

- [Google Gen AI Java SDK HTTP options](https://raw.githubusercontent.com/googleapis/java-genai/main/README.md)
- [Google Gen AI Java SDK source](https://github.com/googleapis/java-genai)
