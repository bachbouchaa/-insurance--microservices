# API Tests and Protocol Documentation (Complete)

This file is the course-facing API test guide for the project.

## 0) Quick Start (recommended)

Start everything + run the full end-to-end workflow scenarios:

```bash
./run-demo.sh
```

Stop everything:

```bash
./run-demo.sh --stop
```

## 1) REST APIs (ALL endpoints)

This project has **two REST services** with **7 REST endpoints total**.
Important: **Swagger only covers REST**. The SOAP, gRPC, and GraphQL parts are separate APIs and are tested in sections 3/4/5 below.

### 1.1 Claim Submission Service (Customer-facing REST) - Port 8081

Swagger UI:
- http://localhost:8081/swagger-ui.html

Endpoints:

#### A) POST /claims (submit a claim)

```bash
curl -sS -X POST http://localhost:8081/claims \
  -H "Content-Type: application/json" \
  -d '{
    "customerName":"REST Demo",
    "customerIdentifier":"ID-VALID-301",
    "policyNumber":"POL-OK-301",
    "claimType":"Medical",
    "claimedAmount":2500.00,
    "description":"REST submission demo"
  }'
```

Expected:
- HTTP 201
- JSON contains `claimId` and `currentStatus`

#### B) GET /claims/{claimId} (retrieve claim)

```bash
curl -sS http://localhost:8081/claims/CLAIM-REPLACE-ME
```

Expected:
- HTTP 200 if found
- HTTP 404 if not found

#### C) GET /claims/health (health check)

```bash
curl -sS http://localhost:8081/claims/health
```

Expected:
- HTTP 200

---

### 1.2 Workflow Orchestrator (Internal REST for orchestration) - Port 8080

Swagger UI:
- http://localhost:8080/swagger-ui.html

Endpoints:

#### D) POST /internal/workflow/claims (submit + process immediately)

This endpoint is typically called by claim-submission-service.

```bash
curl -sS -X POST http://localhost:8080/internal/workflow/claims \
  -H "Content-Type: application/json" \
  -d '{
    "claimId":"CLAIM-MANUAL-1",
    "customerName":"Manual Orchestrator",
    "customerIdentifier":"ID-VALID-900",
    "policyNumber":"POL-OK-900",
    "claimType":"Medical",
    "claimedAmount":2500.00,
    "description":"Manual call to orchestrator"
  }'
```

Expected:
- HTTP 200
- JSON contains `finalStatus`

#### E) POST /internal/workflow/process/{claimId} (process existing claim)

```bash
curl -sS -X POST http://localhost:8080/internal/workflow/process/CLAIM-REPLACE-ME
```

Expected:
- HTTP 200 with step-by-step execution result
- HTTP 404 if claimId does not exist

#### F) GET /internal/workflow/status/{claimId} (status + history)

```bash
curl -sS http://localhost:8080/internal/workflow/status/CLAIM-REPLACE-ME
```

Expected:
- HTTP 200 with currentStatus + history
- HTTP 404 if claimId does not exist

#### G) GET /internal/workflow/health (health check)

```bash
curl -sS http://localhost:8080/internal/workflow/health
```

Expected:
- HTTP 200

---

## 2) End-to-End Workflow Scenarios (manual curl versions)

If you want to manually reproduce what `./run-demo.sh` does, here are the exact scenario payloads.

Tip: to make output readable:

```bash
... | python3 -m json.tool
```

### Scenario 1: Approval path (COMPLETED)

```bash
curl -sS -X POST http://localhost:8081/claims \
  -H "Content-Type: application/json" \
  -d '{
    "customerName":"Demo Approved",
    "customerIdentifier":"ID-VALID-101",
    "policyNumber":"POL-OK-101",
    "claimType":"Medical",
    "claimedAmount":2500.00,
    "description":"Routine covered treatment with complete records"
  }' | python3 -m json.tool
```

### Scenario 2: Identity rejected (IDENTITY_REJECTED)

```bash
curl -sS -X POST http://localhost:8081/claims \
  -H "Content-Type: application/json" \
  -d '{
    "customerName":"Demo Bad Identity",
    "customerIdentifier":"ID-BAD-201",
    "policyNumber":"POL-OK-201",
    "claimType":"Medical",
    "claimedAmount":1800.00,
    "description":"Identity should fail before policy/fraud checks"
  }' | python3 -m json.tool
```

### Scenario 3: Policy rejected (POLICY_REJECTED)

```bash
curl -sS -X POST http://localhost:8081/claims \
  -H "Content-Type: application/json" \
  -d '{
    "customerName":"Demo Bad Policy",
    "customerIdentifier":"ID-VALID-202",
    "policyNumber":"POL-BAD-202",
    "claimType":"Medical",
    "claimedAmount":2100.00,
    "description":"Policy should fail validation"
  }' | python3 -m json.tool
```

### Scenario 4: Missing documents (SUSPENDED)

```bash
curl -sS -X POST http://localhost:8081/claims \
  -H "Content-Type: application/json" \
  -d '{
    "customerName":"Demo Missing Docs",
    "customerIdentifier":"ID-VALID-102",
    "policyNumber":"POL-OK-102",
    "claimType":"Medical",
    "claimedAmount":3200.00,
    "description":"Routine treatment but missing-doc for discharge papers"
  }' | python3 -m json.tool
```

### Scenario 5: Invalid documents (DOCUMENTS_REJECTED)

```bash
curl -sS -X POST http://localhost:8081/claims \
  -H "Content-Type: application/json" \
  -d '{
    "customerName":"Demo Invalid Docs",
    "customerIdentifier":"ID-VALID-203",
    "policyNumber":"POL-OK-203",
    "claimType":"Medical",
    "claimedAmount":3300.00,
    "description":"Routine treatment but invalid-doc attachments provided"
  }' | python3 -m json.tool
```

### Scenario 6: Expert rejected (REJECTED)

```bash
curl -sS -X POST http://localhost:8081/claims \
  -H "Content-Type: application/json" \
  -d '{
    "customerName":"Demo Expert Reject",
    "customerIdentifier":"ID-VALID-204",
    "policyNumber":"POL-OK-204",
    "claimType":"Medical",
    "claimedAmount":2800.00,
    "description":"Case details are unclear and need expert rejection"
  }' | python3 -m json.tool
```

### Scenario 7: Payment authorization failed (REJECTED)

```bash
curl -sS -X POST http://localhost:8081/claims \
  -H "Content-Type: application/json" \
  -d '{
    "customerName":"Demo Payment Denied",
    "customerIdentifier":"ID-VALID-205",
    "policyNumber":"POL-OK-205",
    "claimType":"Medical",
    "claimedAmount":4500.00,
    "description":"Valid claim path that should fail at payment authorization"
  }' | python3 -m json.tool
```

### Scenario 8: High fraud auto rejection (AUTO_REJECTED)

```bash
curl -sS -X POST http://localhost:8081/claims \
  -H "Content-Type: application/json" \
  -d '{
    "customerName":"Demo High Fraud",
    "customerIdentifier":"ID-VALID-103",
    "policyNumber":"POL-OK-103",
    "claimType":"Property",
    "claimedAmount":9000.00,
    "description":"suspicious staged accident with inconsistent details"
  }' | python3 -m json.tool
```

### After any scenario: check the workflow status + history (BPMN view)

1) Copy the `claimId` returned by the REST response.
2) Query the orchestrator status endpoint (this shows the workflow result + history of notifications/events):

```bash
curl -sS http://localhost:8080/internal/workflow/status/CLAIM-REPLACE-ME | python3 -m json.tool
```

### After any scenario: check tracking via GraphQL

Use the same `claimId` and query the tracking service:

```bash
curl -sS -X POST http://localhost:8082/graphql \
  -H "Content-Type: application/json" \
  -d '{
    "query":"query($id:String!){ claim(claimId:$id){ claimId currentStatus approvedAmount } claimHistory(claimId:$id){ eventId status message timestamp } }",
    "variables":{"id":"CLAIM-REPLACE-ME"}
  }' | python3 -m json.tool
```

---

## 3) SOAP Test (Policy Validation)

Swagger UI (SOAP documented inside Swagger):
- http://localhost:8084/swagger-ui.html

OpenAPI spec (includes a documented POST /ws with XML example):
- http://localhost:8084/v3/api-docs

WSDL (useful for demo):

```text
http://localhost:8084/ws?wsdl
```

Endpoint:
- POST http://localhost:8084/ws

Example:

```bash
curl -sS -X POST http://localhost:8084/ws \
  -H "Content-Type: text/xml" \
  -d '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:pol="http://insurance.com/policy/validation">
        <soapenv:Header/>
        <soapenv:Body>
          <pol:ValidatePolicyRequest>
            <pol:policyNumber>POL-OK-301</pol:policyNumber>
            <pol:claimType>Medical</pol:claimType>
          </pol:ValidatePolicyRequest>
        </soapenv:Body>
      </soapenv:Envelope>'
```

Expected:
- SOAP response with `valid`, `covered`, `message`

Example (policy invalid):

```bash
curl -sS -X POST http://localhost:8084/ws \
  -H "Content-Type: text/xml" \
  -d '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:pol="http://insurance.com/policy/validation">
        <soapenv:Header/>
        <soapenv:Body>
          <pol:ValidatePolicyRequest>
            <pol:policyNumber>POL-BAD-202</pol:policyNumber>
            <pol:claimType>Medical</pol:claimType>
          </pol:ValidatePolicyRequest>
        </soapenv:Body>
      </soapenv:Envelope>'
```

---

## 4) gRPC Test (Fraud Detection)

The workflow-orchestrator is a gRPC client and calls fraud-detection-service in each scenario.

Direct gRPC test (optional if `grpcurl` is installed):

```bash
grpcurl -plaintext \
  -d '{"claimId":"CLAIM-GRPC-1","claimType":"Medical","claimedAmount":4500,"description":"regular claim"}' \
  localhost:9091 \
  com.insurance.fraud.proto.FraudDetectionService/DetectFraud
```

Expected:
- JSON result containing `riskLevel` and `reason`

---

## 5) GraphQL Test (Claim Tracking)

Endpoint:
- POST http://localhost:8082/graphql

Example:

```bash
curl -sS -X POST http://localhost:8082/graphql \
  -H "Content-Type: application/json" \
  -d '{
    "query":"query($id:String!){ claim(claimId:$id){ claimId currentStatus approvedAmount } claimHistory(claimId:$id){ eventId status message timestamp } }",
    "variables":{"id":"CLAIM-REPLACE-ME"}
  }' | python3 -m json.tool
```

Expected:
- claim current status
- claim history events

---

## 6) Swagger / OpenAPI

Use Swagger for interactive testing (recommended for presentation):

- Customer REST API: http://localhost:8081/swagger-ui.html
- Orchestrator REST API: http://localhost:8080/swagger-ui.html
- Claim Tracking GraphQL (documented in Swagger): http://localhost:8082/swagger-ui.html
- Fraud Detection gRPC (docs + demo wrapper in Swagger): http://localhost:8083/swagger-ui.html
- Policy Validation SOAP (documented in Swagger): http://localhost:8084/swagger-ui.html

Raw OpenAPI specs:

- http://localhost:8081/v3/api-docs
- http://localhost:8080/v3/api-docs
