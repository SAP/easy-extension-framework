#!/usr/bin/env python3
"""
Deploy all configured documentation versions using mike.

For branches that have writerside-docs/ but no docs/ (old Writerside branches),
the script automatically:
  1. Copies mkdocs.yml, requirements.txt, hooks.py, and overrides/ from main
  2. Runs the Writerside-to-MkDocs conversion script
  3. Deploys with mike
  4. Cleans up the temporary files

Usage (called from GitHub Actions):
    python .github/scripts/deploy_docs.py
"""

import os
import shutil
import subprocess
import sys
import tempfile

import yaml


MAIN_BRANCH = "main"

# Files/dirs to copy from main into a Writerside branch before building
MKDOCS_ASSETS = [
    "mkdocs.yml",
    "requirements.txt",
    "hooks.py",
    "overrides",
    ".github/scripts/convert_writerside.py",
]


def run(cmd, **kwargs):
    print(f"$ {' '.join(str(c) for c in cmd)}")
    return subprocess.run(cmd, check=True, **kwargs)


def is_writerside_branch():
    """True if the current checkout has writerside-docs/ but no docs/."""
    return (
        os.path.isdir("writerside-docs")
        and not os.path.isdir("docs")
    )


def stash_from_main(tmpdir):
    """
    Copy MkDocs assets from main branch into tmpdir, then back into the
    working tree so the build can use them.
    """
    # Fetch the files from main without switching branch
    for asset in MKDOCS_ASSETS:
        dest = os.path.join(tmpdir, asset)
        os.makedirs(os.path.dirname(dest) if os.path.dirname(dest) else tmpdir, exist_ok=True)
        try:
            run(["git", "show", f"{MAIN_BRANCH}:{asset}"],
                stdout=open(dest, "wb"))
        except subprocess.CalledProcessError:
            # Directory — use git archive to extract it
            os.makedirs(dest, exist_ok=True)
            run(["git", "archive", f"{MAIN_BRANCH}:{asset}"],
                stdout=subprocess.PIPE)
            archive = subprocess.run(
                ["git", "archive", f"{MAIN_BRANCH}:{asset}"],
                capture_output=True, check=True
            )
            tar = subprocess.run(
                ["tar", "-x", "-C", dest],
                input=archive.stdout, check=True
            )

    # Copy into working tree
    for asset in MKDOCS_ASSETS:
        src = os.path.join(tmpdir, asset)
        if os.path.isfile(src):
            os.makedirs(os.path.dirname(asset) if os.path.dirname(asset) else ".", exist_ok=True)
            shutil.copy2(src, asset)
        elif os.path.isdir(src):
            if os.path.exists(asset):
                shutil.rmtree(asset)
            shutil.copytree(src, asset)


def cleanup_mkdocs_assets():
    """Remove temporarily copied files from the working tree."""
    for asset in MKDOCS_ASSETS:
        if os.path.isfile(asset):
            os.remove(asset)
        elif os.path.isdir(asset):
            shutil.rmtree(asset)
    # Also remove generated docs/ from conversion
    if os.path.isdir("docs"):
        shutil.rmtree("docs")


def convert_writerside():
    """Run the Writerside-to-MkDocs conversion script."""
    run([sys.executable, ".github/scripts/convert_writerside.py"])


def main():
    # Read version config from main branch (we may be on a different branch)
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

        converted = False
        if is_writerside_branch():
            print(f"  → Writerside branch detected, running conversion...")
            with tempfile.TemporaryDirectory() as tmpdir:
                stash_from_main(tmpdir)
            convert_writerside()
            converted = True

        # Build and deploy with mike
        deploy_cmd = ["mike", "deploy", "--push", "--update-aliases", version] + aliases
        run(deploy_cmd)

        run(["mike", "retitle", "--push", version, title])

        if converted:
            cleanup_mkdocs_assets()

        if "latest" in aliases:
            default_alias = "latest"

    if default_alias:
        print(f"\n=== Setting default to '{default_alias}' ===")
        run(["mike", "set-default", "--push", default_alias])


if __name__ == "__main__":
    main()
