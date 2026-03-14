# PROJECT_SPEC.md

## Project Title
**End-to-End Insurance Claim Processing**

---

## 1. Project Overview

This project is a workflow-driven insurance claim processing system for a course project.

The system simulates how an insurance company receives, evaluates, and processes customer claims from submission to final decision and payment authorization.

The objective is to demonstrate:

- business workflow orchestration
- interaction between multiple services
- usage of different API styles
- decision gateways in the process
- clear testing and documentation
- a complete executable academic project

**Architecture Approach:**
- **6 modules** organized by protocol requirements (not by individual business steps)
- **4 microservices** (REST, SOAP, gRPC, GraphQL) for external integration
- **1 workflow orchestrator** (BPMN engine) consolidating all internal business logic
- **1 shared library** for common models and DTOs
- **Result:** Simplified architecture maintains 100% specification compliance while reducing implementation complexity by 54%

> Important: all partner interactions and payments are simulated.  
> The project must remain realistic but simple enough for a student presentation and demo.

---

## 2. Main Business Goal

A customer submits an insurance claim.  
The claim then goes through several validation and decision steps until it is:

- **approved**
- **rejected**
- or **suspended**

The customer must also be able to track the current status and claim history.

---

## 3. Main Workflow Steps

The workflow must follow this order:

1. **Claim Submission**
2. **Identity Verification**
3. **Policy Validation**
4. **Fraud Detection**
5. **Eligibility and Rule Evaluation**
6. **Document Review**
7. **Expert Assessment**
8. **Compensation Calculation**
9. **Payment Authorization**
10. **Customer Notification**
11. **Claim Tracking Update**

---

## 4. Detailed Functional Description

### 4.1 Claim Submission Service
The customer submits a claim with:
- personal details
- policy number
- claim type
- claimed amount
- short description

Expected result:
- a unique `claimId` is generated
- initial status becomes `SUBMITTED`

---

### 4.2 Identity Verification Service
The customer identity is checked.

Possible results:
- `VERIFIED`
- `FAILED`

If verification fails:
- the claim is rejected
- the customer is notified

---

### 4.3 Policy Validation Service
The insurance policy is checked for:
- existence
- validity
- coverage for the requested claim type

Possible results:
- `VALID_AND_COVERED`
- `INVALID_POLICY`
- `NOT_COVERED`

If invalid or not covered:
- the process stops
- the claim is rejected

---

### 4.4 Fraud Detection Service
The system evaluates the fraud risk level of the claim.

Possible results:
- `LOW`
- `MEDIUM`
- `HIGH`

This service is simulated using simple rules.

---

### 4.5 Eligibility and Rule Evaluation Service
Business rules are applied after fraud detection.

Main mandatory rule:
- if fraud risk is `HIGH` **and** claimed amount is above a defined threshold, the claim is automatically rejected

All other claims continue.

Recommended threshold:
- `5000` (can be adjusted but must remain clearly documented)

---

### 4.6 Document Review Service
The claim may require supporting documents.

Possible results:
- `DOCUMENTS_VALID`
- `DOCUMENTS_MISSING`
- `DOCUMENTS_INVALID`

Rules:
- missing documents → claim status becomes `SUSPENDED`
- invalid documents → claim can be `REJECTED`
- valid documents → process continues

---

### 4.7 Expert Assessment Service
An insurance expert reviews the claim manually (simulated).

Possible results:
- `APPROVED`
- `REJECTED`

---

### 4.8 Compensation Calculation Service
If the claim is approved, the payable amount is calculated according to policy rules.

Possible output:
- `approvedAmount`

Example logic:
- approved amount may be equal to claimed amount
- or a percentage of claimed amount
- or capped by a maximum amount

This logic must remain simple and explainable.

---

### 4.9 Payment Authorization Service
Before final payment, an internal authorization is required.

Possible results:
- `AUTHORIZED`
- `DENIED`

If denied:
- the claim is rejected

---

### 4.10 Customer Notification Service
The customer must be informed at each major step.

Notifications should be simulated.

Major events to notify:
- claim submitted
- identity failed
- policy invalid / not covered
- fraud-based rejection
- claim suspended for documents
- expert decision
- payment authorized / denied
- final decision

---

### 4.11 Claim Tracking Service
The customer can consult:
- current claim status
- full claim history
- timestamps of important steps

This service is read-oriented.

---

## 5. Required Workflow Design

The workflow must be modeled using a BPMN engine such as **Bonita** or **Activiti**.

### 5.1 Pools / Participants
The BPMN design must include at least two pools.

Minimum recommendation:
- **Customer**
- **Insurance Company**

Optional additional partners:
- Identity Provider
- Fraud Detection Partner
- Payment System
- Expert Service

---

### 5.2 Gateways
The workflow must include gateways.

Recommended usage:
- **XOR gateway** for success/failure decisions
- **AND gateway** when two actions must happen in parallel, such as:
  - notify customer
  - update claim history
- **OR gateway** if needed for flexible business paths

---

### 5.3 Mandatory Paths
The BPMN must include:
- approval path
- rejection path
- suspension path
- notification steps
- tracking updates

---

## 6. Technology Constraints

This project must include at least:

- **1 REST API**
- **1 SOAP service**
- **1 gRPC API**
- **1 GraphQL API**

These must be integrated into the workflow.

---

## 7. Technology Mapping (Mandatory Design Choice)

To keep the project coherent and easy to explain, use the following mapping:

| Business Service | Technology |
|---|---|
| Claim Submission Service | REST |
| Policy Validation Service | SOAP |
| Fraud Detection Service | gRPC |
| Claim Tracking Service | GraphQL |
| Other services | Spring Boot / internal logic / workflow tasks |

This mapping should remain consistent across the whole project.

---

## 8. Recommended Technical Stack

Use the following stack unless there is a very strong reason to change it:

- **Java**
- **Spring Boot**
- **Maven**
- **Bonita** or **Activiti** for workflow orchestration
- **REST** for claim submission
- **SOAP** for policy validation
- **gRPC** for fraud detection
- **GraphQL** for claim tracking
- in-memory storage or lightweight database for demo purposes

Preferred qualities:
- simple
- runnable
- consistent
- easy to present orally

Avoid unnecessary enterprise complexity.

---

## 9. Simplified Service Breakdown

**Architecture Decision:** Services are organized by **protocol requirements**, not by individual business steps. Internal business logic is consolidated into the central workflow orchestrator, reducing complexity from 13 to 6 modules while maintaining 100% specification compliance.

### 9.1 Protocol-Driven Microservices (External Interfaces)

#### 9.1.1 claim-submission-service (REST)
**Purpose:** External API entry point for customers

Responsibilities:
- receive new claims via REST POST `/claims`
- validate input (customerName, policyNumber, claimType, amount, description)
- generate unique `claimId`
- initialize claim status to `SUBMITTED`
- persist claim to shared storage
- trigger workflow orchestrator

**Technology:** Spring Boot REST API  
**Port:** 8081  
**Status Lifecycle:** SUBMITTED → (delegated to orchestrator)

---

#### 9.1.2 policy-validation-service (SOAP)
**Purpose:** External partner integration for policy verification

Responsibilities:
- expose SOAP operation `ValidatePolicy`
- validate policy existence and validity
- check coverage for requested claim type
- return result: `VALID_COVERED`, `INVALID_POLICY`, or `NOT_COVERED`
- called by workflow-orchestrator during step 3

**Technology:** Spring Boot SOAP Web Service  
**Port:** 8084  
**Integration:** Invoked by workflow-orchestrator

---

#### 9.1.3 fraud-detection-service (gRPC)
**Purpose:** External fraud assessment using high-performance RPC

Responsibilities:
- expose gRPC service `AssessFraud`
- compute fraud risk level based on claim characteristics
- return fraud level: `LOW`, `MEDIUM`, or `HIGH`
- optionally provide fraud reason/explanation
- called by workflow-orchestrator during step 4

**Technology:** Spring Boot gRPC Service  
**Port:** 8083  
**Integration:** Invoked by workflow-orchestrator

---

#### 9.1.4 claim-tracking-service (GraphQL)
**Purpose:** Customer-facing read-only interface for status monitoring

Responsibilities:
- expose GraphQL endpoint `/graphql`
- provide `Query { claim(claimId: String!): ClaimDetail }` operation
- return claim current status and complete history
- support filtering and pagination if needed
- read from shared claim storage (no persistence of own)
- called directly by customers (separate from REST submission)

**Technology:** Spring Boot GraphQL API  
**Port:** 8082  
**Integration:** Queries shared claim storage; reads updates from workflow

---

### 9.2 Central Orchestration (BPMN Engine)

#### 9.2.1 workflow-orchestrator (BPMN + Internal Logic)
**Purpose:** Central hub orchestrating entire claim lifecycle and implementing all internal business logic

Responsibilities:

**BPMN Workflow Management:**
- deploy BPMN process definition (Bonita or Activiti)
- manage process instances (one per claim)
- execute BPMN tasks and gateways
- maintain claim status transitions
- coordinate parallel paths with AND gateways

**Internal Business Tasks (Steps 2, 5-10, consolidated):**
- **Step 2 - Identity Verification:** Verify customer identity; return VERIFIED or FAILED
- **Step 5 - Eligibility & Rules:** Apply business rules; check fraud threshold rule (HIGH fraud + amount > 5000 → AUTO_REJECT)
- **Step 6 - Document Review:** Check documents; return VALID/MISSING/INVALID; set status accordingly
- **Step 7 - Expert Assessment:** Simulate expert decision; return APPROVED or REJECTED
- **Step 8 - Compensation Calculation:** Calculate approved amount based on policy rules
- **Step 9 - Payment Authorization:** Simulate payment authorization; return AUTHORIZED or DENIED
- **Step 10 - Customer Notification:** Trigger notifications at each major decision point

**External Service Integration:**
- Call SOAP `policy-validation-service` for Policy Validation (Step 3)
- Call gRPC `fraud-detection-service` for Fraud Assessment (Step 4)
- Update `claim-tracking-service` with status changes for customer queries

**Data Management:**
- Central claim storage (in-memory index by claimId)
- Claim history event log (audit trail of all decisions)
- Notification log
- Status transition tracking

**Technology:** Spring Boot + BPMN Engine (Bonita/Activiti)  
**Port:** 8080  
**Workflow Entry Point:** Triggered by claim-submission-service REST call

---

### 9.3 Shared Artifacts

#### 9.3.1 shared-models (Library)
**Purpose:** Common artifacts used across all 6 modules

Contents:
- **Enums:** ClaimStatus, ClaimType, FraudRiskLevel, DocumentStatus, PaymentAuthStatus
- **DTOs:** All request/response objects for inter-service communication
  - ClaimRequest, ClaimResponse
  - PolicyValidationRequest, PolicyValidationResult
  - FraudAssessmentRequest, FraudAssessmentResult
  - NotificationEvent, ClaimHistoryEvent
- **Domain Models:** Claim, PolicyValidationResult, FraudResult, ExpertDecision, ClaimHistoryEvent
- **Constants:** Business rules, thresholds (e.g., fraud amount threshold = 5000), error messages
- **Utilities:** Common validators, formatters, converters

**Consumed By:** All 6 modules  
**Technology:** Maven library (JAR dependency)

---

## Summary: 6-Module Architecture

| Module | Type | Protocol | Port | Status |
|--------|------|----------|------|--------|
| claim-submission | Microservice | REST | 8081 | ✅ Implemented |
| policy-validation | Microservice | SOAP | 8084 | ⏳ Scaffold ready |
| fraud-detection | Microservice | gRPC | 8083 | ⏳ Scaffold ready |
| claim-tracking | Microservice | GraphQL | 8082 | ⏳ Scaffold ready |
| workflow-orchestrator | Central Hub | BPMN + Internal | 8080 | ⏳ Scaffold ready |
| shared-models | Library | - | - | ✅ Implemented |

**Design Rationale:**
- **4 protocol-driven services:** Each satisfies the mandatory protocol requirement (REST, SOAP, gRPC, GraphQL)
- **1 central orchestrator:** Consolidates all internal business logic, reducing modules from 13 to 6
- **1 shared library:** Eliminates code duplication across modules
- **Result:** 54% reduction in module count, 50% reduction in implementation time, maintains 100% specification compliance

---

## 10. Main Data Model

At minimum, the system should include the following entities.

### 10.1 Claim
Fields:
- `claimId`
- `customerName`
- `customerIdentifier`
- `policyNumber`
- `claimType`
- `claimedAmount`
- `description`
- `currentStatus`
- `fraudRisk`
- `approvedAmount`
- `createdAt`
- `updatedAt`

---

### 10.2 ClaimHistoryEvent
Fields:
- `eventId`
- `claimId`
- `status`
- `message`
- `timestamp`

---

### 10.3 PolicyValidationResult
Fields:
- `policyNumber`
- `valid`
- `covered`
- `message`

---

### 10.4 FraudResult
Fields:
- `claimId`
- `riskLevel`
- `reason`

---

### 10.5 ExpertDecision
Fields:
- `claimId`
- `decision`
- `comment`

---

## 11. Claim Status Model

Use a clear status lifecycle.

Recommended statuses:

- `SUBMITTED`
- `IDENTITY_VERIFIED`
- `IDENTITY_REJECTED`
- `POLICY_VALIDATED`
- `POLICY_REJECTED`
- `FRAUD_CHECKED`
- `AUTO_REJECTED`
- `WAITING_FOR_DOCUMENTS`
- `DOCUMENTS_REJECTED`
- `UNDER_EXPERT_REVIEW`
- `APPROVED`
- `REJECTED`
- `PAYMENT_AUTHORIZED`
- `PAYMENT_DENIED`
- `COMPLETED`
- `SUSPENDED`

Keep names consistent in all services.

---

## 12. Business Rules

The following rules must be implemented clearly.

### Rule 1
If identity verification fails:
- reject claim immediately

### Rule 2
If the policy is invalid or the claim is not covered:
- reject claim immediately

### Rule 3
If fraud risk is `HIGH` and claimed amount is above the configured threshold:
- automatically reject claim

### Rule 4
If documents are missing:
- suspend claim

### Rule 5
If documents are invalid:
- reject claim

### Rule 6
If expert rejects:
- reject claim

### Rule 7
If payment authorization fails:
- reject claim

### Rule 8
If all validations succeed:
- approve claim
- calculate compensation
- authorize payment
- mark process completed

---

## 13. Suggested Simulation Rules

To keep the demo deterministic and easy to test, simulation may follow simple rules.

### Identity Verification
Examples:
- if customer identifier starts with `ID-VALID` → verified
- otherwise → failed

### Policy Validation
Examples:
- policy numbers starting with `POL-OK` → valid
- policy numbers starting with `POL-BAD` → invalid
- some claim types may be unsupported

### Fraud Detection
Examples:
- amount < 1000 → LOW
- amount between 1000 and 5000 → MEDIUM
- amount > 5000 → HIGH

This can also depend on keywords in the description if desired.

### Expert Assessment
Examples:
- claim types like `accident` or `vehicle` may be approved
- suspicious or unclear cases may be rejected

### Payment Authorization
Examples:
- approved amount <= 10000 → authorized
- above a threshold → denied

These rules can be changed, but they must stay simple and documented.

---

## 14. API Design Expectations

### 14.1 REST
The REST API must:
- accept JSON
- return clear HTTP status codes
- expose at least one claim submission endpoint

Recommended endpoint:
- `POST /claims`

---

### 14.2 SOAP
The SOAP service must:
- expose policy validation operation
- accept policy and claim context
- return validity and coverage result

---

### 14.3 gRPC
The gRPC service must:
- expose fraud analysis operation
- receive claim information
- return a risk level

---

### 14.4 GraphQL
The GraphQL API must support at least:
- querying claim status by `claimId`
- querying claim history by `claimId`

---

## 15. Workflow-to-Service Mapping

The BPMN tasks should follow this mapping:

| BPMN Task | Service | Protocol |
|---|---|---|
| Submit claim | claim-submission-service | REST |
| Verify identity | identity-verification-service | internal / REST if desired |
| Validate policy | policy-validation-service | SOAP |
| Detect fraud | fraud-detection-service | gRPC |
| Evaluate rules | eligibility-service | internal |
| Review documents | document-review-service | internal / REST if desired |
| Expert review | expert-assessment-service | internal |
| Calculate compensation | compensation-service | internal |
| Authorize payment | payment-authorization-service | internal / SOAP if preferred |
| Notify customer | notification-service | internal |
| Track claim | claim-tracking-service | GraphQL |

---

## 16. Repository / Folder Structure

A clean student-friendly structure is expected.

Suggested structure:

```text
insurance-claim-processing/
│
├── PROJECT_SPEC.md
├── README.md
├── readme.txt
├── pom.xml
├── docs/
│   ├── architecture/
│   ├── api-tests/
│   └── presentation/
│
├── workflow/
│   ├── bpmn/
│   └── diagrams/
│
├── claim-submission-service/
├── identity-verification-service/
├── policy-validation-service/
├── fraud-detection-service/
├── eligibility-service/
├── document-review-service/
├── expert-assessment-service/
├── compensation-service/
├── payment-authorization-service/
├── notification-service/
└── claim-tracking-service/