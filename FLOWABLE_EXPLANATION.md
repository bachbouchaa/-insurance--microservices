# Flowable BPMN Integration - Complete Explanation

## What is Flowable?

Flowable is a **BPMN 2.0 workflow engine** that executes business processes defined in XML format. Instead of writing workflow logic in Java code with if/else statements, you define the process flow visually (or in XML) using BPMN notation, and Flowable executes it.

### Why Use Flowable?

1. **Separation of concerns**: Business logic (workflow) is separate from service implementation
2. **Visual representation**: BPMN diagrams show the exact flow
3. **State persistence**: Flowable stores process state in database, enabling resume/audit/monitoring
4. **Standards compliance**: BPMN 2.0 is an industry standard

## How It Was Implemented

### Step 1: Add Flowable Dependency

**File**: `workflow-orchestrator/pom.xml`

```xml
<dependency>
    <groupId>org.flowable</groupId>
    <artifactId>flowable-spring-boot-starter-process</artifactId>
    <version>7.0.1</version>
</dependency>

<!-- H2 database for Flowable process state storage -->
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>runtime</scope>
</dependency>
```

**Why H2?** Flowable needs a database to store:
- Process instance state (which step are we at?)
- Process variables (claim data, decision flags)
- Process history (audit trail)

H2 is an embedded in-memory database - no external database server needed.

---

### Step 2: Configure Flowable

**File**: `workflow-orchestrator/src/main/resources/application.yml`

```yaml
# Flowable BPMN Engine configuration
flowable:
  database-schema-update: true           # Auto-create database tables
  async-executor-activate: true          # Enable async tasks (if needed)
  process-definition-location-prefix: classpath*:/processes/  # Where BPMN files are

# H2 database (embedded, in-memory for Flowable)
spring:
  datasource:
    url: jdbc:h2:mem:flowable           # In-memory database
    driver-class-name: org.h2.Driver
    username: sa
    password:
```

**What happens?**
- On startup, Flowable creates 20+ database tables (ACT_RE_*, ACT_RU_*, ACT_HI_*)
- Flowable scans `/processes/` folder for `*.bpmn20.xml` files
- Each BPMN file is automatically deployed and ready to execute

---

### Step 3: Create BPMN Process Definition

**File**: `workflow-orchestrator/src/main/resources/processes/insurance-claim-flowable.bpmn20.xml`

This is the workflow definition in XML format. Key elements:

#### Start Event
```xml
<startEvent id="startEvent" name="Start Claim Process"/>
```
Entry point when a claim is submitted.

#### Service Tasks (call Java code)
```xml
<serviceTask id="verifyIdentity" 
             name="Verify Identity" 
             flowable:delegateExpression="${identityVerificationDelegate}"/>
```

Each service task references a Spring bean by name. Flowable calls the bean's `execute()` method.

#### XOR Gateway (decision point)
```xml
<exclusiveGateway id="gatewayIdentity" name="Identity OK?"/>
<sequenceFlow id="flowIdentityRejected" 
              sourceRef="gatewayIdentity" 
              targetRef="endIdentityRejected">
  <conditionExpression xsi:type="tFormalExpression">
    ${!identityVerified}
  </conditionExpression>
</sequenceFlow>
<sequenceFlow id="flowIdentityOK" 
              sourceRef="gatewayIdentity" 
              targetRef="validatePolicy">
  <conditionExpression xsi:type="tFormalExpression">
    ${identityVerified}
  </conditionExpression>
</sequenceFlow>
```

**How XOR gateways work:**
- Evaluate conditions based on process variables
- First condition that evaluates to `true` determines the path
- If `identityVerified == false`, go to end event (reject)
- If `identityVerified == true`, continue to next service task

#### End Events (different outcomes)
```xml
<endEvent id="endCompleted" name="Claim Completed"/>
<endEvent id="endIdentityRejected" name="Identity Rejected"/>
<endEvent id="endPolicyRejected" name="Policy Rejected"/>
<!-- ... and 5 more end events for different rejection reasons -->
```

---

### Step 4: Create JavaDelegate Beans

**Files**: `workflow-orchestrator/src/main/java/com/insurance/orchestrator/delegate/*.java`

Each service task in BPMN needs a corresponding Java class:

```java
@Component("identityVerificationDelegate")
public class IdentityVerificationDelegate implements JavaDelegate {
    
    @Override
    public void execute(DelegateExecution execution) {
        // 1. Read variables from process
        String claimId = (String) execution.getVariable("claimId");
        String customerIdentifier = (String) execution.getVariable("customerIdentifier");
        
        // 2. Perform business logic (simulate or call service)
        boolean identityOk = !customerIdentifier.contains("BAD");
        
        // 3. Set variables that gateways use for decisions
        execution.setVariable("identityVerified", identityOk);
        
        // 4. Update claim status in tracking service
        updateClaimStatus(claimId, "IDENTITY_CHECKED");
    }
}
```

**Pattern:**
1. **Read input**: `execution.getVariable("name")`
2. **Execute logic**: Call external services (SOAP/gRPC), simulate, or compute
3. **Set output**: `execution.setVariable("flag", value)` - these variables are used by XOR gateways
4. **Update state**: Notify tracking service

**All 8 delegates:**
1. `IdentityVerificationDelegate` - Checks if customerIdentifier is valid
2. `PolicyValidationDelegate` - Calls SOAP service to validate policy
3. `FraudDetectionDelegate` - Calls gRPC service to detect fraud
4. `RulesEvaluationDelegate` - Applies business rules (high fraud + high amount = auto-reject)
5. `DocumentReviewDelegate` - Simulates document validation
6. `ExpertAssessmentDelegate` - Simulates human expert review
7. `CompensationCalculationDelegate` - Calculates payout amount
8. `PaymentAuthorizationDelegate` - Simulates payment gateway authorization

---

### Step 5: Create Flowable Service

**File**: `workflow-orchestrator/src/main/java/com/insurance/orchestrator/service/FlowableClaimOrchestrationService.java`

```java
@Service
public class FlowableClaimOrchestrationService {
    
    private final RuntimeService runtimeService;  // Flowable API
    
    public ProcessStartResponse startClaimProcess(Claim claim) {
        // Prepare process variables
        Map<String, Object> variables = new HashMap<>();
        variables.put("claimId", claim.getClaimId());
        variables.put("customerName", claim.getCustomerName());
        variables.put("customerIdentifier", claim.getCustomerIdentifier());
        variables.put("policyNumber", claim.getPolicyNumber());
        variables.put("claimType", claim.getClaimType());
        variables.put("claimedAmount", claim.getClaimedAmount());
        variables.put("description", claim.getDescription());
        
        // Start the process (executes entire workflow synchronously)
        ProcessInstance processInstance = runtimeService
            .startProcessInstanceByKey(
                "insuranceClaimProcess",    // Process ID from BPMN file
                claim.getClaimId(),          // Business key (for tracking)
                variables                    // Initial process variables
            );
        
        // Process has completed at this point (no wait states)
        String finalStatus = getCurrentStatus(claim.getClaimId());
        
        return new ProcessStartResponse(
            processInstance.getId(),
            finalStatus,
            "Flowable BPMN",
            claim.getClaimId()
        );
    }
}
```

**Key points:**
- `RuntimeService` is Flowable's main API for starting/querying processes
- `startProcessInstanceByKey()` launches the workflow defined in BPMN
- Process executes synchronously (no async wait states), so it completes immediately
- Business key links the process instance to our claim ID

---

### Step 6: Add REST Endpoint

**File**: `workflow-orchestrator/src/main/java/com/insurance/orchestrator/controller/WorkflowOrchestrationController.java`

```java
@PostMapping("/internal/workflow/flowable/claims")
@Operation(summary = "Submit claim using Flowable BPMN workflow")
public ResponseEntity<ProcessStartResponse> submitClaimFlowable(@RequestBody Claim claim) {
    log.info("[Flowable] Received claim: {}", claim.getClaimId());
    ProcessStartResponse response = flowableClaimOrchestrationService.startClaimProcess(claim);
    return ResponseEntity.ok(response);
}
```

**Usage:**
```bash
curl -X POST http://localhost:8080/internal/workflow/flowable/claims \
  -H 'Content-Type: application/json' \
  -d '{"claimId":"FLOWABLE-TEST-1", ... }'
```

**Response:**
```json
{
  "processInstanceId": "2e21c719-2374-11f1-97df-0242fa551f92",
  "finalStatus": "COMPLETED",
  "orchestrationEngine": "Flowable BPMN",
  "claimId": "FLOWABLE-TEST-1"
}
```

---

## How Flowable Execution Works

### Sequence of Events (Example: Approved Claim)

1. **REST call** to `/internal/workflow/flowable/claims`
2. **Service creates** process variables map
3. **RuntimeService.startProcessInstanceByKey()** is called
4. **Flowable starts** the process:
   - Reaches first service task: `verifyIdentity`
   - Calls `identityVerificationDelegate.execute()`
   - Delegate sets `identityVerified = true`
5. **XOR Gateway**: `gatewayIdentity`
   - Evaluates `${identityVerified}` → true
   - Takes the "continue" path to `validatePolicy`
6. **Service task**: `validatePolicy`
   - Calls `policyValidationDelegate.execute()`
   - Delegate makes SOAP call to policy-validation-service
   - SOAP response: policy is valid
   - Sets `policyValid = true`
7. **XOR Gateway**: `gatewayPolicy`
   - Evaluates `${policyValid}` → true
   - Continues to `detectFraud`
8. **Service task**: `detectFraud`
   - Calls `fraudDetectionDelegate.execute()`
   - Delegate makes gRPC call to fraud-detection-service
   - gRPC response: risk level = MEDIUM
   - Sets `fraudRiskLevel = "MEDIUM"`
9. **Service task**: `evaluateRules`
   - Checks if `fraudRiskLevel == HIGH && claimedAmount > 5000`
   - No → sets `autoReject = false`
10. **XOR Gateway**: `gatewayRules`
    - Evaluates `${autoReject}` → false
    - Continues to `reviewDocuments`
11. **Service task**: `reviewDocuments`
    - Simulates document check
    - Sets `documentStatus = "VALID"`
12. **XOR Gateway**: `gatewayDocuments`
    - Evaluates `${documentStatus == 'VALID'}` → true
    - Continues to `expertAssessment`
13. **Service task**: `expertAssessment`
    - Simulates expert review
    - Sets `expertApproved = true`
14. **XOR Gateway**: `gatewayExpert`
    - Evaluates `${expertApproved}` → true
    - Continues to `calculateCompensation`
15. **Service task**: `calculateCompensation`
    - Calculates payout (e.g., 100% of claimed amount)
    - Sets `approvedAmount = 2500.00`
16. **Service task**: `authorizePayment`
    - Simulates payment gateway call
    - Sets `paymentAuthorized = true`
17. **XOR Gateway**: `gatewayPayment`
    - Evaluates `${paymentAuthorized}` → true
    - Goes to `endCompleted`
18. **End event**: `endCompleted`
    - Process finishes
    - Final status: COMPLETED

---

## BPMN Elements Used

### XOR Gateway (Exclusive Gateway)
- Symbol: Diamond ♦
- Chooses **one** outgoing path based on conditions
- Example: If identity fails, reject immediately; if identity OK, continue

### Service Task
- Symbol: Rectangle with gear icon ⚙
- Executes Java code via JavaDelegate
- Can call external services (REST/SOAP/gRPC)

### Sequence Flow
- Symbol: Arrow →
- Connects elements in the process
- Can have conditions (on gateway outflows)

### End Event
- Symbol: Circle with thick border ◉
- Terminates the process
- Multiple end events = different outcomes

---

## Comparison: Manual vs Flowable

### Before (Manual Orchestration)

**File**: `ClaimOrchestrationService.java`

```java
public Claim orchestrateClaim(Claim claim) {
    // Step 1: Identity
    if (!verifyIdentity(claim)) {
        claim.setStatus("IDENTITY_REJECTED");
        return claim;
    }
    
    // Step 2: Policy (SOAP)
    if (!validatePolicy(claim)) {
        claim.setStatus("POLICY_REJECTED");
        return claim;
    }
    
    // Step 3: Fraud (gRPC)
    String fraudLevel = detectFraud(claim);
    if ("HIGH".equals(fraudLevel) && claim.getAmount() > 5000) {
        claim.setStatus("AUTO_REJECTED");
        return claim;
    }
    
    // ... 5 more steps with nested if/else
    
    claim.setStatus("COMPLETED");
    return claim;
}
```

**Problems:**
- Hard to visualize the workflow
- Business logic mixed with orchestration
- No process state persistence
- Changes require code recompilation

### After (Flowable BPMN)

**File**: `insurance-claim-flowable.bpmn20.xml`

```xml
<process id="insuranceClaimProcess" name="Insurance Claim Process">
  <startEvent id="startEvent"/>
  <serviceTask id="verifyIdentity" flowable:delegateExpression="${identityVerificationDelegate}"/>
  <exclusiveGateway id="gatewayIdentity"/>
  <sequenceFlow sourceRef="gatewayIdentity" targetRef="endRejected">
    <conditionExpression>${!identityVerified}</conditionExpression>
  </sequenceFlow>
  <!-- ... rest of workflow -->
</process>
```

**Benefits:**
- Visual workflow (can be edited in Flowable Modeler)
- Each delegate is focused (single responsibility)
- Process state is persisted
- Can monitor/query running processes via Flowable API

---

## How to Test Flowable

### Option 1: Automated Demo

```bash
./run-demo.sh --pedagogic
```

This runs all 8 scenarios and saves a transcript to `.demo-transcripts/demo-transcript.log`.

### Option 2: Manual Test

```bash
# Start services
./run-demo.sh --keep-running &

# Test Flowable endpoint directly
curl -X POST http://localhost:8080/internal/workflow/flowable/claims \
  -H 'Content-Type: application/json' \
  -d '{
    "claimId": "FLOWABLE-MANUAL-TEST",
    "customerName": "John Doe",
    "customerIdentifier": "ID-VALID-999",
    "policyNumber": "POL-OK-999",
    "claimType": "Medical",
    "claimedAmount": 3000.00,
    "description": "Testing Flowable BPMN"
  }'

# Check logs for [Flowable] messages
tail -f .demo-logs/workflow-orchestrator.log | grep "\[Flowable\]"
```

### Option 3: Via Swagger UI

1. Open http://localhost:8080/swagger-ui.html
2. Find endpoint: `POST /internal/workflow/flowable/claims`
3. Click "Try it out"
4. Fill in the JSON body
5. Execute
6. See response with `processInstanceId` and `finalStatus`

---

## Delegates Explained

Each delegate follows this pattern:

```java
@Component("beanName")  // Must match BPMN delegateExpression
public class SomeDelegate implements JavaDelegate {
    
    @Override
    public void execute(DelegateExecution execution) {
        // 1. Read inputs
        String claimId = (String) execution.getVariable("claimId");
        
        // 2. Execute logic
        boolean result = doSomeCheck(claimId);
        
        // 3. Set outputs (for gateways)
        execution.setVariable("someFlag", result);
        
        // 4. Update tracking (optional)
        updateClaimStatus(claimId, "NEW_STATUS");
    }
}
```

### Example: PolicyValidationDelegate

```java
@Component("policyValidationDelegate")
public class PolicyValidationDelegate implements JavaDelegate {
    
    @Autowired
    private PolicyValidationClient policyValidationClient;  // SOAP client
    
    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String policyNumber = (String) execution.getVariable("policyNumber");
        String claimType = (String) execution.getVariable("claimType");
        
        log.info("[Flowable] Policy validation for claimId={}, policyNumber={}", 
                 claimId, policyNumber);
        
        // Call SOAP service
        PolicyValidationResponse response = policyValidationClient
            .validatePolicy(policyNumber, claimType);
        
        boolean policyOk = response.isValid() && response.isCovered();
        
        // Set variable for gateway decision
        execution.setVariable("policyValid", policyOk);
        
        if (!policyOk) {
            updateClaimStatus(claimId, "POLICY_REJECTED");
        }
        
        log.info("[Flowable] Policy validation result: {}", policyOk);
    }
}
```

**What happens:**
1. Flowable reaches `<serviceTask id="validatePolicy" flowable:delegateExpression="${policyValidationDelegate}"/>`
2. Flowable looks up Spring bean named `policyValidationDelegate`
3. Calls `execute(DelegateExecution execution)`
4. Delegate makes **SOAP call** to policy-validation-service (port 8084)
5. Delegate sets `policyValid` variable based on SOAP response
6. Flowable continues to next gateway
7. Gateway evaluates `${policyValid}`:
   - If false → go to end event `POLICY_REJECTED`
   - If true → continue to next service task

---

## Why Each Rejection Happens (Scenarios)

### Scenario 1: APPROVED
- **Input**: `customerIdentifier=ID-VALID-101`, `policyNumber=POL-OK-101`, `claimedAmount=2500`
- **Flow**: All checks pass → XOR gateways always take "continue" path → reaches `endCompleted`
- **Result**: `COMPLETED`

### Scenario 2: IDENTITY_REJECTED
- **Input**: `customerIdentifier=ID-BAD-201`
- **Flow**: `identityVerificationDelegate` sets `identityVerified=false` → XOR gateway evaluates `${!identityVerified}` → routes to `endIdentityRejected`
- **Result**: `IDENTITY_REJECTED`

### Scenario 3: POLICY_REJECTED
- **Input**: `policyNumber=POL-BAD-202`
- **Flow**: Identity OK → `policyValidationDelegate` calls SOAP → SOAP returns `valid=false` → delegate sets `policyValid=false` → XOR gateway routes to `endPolicyRejected`
- **Result**: `POLICY_REJECTED`
- **SOAP call**: The delegate makes this SOAP request:
  ```xml
  <pol:ValidatePolicyRequest>
    <pol:policyNumber>POL-BAD-202</pol:policyNumber>
    <pol:claimType>Medical</pol:claimType>
  </pol:ValidatePolicyRequest>
  ```
- **SOAP response**: 
  ```xml
  <pol:ValidatePolicyResponse>
    <pol:valid>false</pol:valid>
    <pol:covered>false</pol:covered>
    <pol:message>Policy POL-BAD-202 not found or invalid</pol:message>
  </pol:ValidatePolicyResponse>
  ```

### Scenario 4: SUSPENDED
- **Input**: `customerIdentifier=ID-VALID-102` (special marker)
- **Flow**: Identity/Policy/Fraud OK → `documentReviewDelegate` detects "102" → sets `documentStatus="MISSING"` → XOR gateway routes to `endSuspended`
- **Result**: `SUSPENDED`

### Scenario 5: DOCUMENTS_REJECTED
- **Input**: `customerIdentifier=ID-VALID-203`
- **Flow**: Identity/Policy/Fraud OK → `documentReviewDelegate` detects "203" → sets `documentStatus="INVALID"` → XOR gateway routes to `endDocumentsRejected`
- **Result**: `DOCUMENTS_REJECTED`

### Scenario 6: EXPERT_REJECTED
- **Input**: `customerIdentifier=ID-VALID-204`
- **Flow**: All checks pass until expert → `expertAssessmentDelegate` detects "204" → sets `expertApproved=false` → XOR gateway routes to `endExpertRejected`
- **Result**: `REJECTED`

### Scenario 7: PAYMENT_FAILED
- **Input**: `customerIdentifier=ID-VALID-205`
- **Flow**: Everything approved, compensation calculated → `paymentAuthorizationDelegate` detects "205" → sets `paymentAuthorized=false` → XOR gateway routes to `endPaymentFailed`
- **Result**: `REJECTED`

### Scenario 8: HIGH_FRAUD
- **Input**: `claimedAmount=9000`, `description="suspicious staged accident"`
- **Flow**: Identity/Policy OK → `fraudDetectionDelegate` calls gRPC → gRPC returns `riskLevel=HIGH` → `rulesEvaluationDelegate` evaluates `HIGH + amount>5000` → sets `autoReject=true` → XOR gateway routes to `endAutoRejected`
- **Result**: `AUTO_REJECTED`
- **gRPC call**: The delegate sends this proto message:
  ```protobuf
  FraudDetectionRequest {
    claimId: "CLAIM-XXX"
    claimType: "Property"
    claimedAmount: 9000.00
    description: "suspicious staged accident..."
  }
  ```
- **gRPC response**:
  ```protobuf
  FraudDetectionResponse {
    riskLevel: HIGH
    reason: "High-value property claim with fraud indicators"
  }
  ```

---

## BPMN Gateways in Detail

### XOR Gateway (Exclusive Gateway)

**Symbol**: ♦ (diamond)

**Purpose**: Choose exactly ONE path based on conditions

**Example from our workflow:**
```xml
<exclusiveGateway id="gatewayIdentity" name="Identity OK?"/>

<!-- Path 1: Identity failed -->
<sequenceFlow id="flowIdentityRejected" 
              sourceRef="gatewayIdentity" 
              targetRef="endIdentityRejected">
  <conditionExpression xsi:type="tFormalExpression">
    ${!identityVerified}
  </conditionExpression>
</sequenceFlow>

<!-- Path 2: Identity OK -->
<sequenceFlow id="flowIdentityOK" 
              sourceRef="gatewayIdentity" 
              targetRef="validatePolicy">
  <conditionExpression xsi:type="tFormalExpression">
    ${identityVerified}
  </conditionExpression>
</sequenceFlow>
```

**How it evaluates:**
1. Flowable reaches the gateway
2. Evaluates each outgoing sequence flow's condition
3. First condition that returns `true` is taken
4. If `identityVerified == false`, first condition (`${!identityVerified}`) is true → reject
5. If `identityVerified == true`, second condition (`${identityVerified}`) is true → continue

**Expression syntax:**
- `${variable}` - Get variable value
- `${!variable}` - Boolean NOT
- `${variable == 'VALUE'}` - String equality
- `${variable > 100}` - Numeric comparison
- `${var1 && var2}` - Logical AND

---

## Demo Script Modes

### Basic Mode (default)
```bash
./run-demo.sh
```
- Builds project
- Starts all 5 services
- Runs 8 scenarios
- Validates all protocols
- Keeps services running
- Shows summary

### Pedagogic Mode
```bash
./run-demo.sh --pedagogic
```
- Everything in basic mode PLUS:
- Records full console output to transcript file
- Shows intro explaining what will be demonstrated
- Shows Swagger URLs at the end
- Keeps services running for manual exploration

**Transcript saved to:** `.demo-transcripts/demo-transcript.log`

### Stop Mode
```bash
./run-demo.sh --stop
```
- Stops all running services gracefully
- Kills processes on demo ports

---

## Files Structure

```
workflow-orchestrator/
├── pom.xml                                      # Added Flowable + H2 dependencies
├── src/main/resources/
│   ├── application.yml                          # Flowable + H2 datasource config
│   └── processes/
│       └── insurance-claim-flowable.bpmn20.xml  # BPMN workflow definition
├── src/main/java/com/insurance/orchestrator/
│   ├── controller/
│   │   └── WorkflowOrchestrationController.java  # Added /flowable/claims endpoint
│   ├── service/
│   │   ├── ClaimOrchestrationService.java        # Original manual orchestration
│   │   └── FlowableClaimOrchestrationService.java # NEW: Flowable orchestration
│   └── delegate/                                  # NEW: 8 JavaDelegate beans
│       ├── IdentityVerificationDelegate.java
│       ├── PolicyValidationDelegate.java        # Calls SOAP service
│       ├── FraudDetectionDelegate.java          # Calls gRPC service
│       ├── RulesEvaluationDelegate.java
│       ├── DocumentReviewDelegate.java
│       ├── ExpertAssessmentDelegate.java
│       ├── CompensationCalculationDelegate.java
│       └── PaymentAuthorizationDelegate.java
```

---

## Quick Reference

### Start Demo (Pedagogic)
```bash
./run-demo.sh --pedagogic
```

### Test Flowable Endpoint
```bash
curl -X POST http://localhost:8080/internal/workflow/flowable/claims \
  -H 'Content-Type: application/json' \
  -d '{"claimId":"TEST-1","customerName":"Test","customerIdentifier":"ID-VALID-999","policyNumber":"POL-OK-999","claimType":"Medical","claimedAmount":2500,"description":"test"}'
```

### View Swagger UIs
- Orchestrator (Flowable endpoint): http://localhost:8080/swagger-ui.html
- Claim Submission: http://localhost:8081/swagger-ui.html
- Claim Tracking (GraphQL): http://localhost:8082/swagger-ui.html
- Fraud Detection (gRPC docs): http://localhost:8083/swagger-ui.html
- Policy Validation (SOAP): http://localhost:8084/swagger-ui.html

### Check Flowable Logs
```bash
grep "\[Flowable\]" .demo-logs/workflow-orchestrator.log
```

### Stop Services
```bash
./run-demo.sh --stop
```

---

## Key Concepts for Your Professor

1. **BPMN Process**: XML file defining the workflow as a graph of tasks and gateways
2. **Process Engine**: Flowable runtime that executes BPMN processes
3. **Service Task**: Calls Java code (JavaDelegate) to execute business logic
4. **XOR Gateway**: Decision point that routes to ONE path based on conditions
5. **Process Variables**: Data passed through the workflow (like function parameters)
6. **JavaDelegate**: Spring beans that implement service task logic
7. **Process Instance**: One execution of the workflow (one claim submission = one process instance)
8. **Synchronous Execution**: Process runs start-to-finish without wait states (no human tasks)

---

## What to Say in Your Demo

1. **Show the BPMN file** (insurance-claim-flowable.bpmn20.xml):
   - "This is our workflow definition in BPMN 2.0 format"
   - "We have 8 service tasks that call different microservices"
   - "XOR gateways make routing decisions based on validation results"

2. **Explain Flowable integration**:
   - "Flowable is a process engine that executes BPMN workflows"
   - "We added Flowable Spring Boot starter and H2 database"
   - "Each service task maps to a JavaDelegate bean"

3. **Show delegate code** (e.g., PolicyValidationDelegate):
   - "This delegate calls our SOAP policy validation service"
   - "It reads variables from the process execution context"
   - "It sets a variable that the next XOR gateway uses to decide the path"

4. **Run the demo**:
   ```bash
   ./run-demo.sh --pedagogic
   ```
   - "This starts all 5 microservices"
   - "Then runs 8 scenarios covering all workflow branches"
   - "Each scenario tests a different rejection or approval path"

5. **Show Swagger** (after demo completes):
   - "All 5 services have Swagger UI for API testing"
   - Open http://localhost:8080/swagger-ui.html
   - Show POST /internal/workflow/flowable/claims
   - Execute a test claim and show the response

6. **Show logs**:
   ```bash
   grep "\[Flowable\]" .demo-logs/workflow-orchestrator.log
   ```
   - "Here you can see each delegate executing in sequence"
   - "Identity check → Policy SOAP call → Fraud gRPC call → etc."

---

## Evaluation Criteria Coverage

| Requirement | Implementation | Points |
|------------|----------------|--------|
| Workflow with pools and 2+ partners | BPMN process with service tasks calling external services (SOAP policy validation, gRPC fraud detection) | 15 |
| Workflow uses gates (XOR/AND) | 7 XOR gateways in BPMN file for decision routing | 15 |
| REST resource | 7 REST endpoints across claim-submission + orchestrator | 30 |
| SOAP service | Policy validation service (port 8084, WSDL available) | 30 |
| gRPC API | Fraud detection service (port 9091, proto definitions) | 20 |
| GraphQL API | Claim tracking service (port 8082, schema introspection) | 20 |
| API tests and documentation | Swagger UI on all 5 services + API_TESTS.md + automated demo script | 30 |
| Correct execution | Demo script validates 8 scenarios, all pass | 40 |
| Microservices deployment | 5 independent Spring Boot services with Maven multi-module build | 50 |

**Total**: 250 points

**Extra points**:
- Flowable BPMN engine (not just code-based orchestration)
- H2 embedded database
- Error handling in delegates
- Comprehensive logging with [Flowable] tags
- Swagger for all protocols (even SOAP/gRPC/GraphQL)
- Pedagogic demo with transcript recording
- GraphQL introspection and history queries

---

## Troubleshooting

### If Flowable doesn't start
```bash
# Check logs for Flowable errors
grep -i "flowable\|error\|exception" .demo-logs/workflow-orchestrator.log
```

Common issues:
- Missing H2 dependency → Add to pom.xml
- Duplicate `spring:` key in YAML → Merge into one spring: block
- XML entity error (`&`) in BPMN → Use `&amp;` for ampersands
- BPMN validation error → Check that all gateway paths have conditions

### If services don't stop
```bash
# Force stop all services
./run-demo.sh --stop

# Or manually kill
ss -tlnp | grep -E "8080|8081|8082|8083|8084|9091"
kill <PID>
```

---

## Next Steps (Optional Enhancements)

1. **Add Flowable UI**: Deploy web UI to visualize running processes
2. **Add async tasks**: Enable human tasks or timers in workflow
3. **Database persistence**: Replace H2 with PostgreSQL for production
4. **Process monitoring**: Add Flowable REST API endpoints to query process state
5. **BPMN visual editor**: Edit BPMN in Flowable Modeler instead of raw XML
