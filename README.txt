ASSIGNMENT 10 - CONTINUOUS INTEGRATION PIPELINE
===============================================

Your Assignment 8 suite runs when somebody remembers to run it, on one
laptop. In this assignment it runs by itself, on a fresh computer, every time
anybody changes the code, and it can stop a bad release from reaching main.
Then you report how often your code was integrated and tested.

  Due: before Practice 15        Weight: 0.4 points
  Effort: about 5 hours          Group: up to three people (your A8 group)


THE RULE  -  READ THIS FIRST
  Every test in the pipeline runs against the app INSIDE THE RUNNER: the pages
  in app/, and in the server stage (Lab 7) the kit's server started on
  127.0.0.1 inside the runner. Never point the suite, JMeter or any other
  tool at the online TodoMVC or at any other site.

  A runner is a computer on the internet. A load test or a scan from it,
  against a site you do not own, is still a test you have no permission to run.

  Keep the repository PRIVATE: it holds your Assignment 8 suite.


WHAT IS IN THIS ZIP
  .github/workflows/ci.yml   the pipeline, with ONE stage: the smoke tests.
                             A worked example: read it, run it, then add the
                             other stages yourself
  release.txt                one line: the version of the app this branch
                             ships. On main: v1
  ci/test-summary.py         puts a table of the test results on the run page
  ci/server-run.sh           Lab 7: one JMeter run against a fresh server,
                             inside the runner (ready-made, do not edit)
  ci/server-stage-snippet.yml  Lab 7: the server stage, to paste into ci.yml
  .gitignore                 what Git must not upload: target, logs,
                             screenshots, your laptop's baseline, .jtl files
  .gitattributes             keeps Linux line ends in files the runner reads

  Unzip it INTO your Assignment 8 folder, so that your folder looks like this:

     a8\
        .github\   ci\   app\   server\   regression-tests\
        release.txt   .gitignore   .gitattributes   (and the A8 files)

  The names .github, .gitignore and .gitattributes start with a dot. Windows
  shows them like any other name; do not rename them.


YOU NEED
  - A GitHub account for every member (free). One member owns the repository
    and invites the others: Settings > Collaborators.
  - Git. In a terminal:  git --version . (IntelliJ has Git built in too.)
  - Your Assignment 8 suite, green on v1 on your laptop.


GETTING STARTED  (Practice 12)
  1. Pick 3 to 6 smoke tests and give each the tag smoke:  @Tag("smoke")
     A test can carry several tags. Good smoke tests are fast and wide: one
     per main feature (add, complete, delete, the counter). Never a timing
     test, and never a screenshot check: on a fresh runner there is no
     baseline, so a screenshot check on v2 fails for that reason alone.
     Check on your laptop:   mvn test -Dgroups=smoke -Dheadless=true
  2. Check your other tags: timing tests  @Tag("perf") , your Lab 6 server
     checks  @Tag("server") . The pipeline chooses tests by tag, and tags are
     case-sensitive.
  3. On github.com: New repository. Private. Do NOT add a README or a
     .gitignore: the repository must start empty.
  4. In a terminal, in your a8 folder (one command per line):
        git init
        git add .
        git commit -m "Assignment 8 suite and the A10 starter"
        git branch -M main
        git remote add origin https://github.com/YOUR-NAME/YOUR-REPO.git
        git push -u origin main
     The first push opens a browser window to sign in to GitHub.
  5. On GitHub, open the Actions tab. The run has started by itself. Open it,
     wait for the green tick, and read the summary: your smoke tests are there.
  6. From now on, after every change:
        git add .
        git commit -m "what you changed"
        git push


WHAT YOU BUILD
  One workflow file, three stages. The starter has the first one.

  1. SMOKE        when:  every push, to any branch; every pull request
                  runs:  the tests tagged smoke, on the version in release.txt
                  goal:  a result within about 3 minutes of the push

  2. REGRESSION   when:  every pull request into main, every push to main,
                         every night
                  needs: the smoke stage green first  (needs: smoke)
                  runs:  the whole suite except perf and server, first on v1,
                         then on the release (when release.txt is not v1),
                         both on the same runner
                  keeps: logs/, screenshots/ and visual/ (the picture
                         differences)

  3. NIGHTLY      when:  every night at a fixed time, and the Run workflow
                         button
                  runs:  the perf tests, five runs on v1, then five on the
                         release, all on ONE runner
                  (Lab 7 adds a second nightly stage: the server, with JMeter)

  Every stage:  a time limit (timeout-minutes), the result table on the run
  page (ci/test-summary.py), and its logs kept as an artifact even when it is
  red (if: always()).

  Why v1 first in the regression stage: your screenshot checks compare with a
  baseline made on v1. The baseline from your laptop does not fit the runner,
  which draws fonts differently. So the stage makes a fresh baseline on v1,
  then runs the release on the same runner: the Assignment 8 rule "baseline
  and later runs on the same computer", done by the pipeline.

  Why the timing tests run only at night: the runner is a shared computer
  with 2 processors, and its speed changes from run to run. A one-second limit
  can fail on one push and pass on the next. In the stage that guards every
  pull request that is a flaky test. At night there is time for five runs per
  version on one runner, and medians, as in Assignment 8.

  The night, in your own time zone (the schedule runs only on main):
        schedule:
          - cron: '17 2 * * *'
            timezone: 'Asia/Tashkent'
  GitHub may start it some minutes late; minute 0 of an hour is the busiest.


THE RELEASE PULL REQUEST  (Practice 13)
  1. git switch -c release-2.0
  2. Change release.txt to  v2 . Commit, push. A push run starts: smoke on v2.
  3. On GitHub: Pull requests > New pull request > base: main,
     compare: release-2.0 > Create pull request.
  4. The pull request run starts: smoke, then regression. Watch the checks on
     the pull request page.
  5. Do NOT merge. Read every red test: the run's summary, the step's log,
     the artifact (screenshots/, visual/). Classify each one, as in
     Assignment 8: real regression, outdated test, flaky test, environment
     problem; and one new class, a mistake in the pipeline itself.
  6. Compare with your Assignment 8 results on your laptop. The same red
     tests? Every difference needs a reason.
  7. Make the gate real, if your account allows it: Settings > Rules >
     Rulesets (or Settings > Branches), a rule for main that requires a pull
     request and requires the status check "Full regression suite" (the name
     of your regression job). Then GitHub itself refuses to merge a red pull
     request. On a private repository this needs GitHub Pro, which is free for
     students through GitHub Education. Without it, show the red check on the
     pull request, do not merge, and say so in the report.

  To run the nightly stages on the release branch: Actions > CI > Run workflow
  > choose the branch release-2.0. (The button appears only when the workflow
  file on main has  workflow_dispatch .)


KEEP THE EVIDENCE AS YOU GO
  - Screenshots, with the date visible: the first green run on main; the run
    list at the end; the release pull request with its checks; the summary of
    the red regression run; one nightly run.
  - The artifact (a zip) of every run your report mentions: download it from
    the run page within 14 days, before it is deleted.
  - One line in a notebook for every red run, at the time: which run, which
    test, why. You will count these lines in the report.


THE REPORT  (PDF, at most 5 pages, screenshots in an appendix)
  1. The pipeline. One table, one row per stage: when it runs, which tests on
     which versions, how many tests, the median time from push to result, what
     makes it red. Then: why each group of tests runs where it runs.
  2. The release pull request. Every red test with its class, next to your
     Assignment 8 result on the laptop. Anything that failed only in the
     pipeline: what was different on the runner, and what you changed (the
     test, the pipeline, or nothing, and why).
  3. Integration and testing frequency, over the whole time you worked on
     the pipeline (at least five days):
       integration   pushes, pull requests and merges into main, per day
       testing       how many times each stage ran, so how many times each
                     smoke, regression and timing test ran
       feedback      median minutes from a push to the smoke result, and to
                     the full result of a pull request
       red runs      how many, and why (the classes above); for every red
                     stretch on main or the release branch, how long until
                     green again
     Then one paragraph: what these numbers say about how your team works.
  4. Limits. What your pipeline does not check, and what you would add next.

  Where the numbers come from: the Actions tab (the Event, Status and Branch
  filters above the run list; every run shows when it started and how long it
  took), or GitHub CLI, if you like the command line:
      gh run list --limit 200 --json number,event,headBranch,conclusion,
                                     createdAt,updatedAt   (one line)


WHAT TO HAND IN  (one zip per group, every surname in the report)
  - the report (PDF), with the link to your repository
  - .github/workflows/, ci/ and release.txt from main
  - the artifacts (zips) of the runs the report mentions
  In the defence you open the repository on your own laptop.




