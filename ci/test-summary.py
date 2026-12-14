"""Puts a table of test results on the run's summary page in GitHub Actions.

    python3 ci/test-summary.py regression-tests/logs

It reads every JUnit report (TEST-*.xml) that Maven wrote under the folder,
one table per run folder (v1-run1, v2-run1, ...), and lists every failed test
with the first line of its message. On your own laptop it prints the same
tables to the screen.

It does not decide whether the build is green: the Maven step does that.
It fails only when there are no results at all, because a stage that ran no
tests is not a green stage, whatever colour GitHub shows.
"""
import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def first_line(text, limit=150):
    line = (text or "").strip().splitlines()[0] if (text or "").strip() else ""
    line = line.replace("|", "/")
    return line if len(line) <= limit else line[:limit - 3] + "..."


def read_run(folder):
    """Counts and failed tests for one run folder."""
    count = {"tests": 0, "failed": 0, "errors": 0, "skipped": 0, "flaky": 0}
    failed = []
    for report in sorted(folder.glob("TEST-*.xml")):
        root = ET.parse(report).getroot()
        suites = [root] if root.tag == "testsuite" else root.iter("testsuite")
        for suite in suites:
            for case in suite.iter("testcase"):
                count["tests"] += 1
                name = case.get("classname", "").split(".")[-1] + "." + case.get("name", "")
                problem = case.find("failure")
                kind = "failed"
                if problem is None:
                    problem = case.find("error")
                    kind = "errors"
                if problem is not None:
                    count[kind] += 1
                    message = problem.get("message") or problem.text or problem.get("type", "")
                    failed.append((name, first_line(message)))
                elif case.find("skipped") is not None:
                    count["skipped"] += 1
                elif case.find("flakyFailure") is not None or case.find("flakyError") is not None:
                    count["flaky"] += 1   # failed first, passed on a rerun
    return count, failed


def render(folders, base, escape):
    """The tables as Markdown. escape=True for the web page, where < and > would be read as HTML."""
    def safe(t):
        return t.replace("<", "&lt;").replace(">", "&gt;") if escape else t
    out = []
    total = 0
    for folder in folders:
        c, failed = read_run(folder)
        total += c["tests"]
        passed = c["tests"] - c["failed"] - c["errors"] - c["skipped"]
        out.append(f"### Tests: {folder.name}")
        out.append("")
        out.append("| Tests | Passed | Failed | Errors | Skipped | Passed only on a rerun |")
        out.append("|---|---|---|---|---|---|")
        out.append(f"| {c['tests']} | {passed} | {c['failed']} | {c['errors']} | {c['skipped']} | {c['flaky']} |")
        out.append("")
        if failed:
            out.append("| Red test | First line of the message |")
            out.append("|---|---|")
            out += [f"| {safe(name)} | {safe(message)} |" for name, message in failed]
            out.append("")
    if total == 0:
        out.append("### No test results")
        out.append("")
        out.append(f"Nothing under {base} says that a test ran. Did Maven start? "
                   "Does any test carry the tag this stage selects?")
    return "\n".join(out) + "\n", total


def main():
    base = Path(sys.argv[1] if len(sys.argv) > 1 else "regression-tests/logs")
    folders = sorted({p.parent for p in base.rglob("TEST-*.xml")}) if base.exists() else []
    text, total = render(folders, base, escape=False)
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as f:
            f.write(render(folders, base, escape=True)[0])
    print(text)
    if total == 0:
        print("::error::No test ran in this stage.")
        sys.exit(1)


if __name__ == "__main__":
    main()
