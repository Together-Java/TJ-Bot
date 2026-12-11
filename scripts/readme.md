# Local Git hooks

This repository installs a pre-commit hook for formatting and linting checks and
a pre-push hook that protects reviewed pull requests.

## Pre-commit hook: check your changes

Before each commit, this hook formats the staged Java changes with Spotless and
runs SonarLint. Formatting fixes are staged automatically; if either check fails,
the commit is stopped. Your unstaged changes are kept separate.

To skip the checks for one commit:

```bash
git commit --no-verify
```

## Pre-push hook: protect reviewed PRs

Rebasing, amending or squashing and then force pushing rewrites history, which
detaches review comments on an open PR. This hook blocks that push.

### How it works

On `git push`, for each ref:

1. Skip tags, branch deletions and new branches.
2. Skip **fast-forward** pushes (remote tip is an ancestor of your commit), so
   normal pushes never hit the API.
3. For **non-fast-forward** pushes, ask GitHub if the branch has an open PR with
   at least one review:
   ```sh
   gh pr list --repo Together-Java/TJ-Bot --head "<branch>" --state open \
     --json reviews --jq '[.[] | select(.reviews | length > 0)] | length'
   ```
4. Block if the count is above `0`, otherwise allow.

If `gh` is missing or the query fails, it **fails open** and logs why.

### Bypass

```bash
git push --force-with-lease --no-verify
```

### Good practice instead

Add `git commit --fixup` commits, merge the base branch instead of rebasing,
and squash at merge time.

### Notes

- `--force-with-lease` doesn't know about reviews, so it doesn't replace this hook.
- `--head` matches by branch name only, so same-named branches from other forks
  can cause a false block.
- It can't tell a harmless force push from a destructive one, so it errs on the
  side of blocking.

## Install the hooks

The hooks are installed as part of the build. To install them manually:

```bash
./gradlew installLocalGitHook
```

Requires an authenticated [`gh`](https://cli.github.com/) and LF line endings.