#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TRANSCRIPT_DIR="$ROOT_DIR/.demo-transcripts"
TRANSCRIPT_FILE="$TRANSCRIPT_DIR/pedagogic-demo.log"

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

# Run this script under `script` so the whole console output is saved.
if [[ "${1:-}" != "--inner" ]]; then
  mkdir -p "$TRANSCRIPT_DIR"
  if command -v script >/dev/null 2>&1; then
    print_section "PEDAGOGIC DEMO (with transcript)"
    print_step "Starting demo and recording the whole console output"
    script -q -c "$0 --inner" "$TRANSCRIPT_FILE"
    echo
    echo "Transcript saved to: $TRANSCRIPT_FILE"
    exit 0
  fi

  # Fallback if `script` is not installed.
  print_section "PEDAGOGIC DEMO (no script command found)"
  print_step "Running demo without transcript recording"
  exec "$0" --inner
fi

print_section "WHAT WE ARE ABOUT TO DEMONSTRATE"
echo "This project is an end-to-end insurance claim processing workflow."
echo "We will start all microservices, then run 8 scenarios that cover all workflow branches."
echo

echo "Protocols covered:"
echo "- REST (claim submission + orchestrator endpoints)"
echo "- SOAP (policy validation)"
echo "- gRPC (fraud detection)"
echo "- GraphQL (claim tracking)"

print_section "STEP 1: START SERVICES + RUN FULL VALIDATION"
print_step "Running ./run-demo.sh (this starts services, waits for readiness, runs scenarios)"
"$ROOT_DIR/run-demo.sh"

echo
print_section "STEP 2: OPTIONAL MANUAL EXPLORATION"
echo "If you want to show Swagger UIs after the automated run, open:"echo "- http://localhost:8081/swagger-ui.html (REST: claim submission)"
echo "- http://localhost:8080/swagger-ui.html (REST: orchestrator)"
echo "- http://localhost:8082/swagger-ui.html (GraphQL endpoint documented)"
echo "- http://localhost:8083/swagger-ui.html (gRPC docs + demo wrapper endpoint)"
echo "- http://localhost:8084/swagger-ui.html (SOAP documented)"

echo
print_section "STEP 3: OPEN SWAGGER (services are still running)"
echo "Now the services stay running so you can open Swagger and show it to the professor."
echo "Open in browser:"
echo "- http://localhost:8081/swagger-ui.html (REST: claim submission)"
echo "- http://localhost:8080/swagger-ui.html (REST: orchestrator)"
echo "- http://localhost:8082/swagger-ui.html (GraphQL documented)"
echo "- http://localhost:8083/swagger-ui.html (gRPC documented + demo wrapper)"
echo "- http://localhost:8084/swagger-ui.html (SOAP documented)"

echo
print_section "HOW TO STOP SERVICES"
echo "When you are done, stop everything with:"
echo "  ./run-demo.sh --stop"
