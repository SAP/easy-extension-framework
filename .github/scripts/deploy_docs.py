#!/usr/bin/env python3
"""
Deploy all configured documentation versions using mike.

For every branch:
  - mkdocs.yml, hooks.py, overrides/, and CSS/JS assets are always sourced
    from main (via git show/archive) so the build config is consistent.

For Writerside branches (have writerside-docs/ but no docs/):
  - The Writerside-to-MkDocs conversion script is run before deploying.

Usage (called from GitHub Actions):
    python .github/scripts/deploy_docs.py
"""

import os
import shutil
import subprocess
import sys

import yaml


MAIN_BRANCH = "main"


def run(cmd, **kwargs):
    print(f"$ {' '.join(str(c) for c in cmd)}")
    return subprocess.run(cmd, check=True, **kwargs)


def extract_from_main(asset, dest):
    """
    Extract a single file or directory from main branch into dest path.
    Returns True on success, False if the asset doesn't exist in main.
    """
    try:
        # Try as a file first
        os.makedirs(os.path.dirname(dest) or ".", exist_ok=True)
        with open(dest, "wb") as f:
            subprocess.run(
                ["git", "show", f"{MAIN_BRANCH}:{asset}"],
                stdout=f, check=True, stderr=subprocess.DEVNULL
            )
        return True
    except subprocess.CalledProcessError:
        pass

    try:
        # Try as a directory via git archive
        if os.path.isdir(dest):
            shutil.rmtree(dest)
        elif os.path.isfile(dest):
            os.remove(dest)
        os.makedirs(dest, exist_ok=True)
        archive = subprocess.run(
            ["git", "archive", f"{MAIN_BRANCH}:{asset}"],
            capture_output=True, check=True
        )
        subprocess.run(["tar", "-x", "-C", dest], input=archive.stdout, check=True)
        return True
    except subprocess.CalledProcessError:
        return False


def restore_build_assets():
    """
    Always pull the canonical build config from main so every branch
    builds with the same mkdocs.yml, overrides/, hooks.py, and assets.
    """
    assets = {
        "mkdocs.yml":          "mkdocs.yml",
        "hooks.py":            "hooks.py",
        "docs/assets/css":     "docs/assets/css",
        "docs/assets/js":      "docs/assets/js",
        "docs/versions.json":  "docs/versions.json",
    }
    for src, dst in assets.items():
        # Remove stale copy first (handle both file and dir)
        if os.path.isfile(dst):
            os.remove(dst)
        elif os.path.isdir(dst):
            shutil.rmtree(dst)
        ok = extract_from_main(src, dst)
        if ok:
            print(f"  ✓ Restored {dst} from main")
        else:
            print(f"  - {src} not found in main, skipping")


def cleanup_build_assets():
    """Remove files that were injected from main."""
    for path in ["mkdocs.yml", "hooks.py", "overrides", "docs"]:
        if os.path.isfile(path):
            os.remove(path)
        elif os.path.isdir(path):
            shutil.rmtree(path)


def is_writerside_branch():
    """True if the current checkout has writerside-docs/ but no docs/."""
    return os.path.isdir("writerside-docs") and not os.path.isdir("docs")


def convert_writerside():
    """Run the Writerside-to-MkDocs conversion script."""
    run([sys.executable, ".github/scripts/convert_writerside.py"])


def main():
    # Read version config always from main
    config_raw = subprocess.run(
        ["git", "show", f"{MAIN_BRANCH}:.docs-versions.yml"],
        capture_output=True, text=True, check=True
    ).stdout
    config = yaml.safe_load(config_raw)

    versions = config.get("versions", [])
    if not versions:
        print("No versions configured in .docs-versions.yml")
        sys.exit(1)

    default_alias = None

    for entry in versions:
        branch  = entry["branch"]
        version = entry["version"]
        title   = entry.get("title", version)
        aliases = entry.get("aliases", [])

        print(f"\n{'='*60}")
        print(f"Deploying {version} (branch: {branch})")
        print(f"{'='*60}")

        run(["git", "checkout", branch])

        # Always restore canonical build config from main
        print("  → Restoring build assets from main...")
        restore_build_assets()

        if is_writerside_branch():
            print("  → Writerside branch detected, running conversion...")
            convert_writerside()

        deploy_cmd = ["mike", "deploy", "--push", "--update-aliases", version] + aliases
        run(deploy_cmd)
        run(["mike", "retitle", "--push", version, title])

        # Clean up injected files so git status is clean for next checkout
        cleanup_build_assets()

        if "latest" in aliases:
            default_alias = "latest"

    if default_alias:
        print(f"\n=== Setting default to '{default_alias}' ===")
        try:
            run(["mike", "set-default", "--push", default_alias])
        except subprocess.CalledProcessError:
            # set-default can fail if the alias doesn't exist yet on gh-pages.
            # This is non-fatal — the site will still work, just without a redirect
            # from the root to the latest version.
            print(f"WARNING: mike set-default failed. The '{default_alias}' alias "
                  "may not have been pushed yet. Re-run the workflow to retry.")


if __name__ == "__main__":
    main()
