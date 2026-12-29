# Contributing

## Code of Conduct

All members of the project community must abide by the [Contributor Covenant, version 2.1](code-of-conduct.md).
Only by respecting each other we can develop a productive, collaborative community.
Instances of abusive, harassing, or otherwise unacceptable behavior may be reported by contacting a project maintainer.

## Engaging in Our Project

We use GitHub to manage reviews of pull requests.

* If you are a new contributor, see: [Steps to Contribute](#steps-to-contribute)

* Before implementing your change, create an issue that describes the problem you would like to solve or the code that should be enhanced. Please note that you are willing to work on that issue.

* The team will review the issue and decide whether it should be implemented as a pull request. In that case, they will assign the issue to you. If the team decides against picking up the issue, the team will post a comment with an explanation.

## Steps to Contribute

Should you wish to work on an issue, please claim it first by commenting on the GitHub issue that you want to work on. This is to prevent duplicated efforts from other contributors on the same issue.

If you have questions about one of the issues, please comment on them, and one of the maintainers will clarify.

## Contributing Code or Documentation

You are welcome to contribute code in order to fix a bug or to implement a new feature that is logged as an issue.

The following rule governs code contributions:

* Contributions must be licensed under the [Apache 2.0 License](https://github.com/SAP/easy-extension-framework/LICENSE)
* Due to legal reasons, contributors will be asked to accept a Developer Certificate of Origin (DCO) when they create the first pull request to this project. This happens in an automated fashion during the submission process. SAP uses [the standard DCO text of the Linux Foundation](https://developercertificate.org/).

## Running the tests

The tests need an SAP Commerce installation with the framework and a tenant `junit`, which is prepared once with `ant yunitinit`. Run them in `hybris/bin/platform` after `. ./setantenv.sh`:

| Command | Tests |
|---|---|
| `ant unittests -Dtestclasses.extensions=easycore,easytype,easyrest,easyrestocc,easybackoffice` | Unit tests in `testsrc` |
| `ant integrationtests -Dtestclasses.extensions=easycore,easytype,easyrest,easyrestocc,easybackoffice` | Integration tests in `testsrc` |
| `ant allwebtests -Dtestclasses.extensions=easytype,easyrest,easybackoffice` | Tests in `web/testsrc` and `backoffice/testsrc` |

* The tests of Easy REST services start a server with the tenant `junit` on the ports `embeddedserver.http.port` (8001) and `embeddedserver.ssl.port` (8002). To use other ports, set them in `local.properties`. With `easyrest.tests.embedded.server.enabled=false` no server is started, and these tests are skipped.
* Look at the number of tests, not only at `BUILD SUCCESSFUL`. If a server runs on the same machine, set another `os.rmiregistry.port`, or no test starts.
* The platform runs a test class only if it has a test outside of its `@Nested` classes.

## Contributing with AI-generated code

As artificial intelligence evolves, AI-generated code is becoming valuable for many software projects, including open-source initiatives. While we recognize the potential benefits of incorporating AI-generated content into our open-source projects there a certain requirements that need to be reflected and adhered to when making contributions.

Please see our [guideline for AI-generated code contributions to SAP Open Source Software Projects](contributing-using-generative-ai.md) for these requirements.

## Issues and Planning

* We use GitHub issues to track bugs and enhancement requests.

* Please provide as much context as possible when you open an issue. The information you provide must be comprehensive enough to reproduce that issue for the assignee.
