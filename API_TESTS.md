# API Tests and Protocol Documentation

This file is the course-facing API test guide for the project.

## Overview

The project demonstrates all required protocols:

- REST: claim submission service
- SOAP: policy validation service
- gRPC: fraud detection service
- GraphQL: claim tracking service

The fastest complete validation is:

```bash
./run-demo.sh
```

It starts services, runs end-to-end scenarios, and prints PASS/FAIL results.

## 1) REST Test (Claim Submission)

Endpoint:

- POST http://localhost:8081/claims

Example:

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

- JSON response with `claimId`
- workflow status eventually available via orchestrator/tracking

## 2) SOAP Test (Policy Validation)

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

- SOAP response with `valid`, `covered`, and `message`

## 3) gRPC Test (Fraud Detection)

The workflow-orchestrator is a gRPC client and calls fraud-detection-service in each scenario of `./run-demo.sh`.

Direct gRPC test (optional if `grpcurl` is installed):

```bash
grpcurl -plaintext -d '{"claimId":"CLAIM-GRPC-1","claimType":"Medical","claimedAmount":4500,"description":"regular claim"}' localhost:9091 com.insurance.fraud.proto.FraudDetectionService/DetectFraud
```

Expected:

- JSON result containing `riskLevel` and `reason`

## 4) GraphQL Test (Claim Tracking)

Endpoint:

- POST http://localhost:8082/graphql

Example:

```bash
curl -sS -X POST http://localhost:8082/graphql \
  -H "Content-Type: application/json" \
  -d '{
    "query":"query($id:String!){ claim(claimId:$id){ claimId currentStatus approvedAmount } claimHistory(claimId:$id){ eventId status message timestamp } }",
    "variables":{"id":"CLAIM-REPLACE-ME"}
  }'
```

Expected:

- claim current status
- claim history events

## Full Course Demo Validation

Run one command:

```bash
./run-demo.sh
```

What it validates:

- Approval path
- Identity rejection
- Policy rejection
- Missing documents suspension
- Invalid documents rejection
- Expert rejection
- Payment authorization failure rejection
- High fraud auto rejection
- GraphQL claim + history query

Stop services after demo:

```bash
./run-demo.sh --stop
```
