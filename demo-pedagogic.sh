#!/usr/bin/env bash
set -Eeuo pipefail

json_get_string() {
  local key="$1"
  local json="$2"
  echo "$json" | sed -n 's/.*"'"$key"'"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' | head -n1
}

print_section() {
  echo
  echo "================================================================"
  echo "  $1"
  echo "================================================================"
}

print_step() {
  echo
  echo ">>> $1"
}

require() {
  command -v "$1" >/dev/null 2>&1 || { echo "Missing command: $1"; exit 1; }
}

require curl
require sed

print_section "PEDAGOGIC DEMO: INSURANCE CLAIM WORKFLOW"
echo "This script does a small live demo you can read out loud."
echo "It submits 2 claims and shows how the orchestrator decides the final status."

echo
print_step "Step 0: Quick check that services are running"
for url in \
  "http://localhost:8081/claims/health" \
  "http://localhost:8080/internal/workflow/health"; do
  code=$(curl -s -o /dev/null -w '%{http_code}' "$url" || true)
  echo "Checking $url -> HTTP $code"
  if [[ "$code" != "200" ]]; then
    echo "Service is not ready. Start everything with: ./run-demo.sh"
    exit 1
  fi
done

echo
print_step "Swagger pages (open them in your browser)"
echo "Customer REST API (Claim Submission): http://localhost:8081/swagger-ui.html"
echo "Workflow Orchestrator API:           http://localhost:8080/swagger-ui.html"

demo_one_claim() {
  local title="$1"
  local payload="$2"

  print_section "$title"

  print_step "1) Submit claim using REST (customer entry point)"
  echo "POST http://localhost:8081/claims"
  echo "Request JSON: $payload"

  submit_response=$(curl -sS -m 30 -X POST http://localhost:8081/claims \
    -H 'Content-Type: application/json' \
    -d "$payload")

  echo "Response: $submit_response"
  claim_id=$(json_get_string claimId "$submit_response")

  if [[ -z "$claim_id" ]]; then
    echo "Could not parse claimId from response."
    exit 1
  fi

  echo "Parsed claimId: $claim_id"

  print_step "2) Ask orchestrator for the final workflow status and history"
  echo "GET http://localhost:8080/internal/workflow/status/$claim_id"
  workflow_response=$(curl -sS -m 30 "http://localhost:8080/internal/workflow/status/$claim_id")
  echo "$workflow_response" | python3 -m json.tool 2>/dev/null || echo "$workflow_response"

  final_status=$(json_get_string currentStatus "$workflow_response")
  echo
  echo "Final status according to workflow: $final_status"

  print_step "3) What happened (how to explain it)"
  echo "- The orchestrator runs the BPMN workflow steps in order."
  echo "- At XOR gateways it chooses one path (example: identity ok or rejected)."
  echo "- It calls SOAP policy validation and gRPC fraud detection during the process."
  echo "- At the end (approval path) it uses an AND gateway to do parallel actions."
}

# HAPPY PATH
payload_ok='{"customerName":"Professor Demo Approved","customerIdentifier":"ID-VALID-999","policyNumber":"POL-OK-999","claimType":"Medical","claimedAmount":2500.00,"description":"Routine covered treatment with complete records"}'
demo_one_claim "DEMO A: APPROVAL PATH" "$payload_ok"

# REJECTION PATH (identity)
payload_bad='{"customerName":"Professor Demo Bad Identity","customerIdentifier":"ID-BAD-111","policyNumber":"POL-OK-111","claimType":"Medical","claimedAmount":1800.00,"description":"Identity should fail"}'
demo_one_claim "DEMO B: REJECTION PATH (IDENTITY FAIL)" "$payload_bad"

print_section "END"
echo "If professor asks: you can also show GraphQL tracking at http://localhost:8082/graphql"
