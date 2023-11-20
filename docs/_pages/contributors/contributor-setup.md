---
title: Contributor Setup
---

This page provides the setup instructions for a contributor.

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

>Note: This is a living document. Like the Easy Extension Framework code, this document will be improved over time with the help of our community. We welcome your feedback to improve the documentation!.

## Local Setup for Document Contribution
Easy Extension Framework documention is converted with [Jekyll](https://jekyllrb.com) into HTML pages. The easiest way to contribute documentation in your local would be using the [Dockerized version of Jekyll](https://hub.docker.com/r/jekyll/jekyll/).

1. Create a Gemfile inside `docs` folder with following content

    ```rb
    source 'https://rubygems.org'
    gem 'webrick', '~> 1.3', '>= 1.3.1'
    gem 'github-pages', '~> 228'
    ```

    These libraries are required to run a live server and make sure that the generated content can be deployed to GitHub Pages. If you have any issues with the github-pages library please check and use the version mentioned in Github Pages [documentation](https://pages.github.com/versions/).

2. Run following docker command inside `docs` folder

    ```sh
    docker run --rm --volume="$PWD:/srv/jekyll:Z" --publish 4000:4000 jekyll/jekyll sh -c "bundle update && jekyll serve"
    ```

3. Dockerized Jekyll container will download required libraries automatically and start a live server, which will capture any file changes and publish them automatically. You can access the live server using:

    [http://localhost:4000/easy-extension-framework/](http://localhost:4000/easy-extension-framework/)