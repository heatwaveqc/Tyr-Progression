# Repository settings

Canonical local nonsecret administrative readback for `heatwaveqc/Tyr-Progression`. GitHub remains authoritative. Authorization and coordination: [Standards #103](https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103), [local readback](https://github.com/heatwaveqc/Tyr-Progression/issues/5#issuecomment-7426286802). Observed at **2026-12-04T22:44:32Z** using existing owner-local GitHub CLI access as `heatwaveqc`; no credential values were exported. This records the initial administrative readback and separately dated activation setting; it is not authority to merge or release.

## Verified scalar settings

The owner confirmed repository variable `TYR_NATIVE_INTEGRATION_ENABLED` is set to literal **true** via GitHub UI, recorded at 2026-12-05T16:37:39Z in [the activation readback](https://github.com/heatwaveqc/Tyr-Progression/issues/5#issuecomment-7441462343). The connector cannot independently read the privileged variable endpoint; the actual hosted execute entrypoint must corroborate the value before any native grant. All other scalar receipts retain their original verification times. No other setting change was requested or reported. Release enablement and secret values are outside this snapshot.

<!-- tyr-settings:begin -->
```json
{
  "repository": "heatwaveqc/Tyr-Progression",
  "schema": 1,
  "settings": {
    "actions.setting.allowed_actions": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Progression/issues/5#issuecomment-7426286802",
      "kind": "nonsecret",
      "value": "selected",
      "verified_at": "2026-12-04T22:44:32Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "actions.setting.can_approve_pull_request_reviews": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Progression/issues/5#issuecomment-7426286802",
      "kind": "nonsecret",
      "value": false,
      "verified_at": "2026-12-04T22:44:32Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "actions.setting.default_workflow_permissions": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Progression/issues/5#issuecomment-7426286802",
      "kind": "nonsecret",
      "value": "read",
      "verified_at": "2026-12-04T22:44:32Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "actions.setting.enabled": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Progression/issues/5#issuecomment-7426286802",
      "kind": "nonsecret",
      "value": true,
      "verified_at": "2026-12-04T22:44:32Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "actions.variable.TYR_NATIVE_INTEGRATION_ENABLED": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Progression/issues/5#issuecomment-7441462343",
      "kind": "nonsecret",
      "value": "true",
      "verified_at": "2026-12-05T16:37:39Z",
      "verified_by": "heatwaveqc",
      "workstream": "Owner UI activation readback; Progression #5 / Standards #103"
    },
    "repository.allow_auto_merge": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Progression/issues/5#issuecomment-7426286802",
      "kind": "nonsecret",
      "value": false,
      "verified_at": "2026-12-04T22:44:32Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "repository.allow_merge_commit": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Progression/issues/5#issuecomment-7426286802",
      "kind": "nonsecret",
      "value": true,
      "verified_at": "2026-12-04T22:44:32Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "repository.delete_branch_on_merge": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Progression/issues/5#issuecomment-7426286802",
      "kind": "nonsecret",
      "value": true,
      "verified_at": "2026-12-04T22:44:32Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    }
  }
}
```
<!-- tyr-settings:end -->

## Native protection baseline

- Repository numeric ID: `1479767572`; trusted default: `main`; intended integration target: `main`.
- Default source at capture: `186df2a324f79d48c45b872a11c7efa452a5a98e`. This is historical provenance, not an expected future branch tip.
- Governance: `613440fc962af4b7649c81b0d2ac270ef9634b84`. Executable adoption pin: `cdcb79e1dbd68929de0bd49c0c6af2f55e9be8f4`; no floating executable ref.
- Verified native required contexts/apps: `[{"context": "compile-and-test", "integration_id": 15368}]`.
- Native ruleset/effective-rule GETs were performed with owner authority; ordinary runner omission is not empty/no-bypass proof. Runtime must follow the accepted baseline-and-native-enforcement contract.

### Protect Main (28624398)

Active enforcement `active`, target conditions `{"ref_name": {"exclude": [], "include": ["refs/heads/main"]}}`, owner-visible bypass actors `[]`, owner bypass capability `never`. Exact reviewed rule definitions:

```json
[
  {
    "type": "deletion"
  },
  {
    "type": "non_fast_forward"
  },
  {
    "type": "pull_request",
    "parameters": {
      "required_approving_review_count": 0,
      "dismiss_stale_reviews_on_push": false,
      "required_reviewers": [],
      "require_code_owner_review": false,
      "require_last_push_approval": false,
      "required_review_thread_resolution": false,
      "require_extra_approval_for_unattributed_changes": true,
      "allowed_merge_methods": [
        "merge",
        "squash",
        "rebase"
      ]
    }
  },
  {
    "type": "required_status_checks",
    "parameters": {
      "strict_required_status_checks_policy": true,
      "do_not_enforce_on_create": false,
      "required_status_checks": [
        {
          "context": "compile-and-test",
          "integration_id": 15368
        }
      ]
    }
  }
]
```

Effective rules for the intended target: corroborated with the exact ruleset definitions above. Zero platform approvals does not waive recorded semantic review and a bounded authenticated grant.

## Actions visibility and CI evidence

Provider `heatwaveqc/Tyr-Development-Standards` is public and shares the repository owner. Existing Actions policy is preserved. GitHub documents same-owner actions/reusable workflows as allowed in selected-owner policy; no broad wildcard was added. Actual reusable resolution and repository-local token operation must still be verified after reviewed installation.

Selected external policy: `{"github_owned_allowed": true, "patterns_allowed": ["gradle/actions/*"], "verified_allowed": false}`.

Observed successful [run 47133748994](https://github.com/heatwaveqc/Tyr-Progression/actions/runs/47133748994) at `186df2a324f79d48c45b872a11c7efa452a5a98e`, workflow ID `437804560`, path `.github/workflows/module-ci.yml`, workflow blob `d9a85b710bb24a99df49a546c61c36c0e0bc5af3`. This is historical gate inventory, not a fresh receipt for a future PR.

- `module / verify`: success, native job `144350126808`. Ordered observed steps: `Set up job`; `Checkout exact candidate`; `Verify checkout and toolchain selection`; `Run actions/setup-java@v4`; `Run gradle/actions/setup-gradle@v4`; `Compile, run module checks, build local JAR`; `Verify tests, JAR metadata and record artifact provenance`; `Retain verification evidence`; `Post Run gradle/actions/setup-gradle@v4`; `Post Run actions/setup-java@v4`; `Post Checkout exact candidate`; `Complete job`.
- `compile-and-test`: success, native job `144351641384`. Ordered observed steps: `Set up job`; `Require successful shared module verification`; `Complete job`.

## Adoption disposition

Required compile-and-test is a wrapper without checkout; module / verify carries actual exact-candidate evidence. Shared-profile compatibility for the required wrapper was accepted in Standards #107, immutable tooling pin `8bb1dd32d811a08f7dab5d691236b83c6893436d`; the enforced context remains unchanged. Local AGENTS still requires explicit integration delegation.

The installed caller passed hosted read-only startup, missing-grant hold, paired receipt and revocation on #5. Native mode is restricted to the harmless fixture and requires hosted no-grant verification and fresh exact acceptance; no product merge, build, gameplay or release acceptance is asserted. No automated stale-head advancement. Local integration writer owns adoption and any separately reviewed activation; recheck settings/policy and reconcile this mirror on actual changes. [Shared installation contract](https://github.com/heatwaveqc/Tyr-Development-Standards/blob/613440fc962af4b7649c81b0d2ac270ef9634b84/docs/integration-consumer-installation.md). Existing local settings checklists and stricter authority remain in force.
