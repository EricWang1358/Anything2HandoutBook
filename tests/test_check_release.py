import copy
import importlib.util
import json
from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "skills/anything2handoutbook/scripts/check_release.py"
SPEC = importlib.util.spec_from_file_location("check_release", SCRIPT)
gate = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(gate)
GOAL_SCRIPT = SCRIPT.with_name("check_goal_release.py")


def write_json(path, value):
    path.write_text(json.dumps(value, ensure_ascii=False), encoding="utf-8")


def fixture(root, draft_file, reader_file):
    draft = gate.snapshot(root, [draft_file])
    delivery = gate.snapshot(root, [reader_file])
    record = {
        "author": "writer",
        "draft": draft,
        "delivery": delivery,
        "questions": ["Q1"],
        "claims": ["C1"],
        "reviews": ["review-1.json", "review-2.json"],
        "reader_check": "reader.json",
    }
    point = {"score": 2, "evidence": "Synthetic pass evidence."}
    review = {
        "reviewer": "reviewer-1",
        "draft_id": draft["id"],
        "scores": {dimension: [point] * 5 for dimension in gate.DIMENSIONS},
        "methods": [point] * 10,
        "blockers": [],
        "questions": {"Q1": {
            "status": "pass",
            "attempt": "At n=1, n+1 equals 2.",
            "alternative": "n=2 is disallowed by the explicit n=1.",
            "observation": "The key also requires 2.",
        }},
        "claims": {"C1": {
            "status": "pass",
            "location": "Example 1",
            "probe": "Compare n+1 with n for the same allowed input.",
            "expected": "2 vs 1",
            "observed": "2 vs 1",
        }},
    }
    route = {
        "reader": "reviewer-2",
        "draft_id": draft["id"],
        "delivery_id": delivery["id"],
        "steps": {step: {
            "status": "pass",
            "location": reader_file,
            "action": "Run the synthetic reader step.",
            "observation": "The control evidence agrees.",
        } for step in gate.ROUTE},
    }
    write_json(root / "review-1.json", review)
    review = copy.deepcopy(review)
    review["reviewer"] = "reviewer-2"
    write_json(root / "review-2.json", review)
    write_json(root / "reader.json", route)
    write_json(root / "release.json", record)
    return record, review, route


class CheckRelease(unittest.TestCase):
    def setUp(self):
        workspace = TemporaryDirectory()
        self.addCleanup(workspace.cleanup)
        self.root = Path(workspace.name).resolve()
        (self.root / "draft.md").write_text("n=1. Calculate n+1.", encoding="utf-8")
        (self.root / "reader.md").write_text("n=1. Calculate n+1.", encoding="utf-8")
        self.record, self.review, self.route = fixture(self.root, "draft.md", "reader.md")

    def test_pass(self):
        self.assertEqual(gate.assess(self.root, self.record), [])

    def test_perfect_score_does_not_override_observed_failures(self):
        self.review["questions"]["Q1"]["status"] = "fail"
        self.review["claims"]["C1"]["status"] = "pending"
        write_json(self.root / "review-2.json", self.review)
        self.route["steps"]["practice"]["status"] = "fail"
        write_json(self.root / "reader.json", self.route)
        problems = gate.assess(self.root, self.record)
        self.assertEqual(len(problems), 3)
        for label in ("Question/Q1: fail", "Claim/C1: pending", "Reader route/practice: fail"):
            self.assertTrue(any(problem.startswith(label) for problem in problems), problems)

    def test_changed_deliverable_blocks_release(self):
        (self.root / "reader.md").write_text("Changed after reader acceptance.", encoding="utf-8")
        self.assertIn("Delivery: changed file reader.md", gate.assess(self.root, self.record))

    def test_old_reader_report_cannot_cover_refrozen_delivery(self):
        (self.root / "reader.md").write_text("New layout.", encoding="utf-8")
        self.record["delivery"] = gate.snapshot(self.root, ["reader.md"])
        with self.assertRaisesRegex(ValueError, "different delivery"):
            gate.assess(self.root, self.record)

    def test_previous_draft_cannot_retain_approval(self):
        (self.root / "draft.md").write_text("Changed premise.", encoding="utf-8")
        self.record["draft"] = gate.snapshot(self.root, ["draft.md"])
        with self.assertRaisesRegex(ValueError, "different draft"):
            gate.assess(self.root, self.record)

    def test_summary_score_is_insufficient(self):
        write_json(self.root / "review-2.json", {
            "reviewer": "reviewer-2", "draft_id": self.record["draft"]["id"], "grade": 10,
        })
        with self.assertRaisesRegex(KeyError, "scores"):
            gate.assess(self.root, self.record)

    def test_reusing_a_review_identity_blocks_release(self):
        self.review["reviewer"] = "reviewer-1"
        write_json(self.root / "review-2.json", self.review)
        with self.assertRaisesRegex(ValueError, "identity reused"):
            gate.assess(self.root, self.record)

    def test_pdf_prompts_are_verified_directly(self):
        try:
            import pymupdf
        except ImportError:
            self.skipTest("PyMuPDF not installed")

        filename = self.root / "reader.pdf"
        with pymupdf.open() as pdf:
            pdf.new_page()
            pdf.new_page()
            pdf[0].insert_text((30, 30), "Click to reveal the answers")
            pdf[1].insert_text((30, 30), "Reference answers")
            pdf.save(filename)
            pdf[0].insert_link({
                "kind": pymupdf.LINK_GOTO,
                "from": pymupdf.Rect(27, 14, 170, 35),
                "page": 1,
            })
            pdf.save(self.root / "linked.pdf")
        self.assertEqual(
            gate.check_pdf_prompts(self.root, ["reader.pdf"]),
            ["PDF reader.pdf p1: inactive reveal/check prompt"],
        )
        self.assertEqual(gate.check_pdf_prompts(self.root, ["linked.pdf"]), [])


class CheckGoalRelease(unittest.TestCase):
    def setUp(self):
        workspace = TemporaryDirectory()
        self.addCleanup(workspace.cleanup)
        self.root = Path(workspace.name).resolve()
        self.first = self.root / "first"
        self.first.mkdir()
        (self.first / "draft.md").write_text("n=1. Calculate n+1.", encoding="utf-8")
        (self.first / "reader.md").write_text("Question and separated answers.", encoding="utf-8")
        self.record, self.review, _ = fixture(self.first, "draft.md", "reader.md")

    def invoke(self, mode, *extra, status=None):
        payload = ""
        if status is not None:
            payload = json.dumps({
                "hook_event_name": "PreToolUse",
                "tool_name": "update_goal",
                "tool_input": {"status": status},
            })
        return subprocess.run(
            [sys.executable, "-X", "utf8", str(GOAL_SCRIPT), mode, "--root", str(self.root),
             "--require", "first/release.json", "first/reader.md", *extra],
            input=payload, capture_output=True, text=True, encoding="utf-8", check=False,
        )

    def test_requires_every_explicit_delivery(self):
        self.assertEqual(self.invoke("check").returncode, 0)
        result = self.invoke("check", "--require", "second/release.json", "second/reader.md")
        self.assertEqual(result.returncode, 1)
        self.assertIn("second", result.stderr)

    def test_cannot_substitute_a_different_artifact(self):
        result = self.invoke("check", "--require", "first/release.json", "first/other.md")
        self.assertEqual(result.returncode, 1)
        self.assertIn("Expected artifact missing from delivery", result.stderr)

    def test_record_cannot_lower_goal_score_floor(self):
        self.record.update(minimum_average=1, minimum_dimension=1)
        self.review["scores"] = {
            dimension: [{"score": score, "evidence": "Control"} for score in [1, 1, 2, 2, 2]]
            for dimension in gate.DIMENSIONS
        }
        write_json(self.first / "release.json", self.record)
        write_json(self.first / "review-2.json", self.review)
        self.assertEqual(gate.assess(self.first, self.record), [])
        result = self.invoke("check")
        self.assertEqual(result.returncode, 1)
        self.assertIn("Scores below release bar", result.stderr)

    def test_hook_checks_current_bytes_and_blocks_only_completion(self):
        self.assertEqual(self.invoke("codex-hook", status="complete").returncode, 0)
        (self.first / "reader.md").write_text("Changed after acceptance.", encoding="utf-8")
        result = self.invoke("codex-hook", status="complete")
        self.assertEqual(result.returncode, 0)
        denial = json.loads(result.stdout)["hookSpecificOutput"]
        self.assertEqual(denial["permissionDecision"], "deny")
        self.assertIn("changed file reader.md", denial["permissionDecisionReason"])
        for status in ("blocked", "paused"):
            self.assertEqual(self.invoke("codex-hook", status=status).returncode, 0)


if __name__ == "__main__":
    unittest.main()
