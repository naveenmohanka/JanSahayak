"""Validate the actual batch command and schedule boundaries without secrets."""
from pathlib import Path
import re
import subprocess
import textwrap
import unittest

WORKFLOW = (Path(__file__).resolve().parents[1] /
            ".github/workflows/autonomous-catalogue.yml").read_text(encoding="utf-8")
BATCH = WORKFLOW.split("- name: Research and validate candidate batch", 1)[1].split("- name:", 1)[0]
COMMAND = textwrap.dedent(BATCH.split("run: |", 1)[1])


class CatalogueScheduleTest(unittest.TestCase):
    def test_only_recovery_slots_get_catch_up_and_skip_discovery(self):
        slots = re.findall(r"- cron: '([^']+)'", WORKFLOW)
        primary = ["30 22 * * *", "30 2,7,12,17 * * *"]
        recovery = ["17 0,4,9,14 * * *", "54 17 * * *"]
        self.assertCountEqual(slots, primary + recovery)
        selected = re.findall(r"github.event.schedule == '([^']+)'", BATCH)
        self.assertCountEqual(selected, recovery)
        for cron in recovery:
            self.assertEqual(WORKFLOW.count(cron), 2)
        self.assertIn("group: autonomous-catalogue-engine", WORKFLOW)
        self.assertIn("cancel-in-progress: false", WORKFLOW)
        self.assertIn("ref: ${{ github.sha }}", WORKFLOW)
        self.assertIn("working-directory: backend", WORKFLOW)
        self.assertIn("github.event_name == 'push' && '10' || inputs.limit || '100'", BATCH)

    def test_pass_worker_flag_only_on_recovery(self):
        stub = COMMAND.replace(".agent/bin/python", "printf '%s\\n'")
        for recovery, limit in [("false", "10"), ("false", "100"), ("true", "100")]:
            env = {"CATCH_UP": recovery, "BATCH_LIMIT": limit, "CATALOGUE_INGEST_URL": "fixture"}
            result = subprocess.run(["bash", "-eu", "-c", stub], env=env,
                                    capture_output=True, text=True, check=True)
            expected = ["-m", "scripts.autonomous_catalogue", "--limit", limit,
                        "--time-budget", "1500", "--out", "autonomous-report.json"]
            if recovery == "true":
                expected.append("--catch-up")
            self.assertEqual(result.stdout.splitlines(), expected)

    def test_summary_scripts_compile(self):
        blocks = re.findall(r"python3 - <<'PY'[^\n]*\n(.*?)\n          PY", WORKFLOW, re.S)
        self.assertEqual(len(blocks), 2)
        for code in blocks:
            compile(textwrap.dedent(code), "<job-summary>", "exec")

    def test_summary_distinguishes_fallback_and_ignores_failed_calls(self):
        import json
        import sys
        from tempfile import TemporaryDirectory

        code = re.findall(r"python3 - <<'PY'[^\n]*\n(.*?)\n          PY", WORKFLOW, re.S)[1]
        extract = {"stage": "extract", "kind": "ok", "route": "A", "family": "one"}
        check = {**extract, "stage": "verify"}
        other = {**check, "route": "B", "family": "two"}
        failed = {**check, "kind": "transient"}
        cases = [[extract, check], [extract, failed, other], [other], [extract, failed]]
        report = {"decisions": [{"id": "private-id", "diagnostics": {"route_events": events}}
                                for events in cases]}
        with TemporaryDirectory() as folder:
            (Path(folder) / "autonomous-report.json").write_text(json.dumps(report))
            result = subprocess.run([sys.executable, "-c", textwrap.dedent(code)], cwd=folder,
                                    capture_output=True, text=True, check=True)
        self.assertIn("'same route': 1", result.stdout)
        self.assertIn("'other family': 1", result.stdout)
        self.assertIn("'no comparable extraction': 1", result.stdout)
        self.assertNotIn("private-id", result.stdout)

