package main

import rego.v1

compliant := {
	"kind": "Deployment",
	"metadata": {"name": "demo"},
	"spec": {"replicas": 2, "template": {"spec": {
		"securityContext": {"runAsNonRoot": true},
		"containers": [{
			"name": "app",
			"image": "ghcr.io/example/app:1.0.0",
			"resources": {
				"requests": {"cpu": "100m", "memory": "128Mi"},
				"limits": {"cpu": "500m", "memory": "256Mi"},
			},
			"securityContext": {"readOnlyRootFilesystem": true, "allowPrivilegeEscalation": false},
			"readinessProbe": {"httpGet": {"path": "/r", "port": "http"}},
			"livenessProbe": {"httpGet": {"path": "/l", "port": "http"}},
		}],
	}}},
}

patch(op, path, value) := json.patch(compliant, [{"op": op, "path": path, "value": value}])

test_compliant_workload_passes if {
	count(deny) == 0 with input as compliant
}

test_non_workloads_are_ignored if {
	count(deny) == 0 with input as {"kind": "Service", "metadata": {"name": "svc"}}
}

test_latest_tag_is_denied if {
	bad := patch("replace", "/spec/template/spec/containers/0/image", "ghcr.io/example/app:latest")
	count(deny) > 0 with input as bad
}

test_missing_tag_is_denied if {
	bad := patch("replace", "/spec/template/spec/containers/0/image", "ghcr.io/example/app")
	count(deny) > 0 with input as bad
}

test_digest_is_accepted if {
	good := patch("replace", "/spec/template/spec/containers/0/image", "ghcr.io/example/app@sha256:0123456789abcdef")
	count(deny) == 0 with input as good
}

test_registry_port_without_tag_is_denied if {
	bad := patch("replace", "/spec/template/spec/containers/0/image", "registry.local:5000/app")
	count(deny) > 0 with input as bad
}

test_missing_memory_limit_is_denied if {
	bad := json.patch(compliant, [{"op": "remove", "path": "/spec/template/spec/containers/0/resources/limits/memory"}])
	count(deny) > 0 with input as bad
}

test_root_user_is_denied if {
	bad := patch("replace", "/spec/template/spec/securityContext/runAsNonRoot", false)
	count(deny) > 0 with input as bad
}

test_writable_root_filesystem_is_denied if {
	bad := patch("replace", "/spec/template/spec/containers/0/securityContext/readOnlyRootFilesystem", false)
	count(deny) > 0 with input as bad
}

test_privilege_escalation_is_denied if {
	bad := patch("replace", "/spec/template/spec/containers/0/securityContext/allowPrivilegeEscalation", true)
	count(deny) > 0 with input as bad
}

test_missing_readiness_probe_is_denied if {
	bad := json.patch(compliant, [{"op": "remove", "path": "/spec/template/spec/containers/0/readinessProbe"}])
	count(deny) > 0 with input as bad
}

test_host_network_is_denied if {
	bad := patch("add", "/spec/template/spec/hostNetwork", true)
	count(deny) > 0 with input as bad
}

test_rollout_kind_is_checked_too if {
	bad := json.patch(compliant, [
		{"op": "replace", "path": "/kind", "value": "Rollout"},
		{"op": "replace", "path": "/spec/template/spec/containers/0/image", "value": "x/y:latest"},
	])
	count(deny) > 0 with input as bad
}
