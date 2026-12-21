# Conftest / OPA policy for the production manifests. `deploy/scripts/validate.sh` runs it in CI.
package main

import rego.v1

workload_kinds := {"Deployment", "StatefulSet", "Rollout"}

is_workload if input.kind in workload_kinds

pod_spec := input.spec.template.spec

describe(c) := sprintf("%s/%s container %q", [input.kind, input.metadata.name, c.name])

has_tag(image) if contains(image, "@sha256:")

has_tag(image) if {
	segments := split(image, "/")
	contains(segments[count(segments) - 1], ":")
}

run_as_non_root(c) if c.securityContext.runAsNonRoot == true

run_as_non_root(_) if pod_spec.securityContext.runAsNonRoot == true

deny contains msg if {
	is_workload
	some c in pod_spec.containers
	not has_tag(c.image)
	msg := sprintf("%s: image %q must have an explicit tag or digest", [describe(c), c.image])
}

deny contains msg if {
	is_workload
	some c in pod_spec.containers
	endswith(c.image, ":latest")
	msg := sprintf("%s: the :latest tag is not allowed (%q)", [describe(c), c.image])
}

deny contains msg if {
	is_workload
	some c in pod_spec.containers
	some kind, field in {"requests": "cpu", "requests": "memory", "limits": "cpu", "limits": "memory"}
	not c.resources[kind][field]
	msg := sprintf("%s: resources.%s.%s must be set", [describe(c), kind, field])
}

deny contains msg if {
	is_workload
	some c in pod_spec.containers
	not run_as_non_root(c)
	msg := sprintf("%s: must run as non-root (runAsNonRoot: true)", [describe(c)])
}

deny contains msg if {
	is_workload
	some c in pod_spec.containers
	c.securityContext.readOnlyRootFilesystem != true
	msg := sprintf("%s: readOnlyRootFilesystem must be true", [describe(c)])
}

deny contains msg if {
	is_workload
	some c in pod_spec.containers
	c.securityContext.allowPrivilegeEscalation != false
	msg := sprintf("%s: allowPrivilegeEscalation must be false", [describe(c)])
}

deny contains msg if {
	is_workload
	some c in pod_spec.containers
	some probe in ["readinessProbe", "livenessProbe"]
	not c[probe]
	msg := sprintf("%s: %s is required", [describe(c), probe])
}

deny contains msg if {
	is_workload
	pod_spec.hostNetwork == true
	msg := sprintf("%s/%s: hostNetwork is not allowed", [input.kind, input.metadata.name])
}
