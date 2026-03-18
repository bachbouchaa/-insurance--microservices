# SWAGGER / OpenAPI DOCUMENTATION

## What is Swagger?

Swagger (now called OpenAPI) is an interactive API documentation tool. Instead of reading text documentation, you can:
- See all API endpoints in a web browser
- View request/response examples
- Test APIs directly from the browser
- Generate client code automatically

It is much more professional and user-friendly than a static markdown file.

---

## How to Access Swagger UI

After starting your services, open these URLs in your web browser.

Important: Swagger auto-documents the REST controllers, and we also use Swagger to **document non-REST protocols** (SOAP, GraphQL, gRPC) with copy-paste payload examples.

### Claim Submission Service (REST API - Customer Facing)
**3 Endpoints:**
```
http://localhost:8081/swagger-ui.html
```
or
```
http://localhost:8081/swagger-ui/index.html
```

**Endpoints:**
1. `POST /claims` - Submit a new insurance claim
2. `GET /claims/{claimId}` - Get claim by ID
3. `GET /claims/health` - Health check

### Workflow Orchestrator (Internal API - Workflow Coordination)
**4 Endpoints:**
```
http://localhost:8080/swagger-ui.html
```

**Endpoints:**
1. `POST /internal/workflow/claims` - Submit and immediately process claim through workflow
2. `POST /internal/workflow/process/{claimId}` - Process existing claim (11-step BPMN workflow)
3. `GET /internal/workflow/status/{claimId}` - Get workflow status and complete history
4. `GET /internal/workflow/health` - Health check

**Total: 7 REST endpoints documented with Swagger!**

### Claim Tracking Service (GraphQL)
GraphQL endpoint is documented in Swagger so you can run the JSON query body from the browser:
```
http://localhost:8082/swagger-ui.html
```

### Fraud Detection Service (gRPC)
The real API is gRPC (port 9091). Swagger on 8083 documents the gRPC method and provides an HTTP demo wrapper endpoint:
```
http://localhost:8083/swagger-ui.html
```

### Policy Validation Service (SOAP)
SOAP endpoint and XML envelopes are documented in Swagger:
```
http://localhost:8084/swagger-ui.html
```

---

## What You Will See

The Swagger UI shows:

1. **API Title and Description** - Overview of what the service does
2. **Available Endpoints** - List of all REST endpoints (7 total across 2 services)
3. **HTTP Methods** - GET, POST, PUT, DELETE for each endpoint
4. **Request Parameters** - What data you need to send
5. **Request Body Schema** - JSON structure with field descriptions
6. **Response Codes** - 200, 201, 400, 404, 500, etc.
7. **Response Schema** - What data you will get back
8. **Example Responses** - Sample JSON responses
9. **Try it out** button - Test the API directly from the browser!

### Claim Submission Service (Port 8081)
Shows customer-facing endpoints for submitting and retrieving claims.

### Workflow Orchestrator (Port 8080)
Shows internal orchestration endpoints including:
- Complete workflow execution with 11 steps
- Detailed BPMN workflow description
- SOAP and gRPC integration details
- XOR and AND gateway explanations
- Step-by-step workflow status tracking

---

## Testing APIs Using Swagger UI

### Example: Submit a Claim

1. Open `http://localhost:8081/swagger-ui.html`

2. Find the **POST /claims** endpoint

3. Click on it to expand

4. Click the **"Try it out"** button

5. Edit the request body JSON:
   ```json
   {
     "customerName": "John Doe",
     "customerIdentifier": "ID-VALID-123",
     "policyNumber": "POL-OK-123",
     "claimType": "Medical",
     "claimedAmount": 3000,
     "description": "Car accident claim"
   }
   ```

6. Click **"Execute"**

7. Scroll down to see:
   - The actual curl command that was executed
   - Request URL
   - Response code (should be 201)
   - Response body with claimId

No need for command line! Everything is in the browser.

---

## For Your Demo Presentation

### Show Swagger to Professor

1. Start your services:
   ```bash
   ./run-demo.sh
   ```

2. Wait for services to be ready

3. Open browser and navigate to:
   ```
   http://localhost:8081/swagger-ui.html
   ```

4. Show the professor:
   - "Here is our interactive API documentation using Swagger/OpenAPI"
   - "This is industry standard for REST API documentation"
   - "We have 7 REST endpoints across 2 services - all documented"
   - Point to the 3 endpoints in claim-submission-service

5. Click on POST /claims, click "Try it out", execute

6. Show the response with generated claimId

7. Open workflow orchestrator Swagger:
   ```
   http://localhost:8080/swagger-ui.html
   ```

8. Show the professor:
   - "This orchestrator has 4 endpoints for workflow coordination"
   - Click on POST /internal/workflow/process/{claimId}
   - "Notice the detailed description explains our 11-step BPMN workflow"
   - "It describes the XOR gateways for decisions and AND gateway for parallel execution"
   - "It shows SOAP and gRPC integrations"

9. Copy a claimId from the earlier submission

10. Paste it and execute the workflow process endpoint

11. Show the detailed step-by-step response

This demonstrates:
- REST API with professional documentation
- 7 endpoints total (not just 3!)
- Complete workflow orchestration documentation
- BPMN workflow steps clearly explained
- Integration with other services (SOAP, gRPC)
- Interactive testing capability

---

## Advantages Over API_TESTS.md

**API_TESTS.md (Static Documentation)**:
- Plain text, no interaction
- Have to copy/paste commands manually
- No visual schema representation
- Hard to see all options at once

**Swagger/OpenAPI (Interactive Documentation)**:
- Beautiful web interface
- Click to test, no copy/paste needed
- Visual schema with descriptions
- Automatically generated from code
- Industry standard
- Can generate client SDKs
- More professional presentation

---

## OpenAPI Specification Access

If someone wants the raw OpenAPI specification (JSON format):

```
http://localhost:8081/v3/api-docs
```

This JSON file can be:
- Imported into Postman
- Used to generate client code
- Shared with frontend developers
- Validated with OpenAPI tools

---

## What We Added to the Code

### 1. Maven Dependency (pom.xml)
```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.1.0</version>
</dependency>
```

This library automatically generates Swagger UI from your Spring Boot controllers.

### 2. OpenAPI Configuration (OpenApiConfig.java)
```java
@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI claimSubmissionOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Insurance Claim Submission API")
                .description("REST API for submitting claims...")
                .version("1.0.0"))
            .servers(List.of(
                new Server()
                    .url("http://localhost:8081")
                    .description("Local development server")
            ));
    }
}
```

This sets the title, description, and server information shown in Swagger UI.

### 3. Annotations on Controller (ClaimSubmissionController.java)
```java
@Tag(name = "Claim Submission", description = "REST API for submitting claims")
public class ClaimSubmissionController {

    @PostMapping
    @Operation(
        summary = "Submit a new insurance claim",
        description = "Creates a new claim and triggers workflow..."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Claim created"),
        @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<ClaimResponse> submitClaim(...) {
        // implementation
    }
}
```

These annotations provide descriptions that appear in Swagger UI.

---

## Talking Points for Professor

"In addition to the API_TESTS.md documentation, we have implemented Swagger/OpenAPI for interactive API documentation."

"Swagger is the industry standard for REST API documentation. It provides:"
- Visual representation of all endpoints
- Interactive testing directly from browser
- Automatic schema validation
- Request/response examples
- OpenAPI specification that can be used to generate client code

"Let me demonstrate:" (open Swagger UI, show POST /claims, execute it)

"This makes it much easier for developers and testers to understand and interact with our API."

"The Swagger UI is automatically generated from our code annotations, so the documentation is always up to date."

---

## Additional Services with Swagger

We added Swagger to:
1. **claim-submission-service** (port 8081) - Customer-facing REST API
2. **workflow-orchestrator** (port 8080) - Internal orchestration API

For other services:
- **SOAP** has WSDL (Web Services Description Language)
  - Access at: `http://localhost:8084/ws?wsdl`
- **gRPC** has .proto files for documentation
  - File: `fraud-detection-service/src/main/resources/fraud-detection.proto`
- **GraphQL** has built-in introspection and GraphiQL
  - GraphQL Playground can be added if needed

Each protocol has its own documentation standard.

---

## Quick Comparison

| Feature | API_TESTS.md | Swagger UI |
|---------|--------------|------------|
| Format | Markdown text | Web interface |
| Testing | Copy/paste curl | Click button |
| Updates | Manual edit | Auto-generated |
| Schema | Text description | Visual diagram |
| Examples | Static | Interactive |
| Professional | Good | Better |
| Industry Standard | No | Yes |

**Conclusion**: Keep API_TESTS.md as a reference guide, but show Swagger UI during the demo for maximum impact.

---

## After the Demo

When you submit your project, mention in your readme:

"REST API documentation is available through Swagger UI at http://localhost:8081/swagger-ui.html after starting the services."

This shows awareness of modern API documentation practices and will impress your professor.
