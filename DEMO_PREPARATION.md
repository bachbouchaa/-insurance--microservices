# Demo Preparation - What You Need to Know

## Quick Start for Tomorrow's Demo

### 1. Run the Demo
```bash
./run-demo.sh --pedagogic
```

This single command does everything:
- Builds all services
- Starts all 5 microservices
- Runs 8 test scenarios
- Shows you all Swagger URLs
- Keeps services running for manual testing
- Saves full output to `.demo-transcripts/demo-transcript.log`

### 2. Stop Services After Demo
```bash
./run-demo.sh --stop
```

---

## What to Say to Your Professor

### "What did you build?"

"I built an end-to-end insurance claim processing system with 5 microservices that communicate using 4 different protocols: REST, SOAP, gRPC, and GraphQL. The workflow is orchestrated by Flowable, a BPMN 2.0 process engine."

### "Show me the architecture"

**5 Microservices:**
1. **Claim Submission Service** (port 8081) - REST API where customers submit claims
2. **Policy Validation Service** (port 8084) - SOAP service that checks if policy is valid
3. **Fraud Detection Service** (port 9091) - gRPC service that analyzes fraud risk
4. **Claim Tracking Service** (port 8082) - GraphQL API to query claim status and history
5. **Workflow Orchestrator** (port 8080) - Flowable BPMN engine that coordinates everything

**Communication Flow:**
- Customer → REST → Orchestrator → SOAP + gRPC → Final Decision → GraphQL tracking

### "What is BPMN?"

"BPMN stands for Business Process Model and Notation. It's a standard way to define workflows visually. Instead of writing if/else in Java code, I define the workflow in an XML file with tasks and gateways. Flowable engine reads this XML and executes the workflow."

### "Show me the BPMN file"

Open: `workflow-orchestrator/src/main/resources/processes/insurance-claim-flowable.bpmn20.xml`

Point out:
- **Service tasks**: 8 boxes representing each workflow step (identity check, policy validation, etc.)
- **XOR gateways**: 7 diamonds representing decision points (if identity fails, reject immediately)
- **End events**: 8 circles representing different outcomes (approved, rejected for various reasons)

### "How does a service task work?"

"Each service task in BPMN calls a Java class called a JavaDelegate. For example, the 'Validate Policy' task calls PolicyValidationDelegate, which makes a SOAP request to the policy-validation-service. Based on the SOAP response, it sets a variable that the next XOR gateway uses to decide whether to continue or reject the claim."

Show code: `workflow-orchestrator/src/main/java/com/insurance/orchestrator/delegate/PolicyValidationDelegate.java`

---

## Demo Script Walkthrough

### Part 1: Services Start (2-3 minutes)

The script:
1. Builds all microservices with Maven
2. Starts them in background (each writes logs to `.demo-logs/`)
3. Waits for all ports to open (8080, 8081, 8082, 8083, 8084, 9091)
4. Performs health checks to confirm services are responding

**What to say:** "Now all 5 services are running. Each one is an independent Spring Boot application."

### Part 2: Scenario Testing (5-7 minutes)

The script runs 8 scenarios:

1. **APPROVED** - Happy path, everything passes
2. **IDENTITY_REJECTED** - Customer ID is invalid
3. **POLICY_REJECTED** - Policy doesn't cover the claim (SOAP call fails)
4. **SUSPENDED** - Documents are missing
5. **DOCUMENTS_REJECTED** - Documents are invalid
6. **EXPERT_REJECTED** - Human expert denies the claim
7. **PAYMENT_FAILED** - Payment authorization fails
8. **HIGH_FRAUD** - Fraud risk is too high (gRPC returns HIGH)

**What to say:** "Each scenario tests a different path through the workflow. The XOR gateways route the claim to different end states based on validation results."

### Part 3: GraphQL Query

The script queries claim history using GraphQL to show the tracking service.

**What to say:** "Finally, we use GraphQL to query the claim status and full event history. GraphQL lets us request exactly the fields we need in one query."

### Part 4: Swagger UIs (3-5 minutes)

After scenarios complete, services stay running. You can show:

- http://localhost:8080/swagger-ui.html - Orchestrator endpoints (including Flowable)
- http://localhost:8081/swagger-ui.html - Claim submission REST API
- http://localhost:8082/swagger-ui.html - GraphQL tracking endpoint
- http://localhost:8083/swagger-ui.html - gRPC fraud detection (HTTP wrapper for demo)
- http://localhost:8084/swagger-ui.html - SOAP policy validation endpoint

**What to say:** "All services have Swagger UI for interactive API testing. Even SOAP and gRPC are documented here for demonstration purposes."

**Demo a live request:**
1. Open http://localhost:8080/swagger-ui.html
2. Find `POST /internal/workflow/flowable/claims`
3. Click "Try it out"
4. Fill in JSON (use a valid customer ID like ID-VALID-999 and policy POL-OK-999)
5. Execute
6. Show response with `processInstanceId` and `finalStatus`

---

## Key Technical Points

### 1. Microservices Architecture
- Each service is independent (can be deployed separately)
- Maven multi-module project
- Each service has its own pom.xml and main application class

### 2. Protocol Diversity
- **REST**: Standard HTTP JSON API (claim submission, orchestrator)
- **SOAP**: XML-based web service with WSDL (policy validation)
- **gRPC**: Binary protocol with Protocol Buffers (fraud detection)
- **GraphQL**: Query language for APIs (claim tracking)

### 3. Workflow Orchestration
- **Flowable engine** embedded in orchestrator service
- **BPMN 2.0** process definition in XML
- **JavaDelegate** beans implement each step
- **XOR gateways** for decision routing
- **Process variables** for data flow

### 4. BPMN Elements
- **Service Task**: Calls Java code (JavaDelegate)
- **XOR Gateway**: Choose one path based on condition
- **Sequence Flow**: Arrows connecting elements
- **End Event**: Process termination (8 different outcomes)
- **Condition Expression**: `${variableName == value}` syntax

---

## Workflow Paths (What Happens in Each Scenario)

### Scenario 1: APPROVED ✓

**Input:**
- customerIdentifier: `ID-VALID-101`
- policyNumber: `POL-OK-101`
- claimedAmount: `2500.00`

**Execution Flow:**
1. Identity check → PASS (ID-VALID-101 doesn't contain "BAD")
2. XOR gateway → continue
3. Policy validation → SOAP call → PASS (POL-OK-101 is valid)
4. XOR gateway → continue
5. Fraud detection → gRPC call → MEDIUM risk
6. Rules evaluation → NOT auto-reject (medium risk, amount < threshold)
7. XOR gateway → continue
8. Document review → PASS (no special marker)
9. XOR gateway → continue
10. Expert assessment → APPROVE (no rejection marker)
11. XOR gateway → continue
12. Compensation calculation → $2500
13. Payment authorization → PASS (no failure marker)
14. XOR gateway → go to COMPLETED end event
15. **Final Status: COMPLETED**

---

### Scenario 3: POLICY_REJECTED ✗

**Input:**
- customerIdentifier: `ID-VALID-202`
- policyNumber: `POL-BAD-202`

**Execution Flow:**
1. Identity check → PASS
2. XOR gateway → continue
3. Policy validation → **SOAP call to port 8084**
   ```xml
   <ValidatePolicyRequest>
     <policyNumber>POL-BAD-202</policyNumber>
     <claimType>Medical</claimType>
   </ValidatePolicyRequest>
   ```
   **SOAP Response:**
   ```xml
   <ValidatePolicyResponse>
     <valid>false</valid>
     <covered>false</covered>
     <message>Policy POL-BAD-202 not found</message>
   </ValidatePolicyResponse>
   ```
4. PolicyValidationDelegate sets `policyValid = false`
5. XOR gateway evaluates `${!policyValid}` → **TRUE**
6. Gateway routes to **endPolicyRejected**
7. **Final Status: POLICY_REJECTED**

**Why it fails:** The SOAP service checks if policy number starts with "POL-BAD" and returns invalid response.

---

### Scenario 8: HIGH_FRAUD ✗

**Input:**
- claimedAmount: `9000.00`
- description: `"suspicious staged accident"`

**Execution Flow:**
1. Identity check → PASS
2. Policy validation (SOAP) → PASS
3. Fraud detection → **gRPC call to port 9091**
   ```protobuf
   FraudDetectionRequest {
     claimId: "CLAIM-XXX"
     claimType: "Property"
     claimedAmount: 9000.00
     description: "suspicious staged accident..."
   }
   ```
   **gRPC Response:**
   ```protobuf
   FraudDetectionResponse {
     riskLevel: HIGH
     reason: "High-value property claim with fraud indicators"
   }
   ```
4. FraudDetectionDelegate sets `fraudRiskLevel = "HIGH"`
5. Rules evaluation → Check: `HIGH risk AND amount > 5000` → **TRUE**
6. RulesEvaluationDelegate sets `autoReject = true`
7. XOR gateway evaluates `${autoReject}` → **TRUE**
8. Gateway routes to **endAutoRejected**
9. **Final Status: AUTO_REJECTED**

**Why it fails:** The gRPC service detects high-value claim with fraud keywords ("suspicious", "staged") and returns HIGH risk. The rules engine auto-rejects HIGH risk claims above $5000.

---

## Evaluation Criteria - How We Meet Them

| Requirement | How We Implement It |
|-------------|---------------------|
| **Workflow with pools and 2+ partners** (15 pts) | BPMN process with service tasks calling external partners: SOAP policy validation service, gRPC fraud detection service |
| **Workflow uses gates (XOR/AND)** (15 pts) | 7 XOR gateways in BPMN file: gatewayIdentity, gatewayPolicy, gatewayRules, gatewayDocuments, gatewayExpert, gatewayPayment |
| **REST resource** (30 pts) | 7 REST endpoints: claim submission (/claims), orchestrator workflows (/internal/workflow/claims, /flowable/claims), status checks |
| **SOAP service** (30 pts) | Policy validation service (port 8084) with WSDL at /ws?wsdl, validates policy coverage |
| **gRPC API** (20 pts) | Fraud detection service (port 9091) with FraudDetectionService proto, returns risk levels |
| **GraphQL API** (20 pts) | Claim tracking service (port 8082) with query types: claim(), claimHistory(), schema introspection |
| **API tests and documentation** (30 pts) | Swagger UI on all 5 services, API_TESTS.md with curl examples, automated demo script validates all protocols |
| **Correct execution** (40 pts) | Demo script runs 8 scenarios covering all workflow branches, validates expected outcomes |
| **Microservices deployment** (50 pts) | Maven multi-module project, 5 independent Spring Boot services, can run/stop independently |

**Total: 250 points**

**Extra points earned:**
- Flowable BPMN engine (industry-standard workflow orchestration)
- H2 embedded database for process state
- Comprehensive error handling in all delegates
- Extensive logging with [Flowable] tags
- Swagger documentation for ALL protocols (even SOAP/gRPC)
- Pedagogic demo script with transcript recording
- GraphQL schema introspection and history tracking

---

## What Makes This Project Good

### 1. Complete Protocol Coverage
- Not just REST (easy), but also SOAP (legacy), gRPC (modern), GraphQL (flexible)
- Each protocol serves a purpose:
  - REST: Easy web integration (claim submission)
  - SOAP: Enterprise integration (policy systems)
  - gRPC: High-performance service-to-service (fraud detection)
  - GraphQL: Flexible querying (tracking with history)

### 2. Real Workflow Engine
- Using Flowable (not just code with if/else) shows understanding of process automation
- BPMN is industry standard (banks, insurance companies use it)
- Process state persistence enables monitoring and audit

### 3. Comprehensive Testing
- Automated demo validates ALL workflow paths
- 8 scenarios cover: approval, 7 rejection reasons
- Every XOR gateway is tested
- Every protocol is exercised

### 4. Professional Documentation
- Swagger UI on every service (interactive testing)
- Markdown documentation with curl examples
- Code explanations with FLOWABLE_EXPLANATION.md
- Demo transcript recording

---

## Cheat Sheet for Questions

**Q: "What is Flowable?"**
A: "Flowable is a BPMN 2.0 workflow engine. It executes business processes defined in XML. I define the workflow with tasks and gateways, and Flowable handles the execution and state management."

**Q: "Why use BPMN instead of code?"**
A: "BPMN separates business logic from implementation. The workflow is visual and follows a standard. Changes to the process don't require recompiling Java code. Plus, Flowable stores process state in a database for monitoring."

**Q: "How does the XOR gateway work?"**
A: "XOR gateway is a decision point. It evaluates conditions on outgoing paths and takes the first one that's true. For example, after identity check, if the identityVerified variable is false, it routes to the rejection end event. If true, it continues to policy validation."

**Q: "What happens when you submit a claim?"**
A: "The claim-submission-service receives the REST request, generates a claim ID, saves it to tracking service, then posts it to the workflow orchestrator. The orchestrator starts a Flowable process instance. Flowable executes each service task in sequence, calling JavaDelegates. Each delegate performs a check (SOAP policy call, gRPC fraud call, etc.) and sets variables. XOR gateways use those variables to route the claim to the right outcome."

**Q: "Show me SOAP working"**
A: Open http://localhost:8084/swagger-ui.html, show the POST /ws endpoint, execute with POL-OK-101 (pass) and POL-BAD-202 (fail).

**Q: "Show me gRPC working"**
A: Point to logs: `grep "gRPC" .demo-logs/workflow-orchestrator.log` shows gRPC calls. Or open http://localhost:8083/swagger-ui.html and use the HTTP demo wrapper.

**Q: "Show me GraphQL working"**
A: Open http://localhost:8082/swagger-ui.html, show POST /graphql, run a query for a claim ID from the demo transcript.

**Q: "Run it live"**
A: Execute `./run-demo.sh --pedagogic` and walk through the output. After completion, open Swagger UIs and make a live test request.

---

## If Something Goes Wrong

### Services won't start
```bash
# Check if ports are in use
ss -tlnp | grep -E "8080|8081|8082|8083|8084|9091"

# Force stop
./run-demo.sh --stop

# Check build errors
mvn clean package -DskipTests
```

### Flowable errors in logs
```bash
# Check orchestrator logs for Flowable errors
grep -i "flowable\|error" .demo-logs/workflow-orchestrator.log
```

Common issues:
- Missing H2 dependency (already fixed)
- BPMN XML validation error (already fixed - we escaped `&` to `&amp;`)

### Demo script fails
- Make sure you have Java, Maven, curl, ss installed
- Run from project root directory
- Ensure no other services are using the ports

---

## File Organization

```
insurance--microservices/
├── run-demo.sh                              # MAIN DEMO SCRIPT (use --pedagogic mode)
├── README.md                                # Project overview
├── FLOWABLE_EXPLANATION.md                  # Complete Flowable technical guide
├── DEMO_QUICK_REFERENCE.md                  # This file
├── API_TESTS.md                             # Protocol examples
├── .demo-logs/                              # Service logs (created during demo)
├── .demo-pids                               # Service process IDs
├── .demo-transcripts/                       # Demo output recording
│   └── demo-transcript.log                  # Full console output
├── workflow-orchestrator/
│   ├── src/main/resources/processes/
│   │   └── insurance-claim-flowable.bpmn20.xml   # BPMN workflow definition
│   ├── src/main/java/.../delegate/               # 8 JavaDelegate beans
│   └── src/main/java/.../service/
│       └── FlowableClaimOrchestrationService.java # Flowable integration
└── [other services...]
```

---

## Timeline for 20-Minute Presentation

**0-2 min**: Introduction
- Explain the problem: insurance claim processing
- Show architecture diagram (5 microservices, 4 protocols)

**2-5 min**: Show BPMN Workflow
- Open `insurance-claim-flowable.bpmn20.xml` in text editor or browser
- Explain: service tasks, XOR gateways, end events
- Show one JavaDelegate code (PolicyValidationDelegate with SOAP call)

**5-7 min**: Run Demo
```bash
./run-demo.sh --pedagogic
```
- Let it run, narrate what's happening
- Point out: building, starting services, health checks, 8 scenarios

**7-12 min**: Show Swagger UIs
- Open each Swagger UI
- Demonstrate one live API call (orchestrator Flowable endpoint)
- Show the request/response

**12-15 min**: Show Protocol Examples
- **SOAP**: Open policy validation Swagger, show XML structure
- **gRPC**: Show fraud detection logs with gRPC calls
- **GraphQL**: Run a GraphQL query in Swagger UI

**15-18 min**: Explain Technical Choices
- Why Flowable? (BPMN standard, visual workflows, state persistence)
- Why these protocols? (REST for web, SOAP for enterprise, gRPC for performance, GraphQL for flexible querying)
- How XOR gateways work (condition evaluation, routing)

**18-20 min**: Q&A
- Answer professor's questions
- Show logs if needed: `tail .demo-logs/workflow-orchestrator.log`
- Show specific code files if asked

---

## Critical Commands

```bash
# Run full pedagogic demo
./run-demo.sh --pedagogic

# Stop all services
./run-demo.sh --stop

# Manual test of Flowable endpoint
curl -X POST http://localhost:8080/internal/workflow/flowable/claims \
  -H 'Content-Type: application/json' \
  -d '{"claimId":"LIVE-DEMO-1","customerName":"John Smith","customerIdentifier":"ID-VALID-999","policyNumber":"POL-OK-999","claimType":"Medical","claimedAmount":3000,"description":"Live demo for professor"}'

# Check Flowable delegate execution in logs
grep "\[Flowable\]" .demo-logs/workflow-orchestrator.log

# View full demo transcript
cat .demo-transcripts/demo-transcript.log

# Check service health
curl http://localhost:8080/swagger-ui.html
```

---

## Confidence Boosters

1. **The demo script works** - We just tested it successfully with Flowable
2. **All protocols are implemented** - REST, SOAP, gRPC, GraphQL all functional
3. **Flowable integration is complete** - BPMN file deployed, delegates working, process executes
4. **Documentation is comprehensive** - Swagger + markdown + explanation files
5. **8 scenarios cover everything** - Every workflow path is tested

You have a complete, working project that demonstrates all requirements. Just run the demo script, show Swagger, and explain the flow. You'll do great!
