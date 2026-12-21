#!/usr/bin/env bash
# Validates the Kubernetes deployment files. Needs: kustomize, kubeconform, conftest on the PATH.
# Used by CI (GitHub Actions and the Jenkinsfile) and runnable locally.
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
out="${TMPDIR:-/tmp}"
crd_schemas='https://raw.githubusercontent.com/datreeio/CRDs-catalog/main/{{.Group}}/{{.ResourceKind}}_{{.ResourceAPIVersion}}.json'

for overlay in dev prod; do
  echo "==> kustomize build: $overlay"
  kustomize build "$root/k8s/overlays/$overlay" > "$out/streamforge-$overlay.yaml"

  echo "==> kubeconform (schema validation): $overlay"
  kubeconform -strict -summary -ignore-missing-schemas \
    -schema-location default -schema-location "$crd_schemas" \
    "$out/streamforge-$overlay.yaml"
done

echo "==> policy unit tests"
conftest verify --policy "$root/policy"

echo "==> policy check against the production manifests"
conftest test --policy "$root/policy" "$out/streamforge-prod.yaml"

echo "All deployment checks passed."
