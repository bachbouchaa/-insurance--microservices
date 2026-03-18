# DEMO QUICK REFERENCE GUIDE

## BEFORE THE DEMO (5 minutes before presentation)

1. Open a terminal
2. Navigate to project folder:
   ```bash
   cd /home/khaldoun/insurance--microservices
   ```

3. Start everything:
   ```bash
   ./run-demo.sh
   ```

4. Wait for "DEMO COMPLETED SUCCESSFULLY" message (about 2-3 minutes)

5. Keep this terminal window visible during presentation

---

## WHAT THE DEMO SHOWS

The script automatically runs 8 complete scenarios showing all workflow paths:

1. **Approval path** - Claim goes through all steps and gets approved
2. **Identity rejection** - Fails at identity check
3. **Policy rejection** - Policy not valid or not covered
4. **Missing documents** - Claim gets suspended
5. **Invalid documents** - Claim rejected due to bad documents
6. **Expert rejection** - Expert denies the claim
7. **Payment failure** - Payment authorization fails
8. **High fraud** - Auto-rejected due to high risk and high amount

Plus one GraphQL query showing how customers track their claims.

---

## PRESENTATION STRUCTURE (20 minutes)

### Minutes 1-3: Project Overview
- "This is an insurance claim processing system using workflow orchestration"
- "Customer submits claim, it goes through multiple validation steps, final decision"
- "Demonstrates REST, SOAP, gRPC, GraphQL, and BPMN workflow"

### Minutes 4-8: Show the Architecture
Open these files in an editor:

1. **BPMN Diagram** (if you have a viewer) or show the PNG:
   - Show two pools: Customer and Insurance Company
   - Point to XOR gateways (decision points)
   - Point to AND gateway (parallel execution at end)
   - Explain: "This diagram is both documentation AND executable code"

2. **Code Examples** - Show one file from each protocol:
   
   **REST**:
   ```bash
   vim claim-submission-service/src/main/java/com/insurance/claim/controller/ClaimSubmissionController.java
   ```
   - Point to @PostMapping("/claims")
   - "This is where customers submit claims using REST with JSON"

   **SOAP**:
   ```bash
   vim policy-validation-service/src/main/java/com/insurance/policy/endpoint/PolicyValidationEndpoint.java
   ```
   - Point to @PayloadRoot
   - "This SOAP service validates insurance policies using XML"

   **gRPC**:
   ```bash
   vim fraud-detection-service/src/main/resources/fraud-detection.proto
   ```
   - Show the proto file
   - "gRPC uses Protocol Buffers for fast binary communication"

   **GraphQL**:
   ```bash
   vim claim-tracking-service/src/main/java/com/insurance/tracking/controller/ClaimTrackingController.java
   ```
   - Point to @QueryMapping
   - "GraphQL lets customers query exactly what data they need"

### Minutes 9-15: Live Demo

**Option A: Show Swagger UI - BOTH Services** (MOST IMPRESSIVE - recommended)

**Part 1: Customer API (3 endpoints)**
```bash
# Services already running from step 1
# Open browser to:
http://localhost:8081/swagger-ui.html
```

- "Here is our customer-facing API documented with Swagger/OpenAPI"
- "We have 3 endpoints: submit claim, get claim, and health check"
- Click on "POST /claims"
- Click "Try it out"
- Show the pre-filled JSON example
- Click "Execute"
- Show the 201 response with claimId
- **Copy the claimId**
- "Now let me show you the workflow orchestration API"

**Part 2: Workflow Orchestrator API (4 endpoints)**
```bash
# Open second browser tab:
http://localhost:8080/swagger-ui.html
```

- "This is our workflow orchestrator - the brain of the system"
- "It has 4 endpoints for coordinating the BPMN workflow"
- Click on "POST /internal/workflow/process/{claimId}"
- "Notice the detailed description - it explains all 11 workflow steps"
- "It shows XOR gateways for decisions and AND gateway for parallel execution"
- "It documents our SOAP and gRPC integrations"
- Click "Try it out"
- **Paste the claimId from earlier**
- Click "Execute"
- Show the response with step-by-step workflow execution
- "You can see each workflow step: identity, policy validation, fraud detection, etc."

**Part 3: Check Status**
- Click on "GET /internal/workflow/status/{claimId}"
- Paste same claimId
- Execute
- Show the complete history
- "This shows every single step the workflow took with timestamps"

**Summary**:
- "In total we have 7 REST endpoints - 3 customer-facing, 4 for orchestration"
- "All documented with industry-standard Swagger"
- "The documentation is auto-generated from our code"

**Option B: Show the automated test** (SAFE BACKUP)
```bash
# Already running from before! Just show the terminal output
# Point to each scenario as it runs
# Show the PASS results
```

**Option C: Manual curl test** (if professor wants command line)
```bash
# Submit a new claim
curl -X POST http://localhost:8081/claims \
  -H "Content-Type: application/json" \
  -d '{
    "customerName":"Professor Demo",
    "customerIdentifier":"ID-VALID-999",
    "policyNumber":"POL-OK-999",
    "claimType":"Medical",
    "claimedAmount":3000,
    "description":"Live demo for presentation"
  }'

# Note the claimId from response

# Check status via GraphQL
curl -X POST http://localhost:8082/graphql \
  -H "Content-Type: application/json" \
  -d '{
    "query":"query($id:String!){ claim(claimId:$id){ claimId currentStatus approvedAmount } claimHistory(claimId:$id){ status message timestamp } }",
    "variables":{"id":"CLAIM-PASTE-ID-HERE"}
  }' | python3 -m json.tool
```

### Minutes 16-18: Explain Key Concepts

**Workflow Orchestration**:
- "The workflow orchestrator is the brain"
- "It coordinates all the steps based on the BPMN diagram"
- "Each service does one job, orchestrator connects them"

**BPMN Gateways**:
- "XOR gateway = exclusive choice, like if/else"
- "AND gateway = parallel execution, do multiple things at once"
- "This gives us flexibility and speed"

**Microservices**:
- "Five independent services, each on its own port"
- "They communicate via REST, SOAP, gRPC, GraphQL"
- "This shows understanding of different API protocols"

### Minutes 19-20: Questions

Be ready to answer:

**Q: Why different protocols?**
A: Course requirement, but also realistic - enterprise systems use different protocols. REST is modern, SOAP is legacy, gRPC is high-performance, GraphQL is flexible.

**Q: What is the workflow engine?**
A: Flowable engine embedded in workflow-orchestrator. It reads the BPMN XML and executes it automatically.

**Q: How do gateways work?**
A: XOR evaluates conditions and picks one path. AND splits into multiple paths that run in parallel, then joins when all complete.

**Q: What happens if fraud is high?**
A: If fraud risk is HIGH and amount is over 5000, the eligibility rules gateway automatically rejects without human review. This is a business rule.

**Q: Can you show the SOAP call?**
A: Sure! (Show logs or make curl call to SOAP endpoint with XML)

**Q: How do you test it?**
A: The run-demo.sh script tests all paths - approval, rejections, suspension. It validates that each scenario reaches the expected final status.

---

## AFTER THE DEMO

Stop services:
```bash
./run-demo.sh --stop
```

---

## FILES TO HAVE OPEN DURING PRESENTATION

1. Terminal with demo output (already running)
2. **Web browser with Swagger UI open** (http://localhost:8081/swagger-ui.html)
3. BPMN diagram image (if available) or XML file
4. One REST controller file (showing @Operation annotations)
5. One SOAP endpoint file
6. gRPC proto file
7. One GraphQL controller file
8. README.md (to show project structure)

---

## KEY PHRASES TO USE

"We implemented Swagger/OpenAPI for interactive REST API documentation - this is the industry standard"

"The BPMN diagram serves as both documentation and executable code"

"Our architecture separates concerns - protocol services handle communication, workflow orchestrator handles business logic"

"XOR gateways make exclusive decisions, AND gateways enable parallel processing"

"The workflow engine maintains state and coordinates all services automatically"

"Each microservice is independent and can be tested separately"

"Swagger allows us to test APIs directly from the browser without any additional tools"

"GraphQL gives customers flexibility to query exactly what they need"

"SOAP provides enterprise-grade integration with legacy systems"

"gRPC offers high-performance communication using binary Protocol Buffers"

"REST is the most common web API style, perfect for claim submission"

---

## COMMON MISTAKES TO AVOID

1. Do NOT say "I don't know" - say "Let me check the code/logs"
2. Do NOT get lost in code details - stay high-level
3. Do NOT forget to show the BPMN diagram - it is worth 15 marks
4. Do NOT skip explaining gateways - they are worth 15 marks
5. Do NOT forget to mention parallel execution (AND gateway)
6. Do NOT overcomplicate - keep explanations simple and clear

---

## EMERGENCY BACKUP PLAN

If demo fails to start:

1. Check if ports are in use:
   ```bash
   ss -tuln | grep -E '8080|8081|8082|8084|9091'
   ```

2. Kill processes:
   ```bash
   ./run-demo.sh --stop
   ```

3. Rebuild:
   ```bash
   mvn clean install -DskipTests
   ```

4. Try again:
   ```bash
   ./run-demo.sh
   ```

If still fails:
- Show the code instead
- Walk through the BPMN diagram
- Explain the architecture conceptually
- Show API_TESTS.md with test examples

---

## CONFIDENCE BOOSTERS

Your project is COMPLETE and WORKING:
- All 4 protocols implemented (REST, SOAP, gRPC, GraphQL)
- BPMN workflow with pools and gateways
- 8 end-to-end scenarios tested
- Full documentation
- One-command demo

You have everything the professor asked for. Just stay calm, follow this guide, and you will do great.

---

## FINAL CHECKLIST

Before presentation:
- [ ] Project compiles: `mvn clean install -DskipTests`
- [ ] Demo runs successfully: `./run-demo.sh`
- [ ] BPMN diagram accessible (PNG or XML)
- [ ] Key code files bookmarked
- [ ] Terminal visible on screen
- [ ] Practiced explaining one gateway
- [ ] Know what each protocol does

During presentation:
- [ ] Speak clearly and confidently
- [ ] Show the demo output
- [ ] Point to BPMN diagram elements
- [ ] Explain at least one XOR and one AND gateway
- [ ] Show code for each protocol
- [ ] Answer questions calmly

After presentation:
- [ ] Stop services: `./run-demo.sh --stop`
- [ ] Create ZIP with all files
- [ ] Upload to Moodle

---

Good luck! The hard work is done. Now just present it well.
