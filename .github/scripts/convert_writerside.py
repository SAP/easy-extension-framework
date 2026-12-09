#!/usr/bin/env python3
"""
Convert Writerside topic .md files to MkDocs-compatible markdown.

Transformations applied:
  - <code-block> without collapsible  → fenced code block
  - <code-block collapsible='true'>   → ??? example "title" admonition
  - <![CDATA[...]]>                   → strip wrappers, keep inner content
  - <img src="x" alt="y" width="w"/> → ![y](path/to/x){ width=w }
  - <img src="x" alt="y"/>           → ![y](path/to/x)
  - ![alt](bare.png)                  → ![alt](relative-path/bare.png)
  - <u>...</u> figure captions        → *...*
  - <u><strong>X</strong>|y</u>      → *X | y*  (normalised)
  - [](target.md) auto-title links    → explicit label
  - internal [text](page.md) links    → updated relative paths
  - <span style="color:red">&#9888;</span> → ⚠️
  - > **Tip:** / > **NOTE** etc.      → !!! tip / !!! note admonitions
"""

import os
import re
import shutil
import sys

# Always resolve relative to the repo root (cwd when called from CI or deploy script)
REPO = os.path.abspath(os.getcwd())
SRC_TOPICS = os.path.join(REPO, "writerside-docs/Writerside/topics")
SRC_IMAGES = os.path.join(REPO, "writerside-docs/Writerside/images")
DST_DOCS   = os.path.join(REPO, "docs")
DST_IMAGES = os.path.join(DST_DOCS, "assets/images")

# ──────────────────────────────────────────────────────────────────────────────
# MAPPING: source filename → destination path (relative to docs/)
# Files mapped to an index.md take the place of the parent section landing page.
# ──────────────────────────────────────────────────────────────────────────────
import xml.etree.ElementTree as ET
import glob


# ──────────────────────────────────────────────────────────────────────────────
# Auto-derive FILE_MAP from the Writerside .tree file
# ──────────────────────────────────────────────────────────────────────────────

# Maps section-root topic filenames to their docs/ subdirectory.
# When a toc-element is the first child of one of these, it becomes index.md
# of that subdirectory; deeper children nest further.
SECTION_ROOTS = {
    "getting-started.md":   "getting-started",
    "developer-guide.md":   "developer-guide",
    "ide-setup.md":         "developer-guide/ide-setup",
    "building-blocks.md":   "building-blocks",
    "easy-core.md":         "building-blocks/easy-core",
    "easy-repository.md":   "building-blocks/easy-core/easy-repository",
    "easy-extension.md":    "building-blocks/easy-core/easy-extension",
    "easy-installer.md":    "building-blocks/easy-core/easy-installer",
    "easy-events.md":       "building-blocks/easy-core/easy-events",
    "easy-rest.md":         "building-blocks/easy-rest",
    "easy-type.md":         "building-blocks/easy-type",
    "contributor-guide.md": "contributor-guide",
    "repository-provider.md": "contributor-guide/repository-provider",
}

# The start page always maps to index.md
START_PAGE_DST = "index.md"


def find_tree_file():
    """Find the Writerside .tree file."""
    pattern = os.path.join(REPO, "writerside-docs/Writerside/*.tree")
    matches = glob.glob(pattern)
    if not matches:
        raise FileNotFoundError(f"No .tree file found in writerside-docs/Writerside/")
    return matches[0]


def build_file_map():
    """
    Parse the Writerside .tree XML and derive a mapping:
        source_filename -> destination_path_relative_to_docs/

    Rules:
    - The start-page topic → index.md
    - Topics listed as section roots in SECTION_ROOTS → <dir>/index.md
    - Children of a section root → <dir>/<filename> (or <subdir>/index.md
      if they are themselves section roots)
    - Topics not in the tree (orphans) → placed at docs root, same filename
    """
    tree_file = find_tree_file()
    root = ET.parse(tree_file).getroot()

    start_page = root.get("start-page", "overview.md")
    file_map = {}

    def topic_to_dst(topic, parent_dir):
        """Return the destination path for a topic given its parent directory."""
        if topic == start_page and not parent_dir:
            return "index.md"
        if topic in SECTION_ROOTS:
            return f"{SECTION_ROOTS[topic]}/index.md"
        # Default: place in parent_dir with same filename
        return f"{parent_dir}/{topic}" if parent_dir else topic

    def walk(element, parent_dir):
        topic = element.get("topic")
        if not topic:
            return

        dst = topic_to_dst(topic, parent_dir)
        file_map[topic] = dst

        # Determine the directory for children
        if topic in SECTION_ROOTS:
            child_dir = SECTION_ROOTS[topic]
        elif topic == start_page:
            child_dir = ""
        else:
            child_dir = os.path.dirname(dst)

        for child in element:
            walk(child, child_dir)

    # Walk all top-level toc-elements
    for element in root:
        if element.tag == "toc-element":
            walk(element, "")

    # Map start page
    file_map[start_page] = START_PAGE_DST

    return file_map


# Build the map at import time (when the Writerside branch is checked out)
def get_file_map():
    """
    Try to build FILE_MAP from .tree; fall back to mapping every topic to
    its bare filename at docs root if the tree can't be parsed.
    """
    try:
        return build_file_map()
    except Exception as e:
        print(f"WARNING: Could not parse .tree file ({e}). Using flat mapping.")
        topics_dir = SRC_TOPICS
        return {
            f: f for f in os.listdir(topics_dir)
            if f.endswith(".md")
        }


# Populated lazily when first needed
_FILE_MAP = None

def get_src_to_dst():
    global _FILE_MAP
    if _FILE_MAP is None:
        _FILE_MAP = get_file_map()
    return _FILE_MAP


# SRC_TO_DST is resolved lazily via get_src_to_dst() to support both
# static (main branch) and dynamic (.tree-derived) mappings.

# ──────────────────────────────────────────────────────────────────────────────
# Empty auto-title links → explicit label lookup table
# ──────────────────────────────────────────────────────────────────────────────
AUTO_TITLE_LABELS = {
    "easy-gradle-plugin.md":                          "Easy Gradle Plugin",
    "easy-gradle-plugin.md#generate-an-easy-extension": "Easy Gradle Plugin – Generate an Easy Extension",
    "easy-item-types.md#example-definition-of-adding-attributes-to-an-existing-item-type-using-easy-item-type":
        "Easy Item Types – Adding Attributes to an Existing Item Type",
    "using-easy-installer-recipe.md":                 "Using Easy Installer Recipe",
    "setting-admin-password-with-a-recipe.md":        "Setting Admin Password with a Recipe",
    "easy-extension.md":                              "Easy Extension",
    "easy-repository.md":                             "Easy Repository",
    "easy-installation-wizard.md":                    "Easy Installation Wizard",
    "easy-type.md":                                   "Easy Type",
    "easy-backoffice.md":                             "Easy Backoffice",
    "intellij-idea-setup.md":                         "IntelliJ IDEA Setup",
    "securing-the-repository-configurations.md":      "Securing the Repository Configurations",
}

# ──────────────────────────────────────────────────────────────────────────────
# Helper: compute relative path from one docs/ file to another docs/ file
# ──────────────────────────────────────────────────────────────────────────────
def rel_path(from_dst: str, to_dst: str) -> str:
    """Both paths are relative to docs/. Returns the relative link path."""
    from_dir = os.path.dirname(from_dst)
    rel = os.path.relpath(to_dst, from_dir)
    return rel.replace("\\", "/")

def images_rel(from_dst: str, image_file: str) -> str:
    """Relative path from docs/<from_dst> to docs/assets/images/<image_file>."""
    img_dst = f"assets/images/{image_file}"
    return rel_path(from_dst, img_dst)

# ──────────────────────────────────────────────────────────────────────────────
# Transformation helpers
# ──────────────────────────────────────────────────────────────────────────────

def strip_cdata(text: str) -> str:
    """Remove <![CDATA[ and ]]> wrapper lines, keep inner content."""
    lines = text.split("\n")
    result = []
    for line in lines:
        stripped = line.strip()
        if stripped == "<![CDATA[":
            continue
        if stripped == "]]>":
            continue
        result.append(line)
    return "\n".join(result)

def convert_code_blocks(text: str) -> str:
    """Convert <code-block ...>...</code-block> to fenced blocks or admonitions."""

    # Pattern: capture the opening tag and everything up to the closing tag
    pattern = re.compile(
        r'<code-block([^>]*)>(.*?)</code-block>',
        re.DOTALL | re.IGNORECASE
    )

    def replace_block(m):
        attrs_str = m.group(1)
        content   = m.group(2)

        # Parse attributes
        lang_m         = re.search(r"""lang\s*=\s*['"]([^'"]+)['"]""", attrs_str)
        collapsible_m  = re.search(r"""collapsible\s*=\s*['"]([^'"]+)['"]""", attrs_str)
        title_m        = re.search(r"""collapsed-title\s*=\s*['"]([^'"]+)['"]""", attrs_str)

        lang        = lang_m.group(1) if lang_m else ""
        collapsible = (collapsible_m.group(1).lower() == "true") if collapsible_m else False
        title       = title_m.group(1) if title_m else ""

        # Strip CDATA wrappers from content
        content = strip_cdata(content)

        # Normalise lang: 'generic' → ''
        if lang.lower() == "generic":
            lang = ""

        # Dedent: remove common leading whitespace (up to 4 spaces from CDATA indentation)
        content_lines = content.split("\n")
        # Drop leading/trailing blank lines
        while content_lines and not content_lines[0].strip():
            content_lines.pop(0)
        while content_lines and not content_lines[-1].strip():
            content_lines.pop()

        # Remove consistent leading 4-space indent if present
        if all(l.startswith("    ") or not l.strip() for l in content_lines):
            content_lines = [l[4:] if l.startswith("    ") else l for l in content_lines]

        inner = "\n".join(content_lines)

        if collapsible and title:
            # Collapsible → ??? example admonition with indented fenced block
            fence_lang = lang if lang else ""
            indented_inner = "\n".join("    " + l for l in inner.split("\n"))
            return f'??? example "{title}"\n    ```{fence_lang}\n{indented_inner}\n    ```'
        else:
            fence_lang = lang if lang else ""
            return f"```{fence_lang}\n{inner}\n```"

    return pattern.sub(replace_block, text)


def convert_img_tags(text: str, from_dst: str) -> str:
    """Convert HTML <img> tags to Markdown image syntax."""

    pattern = re.compile(r'<img\s([^>]+?)/?>', re.IGNORECASE | re.DOTALL)

    def replace_img(m):
        attrs = m.group(1)
        src_m   = re.search(r"""src\s*=\s*['"]([^'"]+)['"]""", attrs)
        alt_m   = re.search(r"""alt\s*=\s*['"]([^'"]+)['"]""", attrs)
        width_m = re.search(r"""width\s*=\s*['"]?(\d+)['"]?""", attrs)

        if not src_m:
            return m.group(0)  # leave unchanged if no src

        src = src_m.group(1)
        # Strip leading ./
        src = src.lstrip("./")
        # Bare filename — resolve to assets/images/
        bare = os.path.basename(src)
        img_path = images_rel(from_dst, bare)

        alt = alt_m.group(1) if alt_m else ""
        if width_m:
            return f"![{alt}]({img_path}){{ width={width_m.group(1)} }}"
        else:
            return f"![{alt}]({img_path})"

    return pattern.sub(replace_img, text)


def convert_md_images(text: str, from_dst: str) -> str:
    """Update bare-filename image paths in standard ![alt](file) syntax."""

    pattern = re.compile(r'!\[([^\]]*)\]\(([^)]+)\)')

    def replace_md_img(m):
        alt  = m.group(1)
        path = m.group(2)
        # Only rewrite if it looks like a bare image filename (no /, no http)
        if path.startswith("http") or path.startswith("/"):
            return m.group(0)
        # Already has a directory component — leave it (it was already converted)
        if "/" in path and not path.startswith("./"):
            return m.group(0)
        bare = os.path.basename(path)
        img_path = images_rel(from_dst, bare)
        return f"![{alt}]({img_path})"

    return pattern.sub(replace_md_img, text)


def convert_u_captions(text: str) -> str:
    """Convert <u>...</u> figure/table captions to italic Markdown."""

    def clean_inner(s: str) -> str:
        # Remove <strong> and </strong>
        s = re.sub(r'</?strong>', '', s)
        # Remove <u> and </u> (nested — shouldn't happen but safe)
        s = re.sub(r'</?u>', '', s)
        return s.strip()

    pattern = re.compile(r'<u>(.*?)</u>', re.DOTALL | re.IGNORECASE)

    def replace_u(m):
        inner = clean_inner(m.group(1))
        return f"*{inner}*"

    return pattern.sub(replace_u, text)


def convert_span_warning(text: str) -> str:
    """Replace <span style="color:red">&#9888;</span> with ⚠️."""
    return re.sub(
        r'<span\s+style=[\'"]color\s*:\s*red[\'"]>&#9888;</span>',
        '⚠️',
        text, flags=re.IGNORECASE
    )


def convert_auto_title_links(text: str, from_dst: str) -> str:
    """Replace [](target.md) empty-label links with explicit text."""

    pattern = re.compile(r'\[\]\(([^)]+)\)')

    def replace_empty(m):
        target = m.group(1)
        # Look up label
        label = AUTO_TITLE_LABELS.get(target)
        if not label:
            # Try just the filename part (strip anchor)
            base = target.split("#")[0]
            label = AUTO_TITLE_LABELS.get(base, base.replace("-", " ").replace(".md", "").title())
        # Rewrite target path
        new_target = rewrite_internal_link(target, from_dst)
        return f"[{label}]({new_target})"

    return pattern.sub(replace_empty, text)


def rewrite_internal_link(target: str, from_dst: str) -> str:
    """Rewrite a bare filename link to a relative path in the new docs/ structure."""
    if target.startswith("http") or target.startswith("/"):
        return target  # external — leave alone

    anchor = ""
    base   = target
    if "#" in target:
        base, anchor = target.split("#", 1)
        anchor = "#" + anchor

    # Is it a known mapped file?
    dst = get_src_to_dst().get(base)
    if dst is None:
        return target  # unknown file — leave as-is

    rel = rel_path(from_dst, dst)
    return rel + anchor


def convert_internal_links(text: str, from_dst: str) -> str:
    """Rewrite [text](page.md) internal cross-links to relative paths."""

    # Match markdown links that are not images (no leading !)
    pattern = re.compile(r'(?<!!)\[([^\]]*)\]\(([^)]+)\)')

    def replace_link(m):
        label  = m.group(1)
        target = m.group(2)

        if target.startswith("http") or target.startswith("/") or target.startswith("#"):
            return m.group(0)  # external or same-page anchor — leave alone

        # Only rewrite .md links
        base = target.split("#")[0]
        if not base.endswith(".md"):
            return m.group(0)

        new_target = rewrite_internal_link(target, from_dst)
        return f"[{label}]({new_target})"

    return pattern.sub(replace_link, text)


def convert_blockquote_admonitions(text: str) -> str:
    """Convert labelled blockquotes to MkDocs admonitions where the label is clear."""

    # Match a blockquote block (one or more consecutive > lines)
    pattern = re.compile(r'^((?:>[ \t]?.*\n?)+)', re.MULTILINE)

    admonition_map = {
        r'\*\*tip\*\*\s*:?':      "tip",
        r'\*\*note\b.*?\*\*\s*-?': "note",
        r'\*\*note\b.*?\*\*\s*:?': "note",
        r'note\s*:':               "note",
        r'\*\*important\b.*?\*\*': "warning",
        r'\*\*warning\b.*?\*\*':   "warning",
        r'__important notes__':    "warning",
    }

    def replace_blockquote(m):
        block = m.group(1)
        # Strip > prefixes to get plain content
        lines = block.rstrip("\n").split("\n")
        content_lines = []
        for line in lines:
            stripped = re.sub(r'^>\s?', '', line)
            content_lines.append(stripped)
        content = "\n".join(content_lines)

        # Check if first line matches an admonition keyword
        first = content_lines[0].strip().lower()
        matched_kind = None
        matched_prefix_len = 0
        for pattern_str, kind in admonition_map.items():
            pat = re.compile(r'^' + pattern_str, re.IGNORECASE)
            hit = pat.match(first)
            if hit:
                matched_kind = kind
                matched_prefix_len = hit.end()
                break

        if matched_kind:
            # Remainder after the keyword label
            rest_first = content_lines[0][matched_prefix_len:].strip()
            rest_lines = ([rest_first] if rest_first else []) + content_lines[1:]
            indented = "\n".join("    " + l for l in rest_lines)
            return f"!!! {matched_kind}\n{indented}\n"
        else:
            return block  # leave unchanged

    return pattern.sub(replace_blockquote, text)


# ──────────────────────────────────────────────────────────────────────────────
# Main conversion pipeline
# ──────────────────────────────────────────────────────────────────────────────

def convert_file(src_path: str, dst_rel: str) -> str:
    with open(src_path, encoding="utf-8") as f:
        text = f.read()

    text = convert_code_blocks(text)
    text = convert_u_captions(text)
    text = convert_span_warning(text)
    text = convert_img_tags(text, dst_rel)
    text = convert_md_images(text, dst_rel)
    text = convert_auto_title_links(text, dst_rel)
    text = convert_internal_links(text, dst_rel)
    text = convert_blockquote_admonitions(text)

    return text


def main():
    # 1. Copy images
    os.makedirs(DST_IMAGES, exist_ok=True)
    img_count = 0
    missing_images = []
    for fname in os.listdir(SRC_IMAGES):
        shutil.copy2(os.path.join(SRC_IMAGES, fname), os.path.join(DST_IMAGES, fname))
        img_count += 1

    # Check for hac_easy_tabs.png (referenced in installing-an-easy-extension.md)
    if not os.path.exists(os.path.join(DST_IMAGES, "hac_easy_tabs.png")):
        missing_images.append("hac_easy_tabs.png")

    print(f"Copied {img_count} images to docs/assets/images/")
    if missing_images:
        print(f"WARNING: Missing images not found in source: {missing_images}")

    # 2. Convert and write topic files
    converted = 0
    errors = []
    all_src = set(os.listdir(SRC_TOPICS))

    src_to_dst = get_src_to_dst()
    for src_name, dst_rel in src_to_dst.items():
        src_path = os.path.join(SRC_TOPICS, src_name)
        dst_path = os.path.join(DST_DOCS, dst_rel)

        if not os.path.exists(src_path):
            errors.append(f"Source not found: {src_name}")
            continue

        os.makedirs(os.path.dirname(dst_path), exist_ok=True)

        try:
            content = convert_file(src_path, dst_rel)
            with open(dst_path, "w", encoding="utf-8") as f:
                f.write(content)
            converted += 1
        except Exception as e:
            errors.append(f"Error converting {src_name}: {e}")

    print(f"Converted {converted} topic files.")

    # Report any source files not in our map
    mapped_srcs = set(src_to_dst.keys())
    unmapped = all_src - mapped_srcs
    if unmapped:
        print(f"INFO: Source files not mapped (skipped): {sorted(unmapped)}")

    if errors:
        print("\nERRORS:")
        for e in errors:
            print(f"  {e}")
        sys.exit(1)
    else:
        print("Done.")


if __name__ == "__main__":
    main()
