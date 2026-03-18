# WORKFLOW AND BPMN ORCHESTRATION EXPLAINED

## PART 1: WHAT IS WORKFLOW ORCHESTRATION?

### The Problem Without Orchestration

Imagine you have 11 different steps for processing an insurance claim. Without orchestration, you would need to:
- Write lots of if/else statements in code
- Manually track which step comes next
- Handle all the decision logic yourself
- Update the code every time business rules change

This becomes messy very quickly.

### The Solution: Workflow Orchestration

Think of workflow orchestration like a conductor in an orchestra:
- The conductor (workflow engine) knows the entire score (BPMN diagram)
- Each musician (microservice) plays their part when the conductor tells them to
- The conductor handles timing, decisions, and coordination
- If you want to change the music, you change the score, not retrain every musician

**In our project**:
- The BPMN diagram is the "score" - it defines the entire process
- The workflow orchestrator is the "conductor" - it executes the process
- Each microservice is a "musician" - they do their specialized job when called

---

## PART 2: WHAT IS BPMN?

### BPMN = Business Process Model and Notation

BPMN is a standard graphical notation for drawing business processes. It is like a flowchart but with specific symbols that have precise meanings.

### Why Use BPMN?

1. **Visual Understanding**: Non-technical people (business analysts, managers) can understand it
2. **Executable**: The same diagram can be loaded into an engine that executes it automatically
3. **Standard**: Everyone uses the same symbols, no confusion
4. **Documentation**: The diagram IS the documentation

---

## PART 3: BPMN BUILDING BLOCKS

### 3.1 Events (Circles)

Events are things that happen.

**Start Event (Circle with thin border)**
```
O  <-- Thin circle
```
- Where the process begins
- Example: "Claim Submitted" - the process starts when a customer submits a claim

**End Event (Circle with thick border)**
```
⦿  <-- Thick circle
```
- Where the process ends
- Example: "Claim Completed" - the process ends when everything is done

**Intermediate Event (Circle with double border)**
```
◎  <-- Double circle
```
- Something that happens during the process
- Example: "Customer Receives Decision" - customer gets notified

---

### 3.2 Activities (Rectangles)

Activities are work that needs to be done.

**Task (Rectangle with rounded corners)**
```
┌──────────────┐
│  Do Something│
└──────────────┘
```

**Types of Tasks in BPMN**:

1. **Service Task** - Automated task calling a service
   - Example: "Verify Identity" - calls identity verification service
   - Example: "Validate Policy (SOAP)" - calls SOAP web service
   - Example: "Detect Fraud (gRPC)" - calls gRPC service

2. **User Task** - Requires human interaction
   - Example: "Expert Review" - human expert reviews the claim

3. **Script Task** - Executes a script or code
   - Example: Calculate compensation using a formula

---

### 3.3 Gateways (Diamonds)

Gateways control the flow - they make decisions about which path to take.

**XOR Gateway (Exclusive) - Diamond with X inside**
```
    ◇
   / \
  /   \
 A     B
```
- Choose EXACTLY ONE path
- Like "if/else" in programming
- Example: "Identity Verified?" 
  - If YES → continue to policy validation
  - If NO → reject claim

**AND Gateway (Parallel) - Diamond with + inside**
```
    ◇
   /|\
  / | \
 A  B  C
```
- Do ALL paths AT THE SAME TIME (in parallel)
- All paths must complete before continuing
- Example: After approval:
  - Notify customer (path A)
  - Update tracking system (path B)
  - Both must complete before workflow ends

**OR Gateway (Inclusive) - Diamond with O inside**
```
    ◇
   /|\
  / | \
 A  B  C
```
- Do AT LEAST ONE path (could be 1, 2, or all 3)
- Less common than XOR and AND

---

### 3.4 Sequence Flows (Arrows)

Arrows connect elements and show the order.

```
Task A ──→ Task B ──→ Task C
```

Flow goes from left to right or top to bottom.

---

### 3.5 Pools and Lanes

**Pool** - Represents a participant (organization or role)
```
┌─────────────────────────────────────┐
│ Customer Pool                       │
│  [tasks done by customer]           │
└─────────────────────────────────────┘

┌─────────────────────────────────────┐
│ Insurance Company Pool              │
│  [tasks done by insurance company]  │
└─────────────────────────────────────┘
```

**Lane** - Subdivides a pool (different departments or roles within an organization)
```
┌─────────────────────────────────────┐
│ Insurance Company Pool              │
│ ┌─────────────────────────────────┐ │
│ │ Claims Department Lane          │ │
│ │ [tasks]                         │ │
│ └─────────────────────────────────┘ │
│ ┌─────────────────────────────────┐ │
│ │ Finance Department Lane         │ │
│ │ [tasks]                         │ │
│ └─────────────────────────────────┘ │
└─────────────────────────────────────┘
```

**Message Flow** - Communication between pools (dotted arrow)
```
Customer ········> Insurance Company
```

---

## PART 4: OUR INSURANCE CLAIM BPMN WORKFLOW

### 4.1 The Big Picture

We have TWO pools:

1. **Customer Pool** - What the customer does
2. **Insurance Company Pool** - What the insurance company does

They communicate via message flows (dotted arrows).

### 4.2 Customer Pool (Simple)

```
START → Submit Claim (REST) → Wait for Decision → END
```

This is not executable (isExecutable="false") - it is just for documentation to show customer's perspective.

### 4.3 Insurance Company Pool (Detailed - THIS IS THE MAIN WORKFLOW)

This is executable (isExecutable="true") - the workflow engine actually runs this.

**Full Flow**:

```
1. START (Claim Submitted)
   ↓
2. Verify Identity (Service Task)
   ↓
3. Gateway XOR: Identity Verified?
   ├─ NO → REJECT (go to notification)
   └─ YES ↓
4. Validate Policy (SOAP Service Task)
   ↓
5. Gateway XOR: Policy Valid & Covered?
   ├─ NO → REJECT (go to notification)
   └─ YES ↓
6. Detect Fraud (gRPC Service Task)
   ↓
7. Eligibility & Rules (Service Task)
   ↓
8. Gateway XOR: Auto-Reject Triggered?
   ├─ YES → AUTO REJECT (go to notification)
   └─ NO ↓
9. Review Documents (Service Task)
   ↓
10. Gateway XOR: Document Status?
    ├─ MISSING → SUSPEND (go to notification)
    ├─ INVALID → REJECT (go to notification)
    └─ VALID ↓
11. Expert Assessment (Service Task)
    ↓
12. Gateway XOR: Expert Decision?
    ├─ REJECT → REJECT (go to notification)
    └─ APPROVE ↓
13. Calculate Compensation (Service Task)
    ↓
14. Authorize Payment (Service Task)
    ↓
15. Gateway XOR: Payment Authorized?
    ├─ NO → REJECT (go to notification)
    └─ YES ↓
16. Gateway AND (Split - do both in parallel):
    ├─ Notify Customer (approved)
    └─ Update Tracking System
    ↓ (both paths converge)
17. Gateway AND (Join - wait for both to complete)
    ↓
18. END (Claim Completed)

SEPARATE PATHS FOR REJECTION/SUSPENSION:
- Each rejection point → Notify Customer (rejected/suspended)
- Then → END
```

---

## PART 5: HOW THE WORKFLOW ENGINE WORKS

### 5.1 Loading the BPMN

When the workflow-orchestrator service starts:

```java
// Somewhere in the code, the engine loads the BPMN file
ProcessEngine processEngine = ProcessEngines.getDefaultProcessEngine();
RepositoryService repositoryService = processEngine.getRepositoryService();

// Deploy the BPMN file
repositoryService.createDeployment()
    .addClasspathResource("bpmn/insurance-claim-process.bpmn20.xml")
    .deploy();
```

The engine reads the XML, understands all the tasks, gateways, and flows.

### 5.2 Starting a Process Instance

When a customer submits a claim via REST:

```java
// In claim-submission-service
ClaimDTO claim = new ClaimDTO(...);
claimRepository.save(claim);

// Tell workflow orchestrator to start processing this claim
workflowOrchestratorClient.startWorkflow(claim);
```

In workflow orchestrator:

```java
// Start a new process instance
RuntimeService runtimeService = processEngine.getRuntimeService();
Map<String, Object> variables = new HashMap<>();
variables.put("claimId", claim.getClaimId());
variables.put("claimData", claim);

runtimeService.startProcessInstanceByKey("Process_Insurance", variables);
```

This creates a **process instance** - think of it as one execution of the workflow for this specific claim.

### 5.3 Executing Service Tasks

When the engine reaches a Service Task like "Verify Identity":

```java
@Component("identityVerificationService")
public class IdentityVerificationService implements JavaDelegate {
    
    @Override
    public void execute(DelegateExecution execution) {
        // Get claim data from workflow variables
        String customerId = (String) execution.getVariable("customerIdentifier");
        
        // Business logic
        boolean verified = customerId.startsWith("ID-VALID");
        
        // Store result back in workflow variables
        execution.setVariable("identityVerified", verified);
        
        // Update claim status
        claimService.updateStatus(claimId, verified ? 
            ClaimStatus.IDENTITY_VERIFIED : 
            ClaimStatus.IDENTITY_REJECTED);
    }
}
```

The BPMN XML connects the task to this Java class:

```xml
<bpmn:serviceTask id="Task_VerifyIdentity" 
                  name="Verify Identity" 
                  flowable:delegateExpression="${identityVerificationService}">
```

### 5.4 Gateway Decisions

When the engine reaches a Gateway like "Identity Verified?":

```xml
<bpmn:exclusiveGateway id="Gateway_Identity" name="Identity Verified?">
    <bpmn:incoming>Flow_I_2</bpmn:incoming>
    <bpmn:outgoing>Flow_I_3_Fail</bpmn:outgoing>
    <bpmn:outgoing>Flow_I_3_Pass</bpmn:outgoing>
</bpmn:exclusiveGateway>

<!-- Path if identity failed -->
<bpmn:sequenceFlow id="Flow_I_3_Fail" 
                   sourceRef="Gateway_Identity" 
                   targetRef="Task_NotifyCustomerRejected">
    <bpmn:conditionExpression>
        ${identityVerified == false}
    </bpmn:conditionExpression>
</bpmn:sequenceFlow>

<!-- Path if identity passed -->
<bpmn:sequenceFlow id="Flow_I_3_Pass" 
                   sourceRef="Gateway_Identity" 
                   targetRef="Task_ValidatePolicy">
    <bpmn:conditionExpression>
        ${identityVerified == true}
    </bpmn:conditionExpression>
</bpmn:sequenceFlow>
```

The engine evaluates the condition expressions (using workflow variables) and follows the appropriate path.

### 5.5 Calling External Services (SOAP, gRPC)

**For SOAP (Policy Validation)**:

```java
@Component("policyValidationDelegate")
public class PolicyValidationDelegate implements JavaDelegate {
    
    @Autowired
    private WebServiceTemplate soapClient;
    
    @Override
    public void execute(DelegateExecution execution) {
        String policyNumber = (String) execution.getVariable("policyNumber");
        String claimType = (String) execution.getVariable("claimType");
        
        // Make SOAP call
        ValidatePolicyRequest request = new ValidatePolicyRequest();
        request.setPolicyNumber(policyNumber);
        request.setClaimType(claimType);
        
        ValidatePolicyResponse response = (ValidatePolicyResponse) 
            soapClient.marshalSendAndReceive(
                "http://localhost:8084/ws", 
                request
            );
        
        // Store result
        execution.setVariable("policyValid", response.isValid());
        execution.setVariable("policyCovered", response.isCovered());
    }
}
```

**For gRPC (Fraud Detection)**:

```java
@Component("fraudDetectionDelegate")
public class FraudDetectionDelegate implements JavaDelegate {
    
    @Autowired
    private FraudDetectionGrpcClient grpcClient;
    
    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        double amount = (double) execution.getVariable("claimedAmount");
        String description = (String) execution.getVariable("description");
        
        // Make gRPC call
        FraudRequest request = FraudRequest.newBuilder()
            .setClaimId(claimId)
            .setClaimedAmount(amount)
            .setDescription(description)
            .build();
        
        FraudResponse response = grpcClient.detectFraud(request);
        
        // Store result
        execution.setVariable("fraudRisk", response.getRiskLevel());
        execution.setVariable("fraudReason", response.getReason());
    }
}
```

### 5.6 Parallel Execution (AND Gateway)

At the end of approval path:

```xml
<!-- Split: Start two tasks in parallel -->
<bpmn:parallelGateway id="Gateway_ParallelSplit">
    <bpmn:incoming>Flow_PaymentOK</bpmn:incoming>
    <bpmn:outgoing>Flow_ToNotify</bpmn:outgoing>
    <bpmn:outgoing>Flow_ToTrack</bpmn:outgoing>
</bpmn:parallelGateway>

<!-- Task 1: Notify customer -->
<bpmn:serviceTask id="Task_NotifyCustomerApproved" 
                  name="Notify Customer (Approved)"
                  flowable:delegateExpression="${notificationService}">
    <bpmn:incoming>Flow_ToNotify</bpmn:incoming>
    <bpmn:outgoing>Flow_NotifyDone</bpmn:outgoing>
</bpmn:serviceTask>

<!-- Task 2: Update tracking -->
<bpmn:serviceTask id="Task_UpdateTracking" 
                  name="Update Claim Tracking"
                  flowable:delegateExpression="${trackingUpdateService}">
    <bpmn:incoming>Flow_ToTrack</bpmn:incoming>
    <bpmn:outgoing>Flow_TrackDone</bpmn:outgoing>
</bpmn:serviceTask>

<!-- Join: Wait for both to complete -->
<bpmn:parallelGateway id="Gateway_ParallelJoin">
    <bpmn:incoming>Flow_NotifyDone</bpmn:incoming>
    <bpmn:incoming>Flow_TrackDone</bpmn:incoming>
    <bpmn:outgoing>Flow_ToEnd</bpmn:outgoing>
</bpmn:parallelGateway>

<bpmn:endEvent id="End_ClaimCompleted">
    <bpmn:incoming>Flow_ToEnd</bpmn:incoming>
</bpmn:endEvent>
```

The engine executes both tasks AT THE SAME TIME (or as concurrent as possible). The workflow does NOT continue to the end event until BOTH tasks complete.

---

## PART 6: WORKFLOW VARIABLES

The workflow engine maintains a **variable context** for each process instance.

Think of it like a HashMap that travels with the claim through the entire workflow:

```java
Map<String, Object> workflowVariables = {
    "claimId": "CLAIM-12345",
    "customerName": "John Doe",
    "customerIdentifier": "ID-VALID-101",
    "policyNumber": "POL-OK-101",
    "claimType": "Medical",
    "claimedAmount": 2500.00,
    "description": "Car accident",
    
    // Set by tasks as workflow progresses:
    "identityVerified": true,
    "policyValid": true,
    "policyCovered": true,
    "fraudRisk": "MEDIUM",
    "documentsValid": true,
    "expertApproved": true,
    "approvedAmount": 2500.00,
    "paymentAuthorized": true,
    "currentStatus": "COMPLETED"
};
```

Each service task can:
- **Read** variables: `execution.getVariable("claimId")`
- **Write** variables: `execution.setVariable("identityVerified", true)`

Gateway conditions use these variables to decide which path to take.

---

## PART 7: HOW EVERYTHING CONNECTS

### 7.1 The Complete Journey of a Claim

**Step 1: Customer submits claim via REST**
```
Customer → HTTP POST → claim-submission-service (port 8081)
```

**Step 2: Claim-submission-service stores and triggers workflow**
```
claim-submission-service → HTTP POST → workflow-orchestrator (port 8080)
```

**Step 3: Workflow orchestrator starts BPMN process**
```
workflow-orchestrator → Starts process instance in Flowable engine
```

**Step 4: Engine executes tasks one by one**
```
Task: Verify Identity → identityVerificationService.execute()
Gateway: Identity OK? → Evaluates ${identityVerified == true}
Task: Validate Policy (SOAP) → Makes SOAP call to port 8084
Gateway: Policy OK? → Evaluates ${policyValid && policyCovered}
Task: Detect Fraud (gRPC) → Makes gRPC call to port 9091
Task: Eligibility Rules → Checks fraud + amount rules
Gateway: Auto reject? → Evaluates fraud/amount threshold
Task: Review Documents → Checks description for keywords
Gateway: Documents OK? → Decides path based on status
Task: Expert Assessment → Simulated expert decision
Gateway: Expert approves? → Decides approve or reject
Task: Calculate Compensation → Calculates approved amount
Task: Authorize Payment → Simulated payment auth
Gateway: Payment OK? → Final check
Gateway AND: Split into parallel tasks
    Task: Notify Customer
    Task: Update Tracking
Gateway AND: Join and wait for both
End Event: Process complete
```

**Step 5: Customer checks status via GraphQL**
```
Customer → GraphQL query → claim-tracking-service (port 8082)
claim-tracking-service → Reads claim data → Returns status & history
```

### 7.2 Data Flow

**Claim Data Storage** (shared by all services):
```
ClaimRepository (in-memory map)
├─ Key: claimId
└─ Value: Claim object with all data and history
```

All services read/write to this shared storage:
- claim-submission-service: Creates initial claim
- workflow-orchestrator: Updates status as workflow progresses
- claim-tracking-service: Reads for GraphQL queries

**History Events**:
Every status change creates a history event:
```json
{
  "claimId": "CLAIM-12345",
  "status": "IDENTITY_VERIFIED",
  "message": "Identity verification passed",
  "timestamp": "2026-03-18T19:55:43Z"
}
```

These accumulate in the claim's history list, providing a complete audit trail.

---

## PART 8: WHY THIS ARCHITECTURE?

### 8.1 Separation of Concerns

**Protocol Services** (REST, SOAP, gRPC, GraphQL):
- Simple, focused on communication
- No complex business logic
- Easy to test

**Workflow Orchestrator**:
- Contains all business logic
- Coordinates everything
- Easy to modify business rules

### 8.2 Flexibility

**Change a business rule?**
- Edit BPMN diagram or service task logic
- No need to change REST/SOAP/gRPC services

**Add a new step?**
- Add task to BPMN
- Implement service task delegate
- Workflow engine handles orchestration automatically

**Change decision logic?**
- Modify gateway condition expressions
- No code changes needed (just XML)

### 8.3 Visibility

**BPMN diagram = Documentation**
- Anyone can see the entire process flow
- No need to read code to understand logic

**Process monitoring**:
- Workflow engine can show which step each claim is at
- Easy to see bottlenecks
- Can track how long each step takes

---

## PART 9: COMMON QUESTIONS

**Q: Why not just use if/else statements in code?**
A: For simple processes, that works. But for complex processes with many steps and decisions, code becomes unreadable. BPMN keeps it visual and manageable.

**Q: Does the workflow engine run in a separate process?**
A: No, in our case the Flowable engine is embedded in the workflow-orchestrator service. The engine is a Java library.

**Q: What happens if a service task fails?**
A: The engine can retry, rollback, or trigger error handling flows. In our simple demo, we assume success.

**Q: Can you have multiple process instances running at once?**
A: Yes! Each claim gets its own process instance. The engine handles thousands of concurrent instances.

**Q: How does the engine know which Java class to call for a service task?**
A: The BPMN XML has attributes like `flowable:delegateExpression="${identityVerificationService}"` which refers to a Spring bean name.

**Q: What is the difference between XOR and OR gateway?**
A: XOR chooses EXACTLY ONE path. OR can choose MULTIPLE paths (at least one). In practice, XOR is used 95% of the time.

**Q: Why use AND gateway at the end instead of doing notification and tracking sequentially?**
A: Parallel execution is faster! Both tasks can run at the same time. This demonstrates understanding of parallelism in BPMN.

**Q: Can the workflow span multiple days?**
A: Yes! For example, "Wait for customer to upload documents" could be a wait task. The engine persists the state to a database and resumes when the customer uploads.

---

## PART 10: DEMO TALKING POINTS

When presenting to your professor:

1. **Show the BPMN diagram first**
   - "This is our workflow diagram in BPMN notation"
   - Point to pools: "We have two participants - Customer and Insurance Company"
   - Point to message flows: "They communicate through these dotted arrows"

2. **Explain the flow**
   - "The process starts when a customer submits a claim via REST API"
   - "Then we have a series of validation steps with decision gateways"
   - "Notice the XOR gateways - these are exclusive decisions where we choose one path"
   - "At the end, we have an AND gateway for parallel execution"

3. **Highlight the protocols**
   - "For policy validation, we call a SOAP web service on port 8084"
   - "For fraud detection, we use gRPC for high performance on port 9091"
   - "Customers can track their claim using GraphQL on port 8082"

4. **Run the demo**
   - "./run-demo.sh runs everything and tests all paths"
   - "Watch how it tests approval, rejection, suspension scenarios"

5. **Show the code briefly**
   - "The BPMN XML defines the workflow"
   - "Each service task is implemented as a Java delegate"
   - "The engine executes tasks automatically based on the diagram"

6. **Emphasize benefits**
   - "The BPMN diagram IS the documentation"
   - "Business people can understand the process flow"
   - "We can change business rules without recompiling everything"
   - "The workflow engine handles state management and coordination"

---

## SUMMARY

**Workflow Orchestration** = A pattern where a central coordinator (the workflow engine) manages the execution of a business process.

**BPMN** = A visual notation for drawing workflows that can be executed by an engine.

**Our Implementation**:
- BPMN diagram defines the insurance claim process
- Flowable engine (embedded in workflow-orchestrator) executes the BPMN
- Service tasks call internal logic and external services (SOAP, gRPC)
- Gateways make decisions based on workflow variables
- All services coordinate through the orchestrator

**Result**: A clean, maintainable, and understandable insurance claim processing system that demonstrates all required protocols and BPMN concepts.
