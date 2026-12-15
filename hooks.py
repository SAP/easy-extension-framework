import os
import shutil


def on_config(config):
    # Strip the subpath from site_url during local development so that
    # Material's '../versions.json' fetch resolves correctly with mkdocs serve.
    if os.environ.get("MKDOCS_LOCAL") == "1":
        config.site_url = "http://127.0.0.1:8001/"
    return config


def on_post_build(config):
    # Copy versions.json to site root so it is served at /versions.json.
    src = os.path.join(config["docs_dir"], "versions.json")
    if os.path.exists(src):
        shutil.copy2(src, os.path.join(os.path.abspath(config["site_dir"]), "versions.json"))
