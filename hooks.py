import os


def on_config(config):
    # Strip the subpath from site_url during local development so that
    # Material's '../versions.json' fetch resolves correctly with mkdocs serve.
    if os.environ.get("MKDOCS_LOCAL") == "1":
        config.site_url = "http://127.0.0.1:8001/"
    return config
