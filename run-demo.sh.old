#!/usr/bin/env bash
set -Eeuo pipefail

# USAGE:
#   ./run-demo.sh              - Run full demo, stop services at end
#   ./run-demo.sh --pedagogic  - Pedagogic mode with transcript recording and Swagger info
#   ./run-demo.sh --stop       - Stop all running services

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_DIR="$ROOT_DIR/.demo-logs"
PID_FILE="$ROOT_DIR/.demo-pids"
TRANSCRIPT_DIR="$ROOT_DIR/.demo-transcripts"
TRANSCRIPT_FILE="$TRANSCRIPT_DIR/demo-transcript.log"

PORTS=(8080 8081 8082 8083 8084 9091)
SERVICES=(
  policy-validation-service
  fraud-detection-service
  workflow-orchestrator
  claim-tracking-service
  claim-submission-service
)

SCENARIOS_RUN=0
PEDAGOGIC_MODE=false
KEEP_RUNNING=false

print_info() {
  echo "[INFO] $*"
}

print_error() {
  echo "[ERROR] $*" >&2
}

print_section() {
  local title="$1"
  echo
  echo "================================================================"
  echo "  $title"
  echo "================================================================"
}

print_step() {
  local text="$1"
  echo
  echo ">>> $text"
}

print_explain() {
  local text="$1"
  echo "    $text"
}

require_command() {
  local cmd="$1"
  if ! command -v "$cmd" >/dev/null 2>&1; then
    print_error "Missing required command: $cmd"
    exit 1
  fi
}

json_get_string() {
  local key="$1"
  local json="$2"
  echo "$json" | sed -n 's/.*"'"$key"'"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' | head -n1
}

read_pids_on_port() {
  local port="$1"
  ss -ltnp | awk -v pat=":${port} " '$0 ~ pat {print}' | sed -n 's/.*pid=\([0-9]\+\).*/\1/p' | sort -u
}

kill_port_processes() {
  local port="$1"
  local pid
  while read -r pid; do
    if [[ -n "$pid" ]]; then
      kill "$pid" 2>/dev/null || true
      print_info "Stopped pid $pid on port $port"
    fi
  done < <(read_pids_on_port "$port")
}

stop_started_services() {
  if [[ ! -f "$PID_FILE" ]]; then
    print_info "No pid file found. Nothing to stop."
    return 0
  fi

  while read -r pid module; do
    if [[ -n "${pid:-}" ]] && kill -0 "$pid" 2>/dev/null; then
      kill "$pid" 2>/dev/null || true
      print_info "Stopped $module (pid $pid)"
    fi
  done < "$PID_FILE"

  rm -f "$PID_FILE"
}

wait_for_port() {
  local port="$1"
  local retries="${2:-60}"
  local i

  print_step "Waiting for TCP port $port"
  for ((i = 1; i <= retries; i++)); do
    if ss -ltn | awk '{print $4}' | grep -q ":${port}$"; then
      print_info "Port $port is ready"
      return 0
    fi
    if (( i % 5 == 0 )); then
      print_info "Still waiting on port $port (${i}s)"
    fi
    sleep 1
  done

  print_error "Timed out waiting for port $port"
  return 1
}

wait_for_http_code() {
  local url="$1"
  local expected_codes="$2"
  local retries="${3:-60}"
  local i code

  print_step "Checking endpoint $url (expecting one of: $expected_codes)"
  for ((i = 1; i <= retries; i++)); do
    code="$(curl -s -o /dev/null -w '%{http_code}' -m 5 "$url" || true)"
    if [[ " $expected_codes " == *" $code "* ]]; then
      print_info "Endpoint ready: $url (HTTP $code)"
      return 0
    fi
    if (( i % 5 == 0 )); then
      print_info "Waiting endpoint $url, last HTTP=$code (${i}s)"
    fi
    sleep 1
  done

  print_error "Timed out waiting for endpoint $url"
  return 1
}

wait_for_graphql() {
  local retries="${1:-60}"
  local i code
  local payload='{"query":"{ __typename }"}'

  print_step "Checking GraphQL endpoint http://localhost:8082/graphql"
  for ((i = 1; i <= retries; i++)); do
    code="$(curl -s -o /dev/null -w '%{http_code}' -m 5 -X POST \
      http://localhost:8082/graphql \
      -H 'Content-Type: application/json' \
      -d "$payload" || true)"
    if [[ "$code" == "200" ]]; then
      print_info "GraphQL endpoint ready (HTTP 200)"
      return 0
    fi
    if (( i % 5 == 0 )); then
      print_info "Waiting GraphQL endpoint, last HTTP=$code (${i}s)"
    fi
    sleep 1
  done

  print_error "Timed out waiting for GraphQL endpoint"
  return 1
}

assert_equals() {
  local expected="$1"
  local actual="$2"
  local label="$3"

  if [[ "$expected" != "$actual" ]]; then
    print_error "$label expected=$expected actual=$actual"
    exit 1
  fi
}

start_service() {
  local module="$1"
  local log_file="$LOG_DIR/${module}.log"

  print_info "Starting $module..."
  nohup mvn -q -f "$ROOT_DIR/$module/pom.xml" spring-boot:run > "$log_file" 2>&1 &
  local pid=$!
  echo "$pid $module" >> "$PID_FILE"
}

submit_claim() {
  local payload="$1"
  curl -sS -m 45 -X POST http://localhost:8081/claims \
    -H 'Content-Type: application/json' \
    -d "$payload"
}

fetch_workflow_status() {
  local claim_id="$1"
  curl -sS -m 20 "http://localhost:8080/internal/workflow/status/${claim_id}"
}

run_case() {
  local case_name="$1"
  local case_description="$2"
  local under_the_hood="$3"
  local payload="$4"
  local expected_status="$5"

  local submit_response claim_id submit_status workflow_response workflow_status reason

  ((SCENARIOS_RUN += 1))
  print_section "SCENARIO $SCENARIOS_RUN: $case_name"
  print_explain "$case_description"
  print_explain "Under the hood: $under_the_hood"
  print_explain "Expected: $expected_status"
  echo

  submit_response="$(submit_claim "$payload")"
  claim_id="$(json_get_string claimId "$submit_response")"
  submit_status="$(json_get_string currentStatus "$submit_response")"

  if [[ -z "$claim_id" ]]; then
    print_error "Failed to get claimId from response"
    exit 1
  fi

  print_info "Claim ID: $claim_id"
  print_info "Waiting briefly, then reading workflow status from orchestrator..."
  sleep 2

  workflow_response="$(fetch_workflow_status "$claim_id")"
  workflow_status="$(json_get_string currentStatus "$workflow_response")"
  reason="$(json_get_string reason "$workflow_response")"

  assert_equals "$expected_status" "$workflow_status" "$case_name"
  
  print_info "Check: PASS (workflow behaved as expected)"
  print_info "Expected status: $expected_status"
  print_info "Actual status:   $workflow_status"
  if [[ -n "$reason" ]]; then
    print_info "Reason: $reason"
  fi
  echo

  if [[ "$expected_status" == "COMPLETED" ]]; then
    COMPLETED_CLAIM_ID="$claim_id"
  fi
}

run_graphql_example() {
  if [[ -z "${COMPLETED_CLAIM_ID:-}" ]]; then
    print_error "No completed claim available for GraphQL demo"
    exit 1
  fi

  print_section "GRAPHQL TRACKING DEMONSTRATION"
  print_step "Querying claim status using GraphQL"
  print_explain "Claim ID: $COMPLETED_CLAIM_ID"

  local gql_payload gql_response
  gql_payload=$(cat <<EOF
{"query":"query(\$id:String!){ claim(claimId:\$id){ claimId currentStatus approvedAmount } claimHistory(claimId:\$id){ status message } }","variables":{"id":"${COMPLETED_CLAIM_ID}"}}
EOF
)
  gql_response="$(curl -sS -m 30 -X POST http://localhost:8082/graphql -H 'Content-Type: application/json' -d "$gql_payload")"
  
  echo "$gql_response" | python3 -m json.tool 2>/dev/null || echo "$gql_response"

  if ! echo "$gql_response" | grep -q "$COMPLETED_CLAIM_ID"; then
    print_error "GraphQL query failed"
    exit 1
  fi

  print_info "GraphQL query successful"
  echo
}

main() {
  local mode="${1:-}"

  # Handle pedagogic mode wrapper
  if [[ "$mode" == "--pedagogic" ]]; then
    PEDAGOGIC_MODE=true
    KEEP_RUNNING=true
    shift || true
    
    mkdir -p "$TRANSCRIPT_DIR"
    if command -v script >/dev/null 2>&1; then
      print_section "PEDAGOGIC DEMO (with transcript recording)"
      print_step "Starting demo and recording console output to transcript"
      print_explain "Transcript will be saved to: $TRANSCRIPT_FILE"
      script -q -c "$0 --pedagogic-inner $*" "$TRANSCRIPT_FILE"
      echo
      echo "Transcript saved to: $TRANSCRIPT_FILE"
      exit 0
    else
      print_section "PEDAGOGIC DEMO (script command not found)"
      print_step "Running demo without transcript recording"
      mode="--pedagogic-inner"
    fi
  fi

  if [[ "$mode" == "--pedagogic-inner" ]]; then
    PEDAGOGIC_MODE=true
    KEEP_RUNNING=true
    shift || true
    mode="${1:-}"
    
    print_section "WHAT WE ARE ABOUT TO DEMONSTRATE"
    echo "This project is an end-to-end insurance claim processing workflow."
    echo "We will start all microservices, then run 8 scenarios that cover all workflow branches."
    echo
    echo "Protocols covered:"
    echo "- REST (claim submission + orchestrator endpoints)"
    echo "- SOAP (policy validation)"
    echo "- gRPC (fraud detection)"
    echo "- GraphQL (claim tracking)"
    echo
    echo "Workflow engine: Flowable BPMN"
    echo "BPMN features demonstrated: XOR/AND gateways, service tasks, end events"
    echo
  fi

  if [[ "$mode" == "--keep-running" ]]; then
    KEEP_RUNNING=true
    shift || true
    mode="${1:-}"
  fi

  if [[ "$mode" == "--stop" ]]; then
    print_section "STOPPING DEMO SERVICES"
    echo
    print_explain "Stopping all running microservices gracefully"
    stop_started_services
    print_info "Checking for any remaining processes on demo ports"
    local port
    for port in "${PORTS[@]}"; do
      kill_port_processes "$port"
    done
    echo
    print_info "All services stopped"
    exit 0
  fi

  require_command java
  require_command mvn
  require_command curl
  require_command ss
  require_command sed
  require_command awk

  print_section "PREPARING THE ENVIRONMENT"
  
  print_step "Creating necessary directories"
  mkdir -p "$LOG_DIR"
  : > "$PID_FILE"

  print_step "Stopping any existing services on required ports"
  print_explain "Ports needed: ${PORTS[*]}"
  local port
  for port in "${PORTS[@]}"; do
    kill_port_processes "$port"
  done

  print_step "Building the project"
  print_explain "Installing shared-models library"
  print_explain "Compiling all microservices"
  (
    cd "$ROOT_DIR"
    mvn -q -f shared-models/pom.xml clean install -DskipTests
    mvn -q -DskipTests package
  )
  print_info "Build complete"

  print_section "STARTING MICROSERVICES"
  
  print_step "Starting 5 microservices"
  print_explain "1. Policy Validation (SOAP, port 8084)"
  print_explain "2. Fraud Detection (gRPC, port 9091)"
  print_explain "3. Workflow Orchestrator (BPMN engine, port 8080)"
  print_explain "4. Claim Tracking (GraphQL, port 8082)"
  print_explain "5. Claim Submission (REST, port 8081)"
  echo
  
  local module
  for module in "${SERVICES[@]}"; do
    start_service "$module"
  done

  print_section "WAITING FOR SERVICES TO START"
  
  print_step "Waiting for all services to open their network ports"
  for port in "${PORTS[@]}"; do
    if ! wait_for_port "$port" 90; then
      print_error "Port $port did not become ready"
      exit 1
    fi
  done
  print_info "All ports are open"

  print_section "HEALTH CHECKS"
  
  print_step "Verifying services are responding"
  
  wait_for_http_code "http://localhost:8081/claims/health" "200" 60 || { print_error "claim-submission-service not healthy"; exit 1; }
  print_info "Claim Submission Service: OK"
  
  wait_for_http_code "http://localhost:8080/internal/workflow/status/NOPE" "200 404" 60 || { print_error "workflow-orchestrator not reachable"; exit 1; }
  print_info "Workflow Orchestrator: OK"
  
  wait_for_http_code "http://localhost:8084/ws" "200 404 405" 60 || { print_error "policy-validation-service not reachable"; exit 1; }
  print_info "Policy Validation Service: OK"

  wait_for_http_code "http://localhost:8083/swagger-ui.html" "200 302" 60 || { print_error "fraud-detection-service Swagger not reachable"; exit 1; }
  print_info "Fraud Detection Service (Swagger docs): OK"
  
  wait_for_graphql 60 || { print_error "claim-tracking-service not ready"; exit 1; }
  print_info "Claim Tracking Service: OK"
  
  echo
  print_info "All services are ready"
  print_info "Swagger UI available at:"
  print_info "  - Claim Submission (REST): http://localhost:8081/swagger-ui.html"
  print_info "  - Workflow Orchestrator (REST): http://localhost:8080/swagger-ui.html"
  print_info "  - Claim Tracking (GraphQL): http://localhost:8082/swagger-ui.html"
  print_info "  - Fraud Detection (gRPC docs + demo wrapper): http://localhost:8083/swagger-ui.html"
  print_info "  - Policy Validation (SOAP): http://localhost:8084/swagger-ui.html"

  print_section "TESTING WORKFLOW SCENARIOS"
  
  print_step "We will test 8 different scenarios to demonstrate all workflow paths"
  echo
  
  run_case "APPROVED" \
    "All validations pass, claim is approved" \
    "REST submission -> workflow-orchestrator runs identity check, SOAP policy validation, gRPC fraud detection, rules + expert review -> payment authorized -> status COMPLETED" \
    '{"customerName":"Demo Approved","customerIdentifier":"ID-VALID-101","policyNumber":"POL-OK-101","claimType":"Medical","claimedAmount":2500.00,"description":"Routine covered treatment with complete records"}' \
    "COMPLETED"

  run_case "IDENTITY_REJECTED" \
    "Identity verification fails" \
    "XOR gateway: identity verification fails early -> claim stops immediately with IDENTITY_REJECTED (no SOAP/gRPC calls matter after this)" \
    '{"customerName":"Demo Bad Identity","customerIdentifier":"ID-BAD-201","policyNumber":"POL-OK-201","claimType":"Medical","claimedAmount":1800.00,"description":"Identity should fail before policy/fraud checks"}' \
    "IDENTITY_REJECTED"

  run_case "POLICY_REJECTED" \
    "Policy is invalid or not covered" \
    "SOAP call to policy-validation-service (/ws): policy invalid/not covered -> XOR gateway rejects claim with POLICY_REJECTED" \
    '{"customerName":"Demo Bad Policy","customerIdentifier":"ID-VALID-202","policyNumber":"POL-BAD-202","claimType":"Medical","claimedAmount":2100.00,"description":"Policy should fail validation"}' \
    "POLICY_REJECTED"

  run_case "SUSPENDED" \
    "Documents are missing" \
    "After identity+policy+fraud, document review step needs more docs -> workflow puts claim into SUSPENDED state (waiting for docs)" \
    '{"customerName":"Demo Missing Docs","customerIdentifier":"ID-VALID-102","policyNumber":"POL-OK-102","claimType":"Medical","claimedAmount":3200.00,"description":"Routine treatment but missing-doc for discharge papers"}' \
    "SUSPENDED"

  run_case "DOCUMENTS_REJECTED" \
    "Documents are invalid" \
    "Document review step detects invalid docs -> XOR gateway rejects claim with DOCUMENTS_REJECTED" \
    '{"customerName":"Demo Invalid Docs","customerIdentifier":"ID-VALID-203","policyNumber":"POL-OK-203","claimType":"Medical","claimedAmount":3300.00,"description":"Routine treatment but invalid-doc attachments provided"}' \
    "DOCUMENTS_REJECTED"

  run_case "EXPERT_REJECTED" \
    "Expert denies the claim" \
    "Expert assessment step returns reject -> claim ends as REJECTED (after passing identity/policy/fraud/rules)" \
    '{"customerName":"Demo Expert Reject","customerIdentifier":"ID-VALID-204","policyNumber":"POL-OK-204","claimType":"Medical","claimedAmount":2800.00,"description":"Case details are unclear and need expert rejection"}' \
    "REJECTED"

  run_case "PAYMENT_FAILED" \
    "Payment authorization denied" \
    "Claim is approved, then internal payment authorization fails -> claim ends as REJECTED (last gate before completion)" \
    '{"customerName":"Demo Payment Denied","customerIdentifier":"ID-VALID-205","policyNumber":"POL-OK-205","claimType":"Medical","claimedAmount":4500.00,"description":"Valid claim path that should fail at payment authorization"}' \
    "REJECTED"

  run_case "HIGH_FRAUD" \
    "Auto-rejected due to high fraud risk" \
    "gRPC call to fraud-detection-service returns HIGH risk and rules engine auto-rejects (XOR gateway) -> AUTO_REJECTED" \
    '{"customerName":"Demo High Fraud","customerIdentifier":"ID-VALID-103","policyNumber":"POL-OK-103","claimType":"Property","claimedAmount":9000.00,"description":"suspicious staged accident with inconsistent details"}' \
    "AUTO_REJECTED"
  
  run_graphql_example

  print_section "DEMO COMPLETED SUCCESSFULLY"
  echo
  print_info "All workflow scenarios passed validation"
  print_info "Total scenarios executed: $SCENARIOS_RUN"
  print_info "All 4 required protocols demonstrated:"
  print_info "  - REST: Claim submission"
  print_info "  - SOAP: Policy validation"
  print_info "  - gRPC: Fraud detection"
  print_info "  - GraphQL: Claim tracking"
  echo
  print_info "Workflow engine: Flowable BPMN (embedded in orchestrator)"
  
  if [[ "$KEEP_RUNNING" == "true" ]]; then
    echo
    print_section "SERVICES STILL RUNNING FOR MANUAL EXPLORATION"
    echo
    print_info "Swagger UIs are available at:"
    print_info "  - http://localhost:8081/swagger-ui.html (REST: Claim Submission)"
    print_info "  - http://localhost:8080/swagger-ui.html (REST: Workflow Orchestrator + Flowable)"
    print_info "  - http://localhost:8082/swagger-ui.html (GraphQL: Claim Tracking)"
    print_info "  - http://localhost:8083/swagger-ui.html (gRPC docs + HTTP demo wrapper)"
    print_info "  - http://localhost:8084/swagger-ui.html (SOAP: Policy Validation)"
    echo
    print_info "To stop all services, run: $0 --stop"
    echo
  else
    echo
    print_info "Services are still running in background for manual testing"
    echo
    print_info "To stop all services, run: $0 --stop"
    echo
  fi
}

main "$@"
