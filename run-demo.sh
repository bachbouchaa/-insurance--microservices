#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_DIR="$ROOT_DIR/.demo-logs"
PID_FILE="$ROOT_DIR/.demo-pids"

PORTS=(8080 8081 8082 8083 8084 9091)
SERVICES=(
  policy-validation-service
  fraud-detection-service
  workflow-orchestrator
  claim-tracking-service
  claim-submission-service
)

SCENARIOS_RUN=0

print_info() {
  echo "[demo] $*"
}

print_error() {
  echo "[demo][error] $*" >&2
}

print_section() {
  local title="$1"
  echo
  echo "[demo] ============================================================"
  echo "[demo] $title"
  echo "[demo] ============================================================"
}

print_step() {
  local text="$1"
  echo "[demo][step] $text"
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

  print_step "Starting $module"
  nohup mvn -q -f "$ROOT_DIR/$module/pom.xml" spring-boot:run > "$log_file" 2>&1 &
  local pid=$!
  echo "$pid $module" >> "$PID_FILE"
  print_info "$module started with launcher pid $pid (log: $log_file)"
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
  local payload="$3"
  local expected_status="$4"

  local submit_response claim_id submit_status workflow_response workflow_status reason

  ((SCENARIOS_RUN += 1))
  print_section "Scenario $SCENARIOS_RUN: $case_name"
  print_info "$case_description"
  print_info "Expected final status: $expected_status"
  print_step "Submitting claim to claim-submission-service"
  print_info "Payload: $payload"

  submit_response="$(submit_claim "$payload")"
  print_info "Submission response: $submit_response"

  claim_id="$(json_get_string claimId "$submit_response")"
  submit_status="$(json_get_string currentStatus "$submit_response")"

  if [[ -z "$claim_id" ]]; then
    print_error "Case $case_name failed: could not parse claimId"
    print_error "Response: $submit_response"
    exit 1
  fi

  print_info "Parsed claimId: $claim_id"
  print_info "Submission reported status: $submit_status"
  print_step "Fetching orchestrator status and history"

  workflow_response="$(fetch_workflow_status "$claim_id")"
  print_info "Workflow response: $workflow_response"

  workflow_status="$(json_get_string currentStatus "$workflow_response")"
  reason="$(json_get_string reason "$workflow_response")"

  assert_equals "$expected_status" "$workflow_status" "$case_name"
  print_info "Scenario result: PASS"
  print_info "Final workflow status: $workflow_status"
  if [[ -n "$reason" ]]; then
    print_info "Workflow reason: $reason"
  fi

  if [[ "$expected_status" == "COMPLETED" ]]; then
    COMPLETED_CLAIM_ID="$claim_id"
  fi
}

run_graphql_example() {
  if [[ -z "${COMPLETED_CLAIM_ID:-}" ]]; then
    print_error "No completed claim id available for GraphQL demo"
    exit 1
  fi

  print_section "GraphQL Tracking Verification"
  print_step "Querying claim and claimHistory from claim-tracking-service"

  local gql_payload gql_response
  gql_payload=$(cat <<EOF
{"query":"query(\$id:String!){ claim(claimId:\$id){ claimId currentStatus approvedAmount } claimHistory(claimId:\$id){ status message } }","variables":{"id":"${COMPLETED_CLAIM_ID}"}}
EOF
)
  gql_response="$(curl -sS -m 30 -X POST http://localhost:8082/graphql -H 'Content-Type: application/json' -d "$gql_payload")"
  print_info "GraphQL response: $gql_response"

  if ! echo "$gql_response" | grep -q "$COMPLETED_CLAIM_ID"; then
    print_error "GraphQL demo did not return expected claim id"
    print_error "GraphQL response: $gql_response"
    exit 1
  fi

  print_info "GraphQL case passed for claim=$COMPLETED_CLAIM_ID"
}

main() {
  if [[ "${1:-}" == "--stop" ]]; then
    print_section "Stopping Demo Services"
    stop_started_services
    print_info "Stopping any remaining listeners on demo ports"
    local port
    for port in "${PORTS[@]}"; do
      kill_port_processes "$port"
    done
    print_info "Done."
    exit 0
  fi

  require_command java
  require_command mvn
  require_command curl
  require_command ss
  require_command sed
  require_command awk

  print_section "Demo Bootstrap"
  mkdir -p "$LOG_DIR"
  : > "$PID_FILE"

  print_info "Cleaning up old processes on demo ports"
  local port
  for port in "${PORTS[@]}"; do
    kill_port_processes "$port"
  done

  print_info "Building all modules"
  (
    cd "$ROOT_DIR"
    mvn -q -DskipTests package
  )
  print_info "Build completed"

  print_section "Starting Services"
  local module
  for module in "${SERVICES[@]}"; do
    start_service "$module"
  done

  print_section "Waiting For Service Ports"
  for port in "${PORTS[@]}"; do
    if [[ "$port" == "8083" ]]; then
      continue
    fi
    if ! wait_for_port "$port" 90; then
      print_error "Port $port did not become ready"
      exit 1
    fi
  done

  print_section "Readiness Checks"
  wait_for_http_code "http://localhost:8081/claims/health" "200" 60 || { print_error "claim-submission-service is not healthy"; exit 1; }
  wait_for_http_code "http://localhost:8080/internal/workflow/status/NOPE" "200 404" 60 || { print_error "workflow-orchestrator is not reachable"; exit 1; }
  wait_for_http_code "http://localhost:8084/ws" "200 404 405" 60 || { print_error "policy-validation-service is not reachable"; exit 1; }
  wait_for_graphql 60 || { print_error "claim-tracking-service GraphQL endpoint is not ready"; exit 1; }

  print_section "Workflow Scenarios"
  run_case "approval" "Full happy path through all workflow steps to completion." '{"customerName":"Demo Approved","customerIdentifier":"ID-VALID-101","policyNumber":"POL-OK-101","claimType":"Medical","claimedAmount":2500.00,"description":"Routine covered treatment with complete records"}' "COMPLETED"
  run_case "identity_rejected" "Identity check fails immediately when identifier does not start with ID-VALID." '{"customerName":"Demo Bad Identity","customerIdentifier":"ID-BAD-201","policyNumber":"POL-OK-201","claimType":"Medical","claimedAmount":1800.00,"description":"Identity should fail before policy/fraud checks"}' "IDENTITY_REJECTED"
  run_case "policy_rejected" "Policy validation fails for policy numbers that are not POL-OK." '{"customerName":"Demo Bad Policy","customerIdentifier":"ID-VALID-202","policyNumber":"POL-BAD-202","claimType":"Medical","claimedAmount":2100.00,"description":"Policy should fail validation"}' "POLICY_REJECTED"
  run_case "missing_documents" "Document review suspends the claim when description includes missing-doc." '{"customerName":"Demo Missing Docs","customerIdentifier":"ID-VALID-102","policyNumber":"POL-OK-102","claimType":"Medical","claimedAmount":3200.00,"description":"Routine treatment but missing-doc for discharge papers"}' "SUSPENDED"
  run_case "invalid_documents" "Document review rejects the claim when description includes invalid-doc." '{"customerName":"Demo Invalid Docs","customerIdentifier":"ID-VALID-203","policyNumber":"POL-OK-203","claimType":"Medical","claimedAmount":3300.00,"description":"Routine treatment but invalid-doc attachments provided"}' "DOCUMENTS_REJECTED"
  run_case "expert_rejected" "Expert assessment rejects when details are unclear, even after earlier checks pass." '{"customerName":"Demo Expert Reject","customerIdentifier":"ID-VALID-204","policyNumber":"POL-OK-204","claimType":"Medical","claimedAmount":2800.00,"description":"Case details are unclear and need expert rejection"}' "REJECTED"
  run_case "payment_authorization_failed" "Payment authorization denial must reject the claim." '{"customerName":"Demo Payment Denied","customerIdentifier":"ID-VALID-205","policyNumber":"POL-OK-205","claimType":"Medical","claimedAmount":4500.00,"description":"Valid claim path that should fail at payment authorization"}' "REJECTED"
  run_case "high_fraud" "Eligibility rules auto-reject high fraud risk claims above threshold." '{"customerName":"Demo High Fraud","customerIdentifier":"ID-VALID-103","policyNumber":"POL-OK-103","claimType":"Property","claimedAmount":9000.00,"description":"suspicious staged accident with inconsistent details"}' "AUTO_REJECTED"
  run_graphql_example

  print_section "Demo Completed"
  print_info "All demo checks passed."
  print_info "Total scenarios executed: $SCENARIOS_RUN"
  print_info "Services are running in background."
  print_info "Logs directory: $LOG_DIR"
  print_info "PID file: $PID_FILE"
  print_info "To stop everything: $0 --stop"
}

main "$@"
