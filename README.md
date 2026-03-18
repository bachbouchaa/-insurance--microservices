# End-to-End Insurance Claim Processing

Course project implementing an insurance claim workflow from submission to final decision and tracking.

## What this project demonstrates

- End-to-end claim workflow with simulated partner interactions
- Multiple API styles in one coherent process:
  - REST (claim submission)
  - SOAP (policy validation)
  - gRPC (fraud detection)
  - GraphQL (claim tracking)
- Workflow paths:
  - approval
  - rejection
  - suspension

## Modules

- `claim-submission-service` (REST, port 8081)
- `policy-validation-service` (SOAP, port 8084)
- `fraud-detection-service` (gRPC on 9091)
- `claim-tracking-service` (GraphQL, port 8082)
- `workflow-orchestrator` (workflow coordination, port 8080)
- `shared-models` (shared DTOs/enums/models)

## Workflow summary

Main business sequence:

1. Claim submission
2. Identity verification
3. Policy validation
4. Fraud detection
5. Eligibility and rules
6. Document review
7. Expert assessment
8. Compensation calculation
9. Payment authorization
10. Customer notification
11. Claim tracking update

## One-command demo (recommended)

Run everything and execute visible scenarios:

```bash
./run-demo.sh
```

This command:

- builds the full project
- starts all required services
- runs end-to-end scenarios with clear terminal output
- prints PASS/FAIL for each scenario

Stop all services:

```bash
./run-demo.sh --stop
```

## API tests and protocol docs

### Interactive API Documentation (Swagger/OpenAPI)

After starting services with `./run-demo.sh`, access interactive API documentation:

- **Claim Submission (REST)**: [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html)
- **Workflow Orchestrator (REST)**: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **Claim Tracking (GraphQL documented)**: [http://localhost:8082/swagger-ui.html](http://localhost:8082/swagger-ui.html)
- **Fraud Detection (gRPC documented + demo wrapper)**: [http://localhost:8083/swagger-ui.html](http://localhost:8083/swagger-ui.html)
- **Policy Validation (SOAP documented)**: [http://localhost:8084/swagger-ui.html](http://localhost:8084/swagger-ui.html)

Swagger UI provides:
- Interactive testing of REST endpoints directly from browser
- Visual schema representation
- Request/response examples
- Industry-standard OpenAPI documentation

See `SWAGGER_GUIDE.md` for detailed usage instructions.

### Protocol Documentation

See:

- `API_TESTS.md` - Command-line test examples for all protocols
- `SWAGGER_GUIDE.md` - Interactive Swagger/OpenAPI documentation guide

It contains practical test commands for REST, SOAP, gRPC, GraphQL, and the full demo flow.

## Build manually

From project root:

```bash
mvn -q -DskipTests package
```

Run tests:

```bash
mvn -q test
```

## Notes

- Partner integrations and payment are simulated for course/demo purposes.
- Workflow design file is available in:
  - `workflow-orchestrator/src/main/resources/bpmn/insurance-claim-process.bpmn20.xml`
