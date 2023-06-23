---
title: Contributing to Easy Extension Framework
---

Thank you for your interest in the Easy Extension Framework! We welcome contributions in all forms.

Here are some of the ways you can contribute to Easy Extension Framework:

>**Note:** This is a living document. Like the Easy Extension Framework code, this document will be improved over time with the help of our community. We welcome your feedback to improve the docuemntation!.

***

**Table of Contents**

- This will become a table of contents (this text will be scrapped).
{:toc}

***

## Helping Others
An easy way to start is by helping others who may have questions or need support. Look for such requests at [SAP Community](https://answers.sap.com) or the [GitHub Issue](https://github.com/SAP/easy-extension-framework/issues?q=is%3Aopen+is%3Aissue+label%3A%22help+wanted%22%2Cquestion) with label `help wanted` or `question`.

## Reporting Issues
We welcome your efforts to report the bugs! We are using [GitHub issue tracking](https://github.com/SAP/easy-extension-framework/issues) for tracking enhancements, suggestions, security issues, and bugs.

### Determining if an Issue Should be Created
Analyzing reports is a bit of work, so please ask yourself these questions before creating an issue:

- Does the bug really applicable to Easy Extension Framework?

    There may be reasons the problem is occurring that have nothing to do with the Easy Extension Framework code. Consider the following:

    - The problem may be caused by code that is not part of Easy Extension Framework.
    - The problem may be caused by the code in your Easy Extension.
    - The problem may be caused by incorrect Configurations of your `Easy Extension` or `Easy Repository`.
    - The behavior may be different from what you expect, but may be working as designed. Or the feature may need improvement. In this case, it would be an enhancement request. Please add `enhancement` label to your issue in such case while creating the ticket.
    - Perhaps you are unable to get Easy Extension Framework to work properly with your custom SAP Commerce Cloud.
- Is the problem consistently reproducible using repeatable steps?
- Has this issue already been reported?
    - Please search the issue tracker for a similar issue before reporting the issue as a new issue.

If the bug does indeed apply to Easy Extension Framework code, please create an issue.

### Providing the Detailed Information for the Issue
- Summarize the issue well. The following are some guidelines:

    - Precisely state what you expected as compared to the actual behavior you’re seeing.
    - Include only those details that apply to the issue.
    - Be concise, but include details important for helping us in understanding the problem and finding the root cause.
    - State the version you are testing, which browser you are using, and on which device.
    - If possible, include the last version where the bug was not present.
    - If the bug is more visual, please attach a screenshot and mark up the problem.
    - Generally, provide as much detail as necessary, but balance our need for information with how obvious the problem is.

- Provide detailed, step-by-step instructions for reproducing the issue with an example, including, if possible any exception trace, warning, screenshot or error snapshot, please attach
- Use out [issue templates](https://github.com/SAP/easy-extension-framework/issues/new/choose)
    >**Note:** Please do not include more than one bug per issue created. This helps us to analyze bugs more easily.
- Please report issues in English.

## How do we Process Issues?
New issues are reviewed regularly for validity and prioritization. Confirmed issues are given the “Approved” label, and the rest are either sent back to the reporter with a request for more details, or closed with an explanation.

Validated issues are then moved into one of these buckets:

- Priority issues will be assigned to one of our developers
- Issues that are less urgent will be left open as “contribution welcome”
- Certain issues may be moved to our internal issue tracking system if we don’t think they belong to Easy Extension Framework.

Issues are closed when the fix is merged to develop. The release that contains the fix will be noted in the comments and the release changelog.

## How do we Use Labels / Projects fields?
We use labels and project fields to categorize issues and set issue status. We also use prefixes to help categorize some of our labels and Project fields, such as the following:
- Labels
    - The `wontfix` prefix indicates the reason for closing an issue, when no changes were done (for example, `wontfix/duplicate`, `wontfix/invalid`).
    - The `documentation` prefix allows us to group together issues that belong to documentation.
- Project Field - **Status**
    - `New` status to indicate that the issue has been accepted to be reviewed but not yet analyzed.
    - `Backlog` status to indicate that the issue has been reviewed and added in the backlog toplan further.
    - `Ready` status to indicate that the issue has been assigned to work upon by someone.
    - `In Progress` status to indicate that the issue is currently being worked upon by someone.
    - `In Review` status to indicate that the changes related to the issue are under review by a peer community member.
    - `Done` status to indicate that the issue is merged to the applicable repositoty branch.
-  Project Field - **Priority**
    - `Urgent` indicates that the issue to be actioned immediately for an urgent patch. For example: security vulnerabilities.
    - `High` indicates that the issue to be actioned for upcoming minor release.
    - `Medium` indicates that the should be planned for upcoming major release.
    - `Low` indicates that the issue can be planned later in the future release.
- Project Field - **Size**
    - `X-Large` indicates an issue with extremely code complexity.
    - `Large` indicates an issue with high code complexity.
    - `Medium` indicates an issue with medium code complexity.
    - `Small` indicates an issue with small code change.
    - `Tiny` indicates an issue with a configuration change.
- Project Field - **Module**
    - `Easy Core` indicates that the issue is related to the core features of Easy Extension Framework.
    - `Easy Type` indicates that the issue is related to type system modification via an Easy Extension.
    - `Easy REST` indicates that the issue is relates to the configuration of an Easy REST service in an Easy Extension.
    - `Easy Backoffice` indicates that the issue is relates to the backoffice configuration done via Easy Extensions.
    - `Developer Experience` indicates that the issue is related to the problems while developing Easy Extensions.
    - `New Module` indicates that the issue request to introduce a new module in the framework.
    - `Release & Versioning` indicates that the issue is related to the release and version management for Easy Extension Framework.

You can view all of the labels we use, including the label descriptions, on our [GitHub labels page](https://github.com/SAP/easy-extension-framework/labels).

>**Note:** labels can only be changed by maintainers.

## Issue Reporting Disclaimer
Feedback, especially bug reports, are always welcome. However, our capacity as a team is limited – we cannot answer specific project or consultation requests, nor can we invest time in fleshing out what might be a bug. Because of this, we reserve the right to close or not process issue reports that do not contain enough information. We also do not guarantee that every well-documented issue will be fixed.

That being said, we will try our very best to ensure the Easy Extension Framework codebase is of high quality.

## Analyzing Issues
You don’t have to be a SAP Commerce Cloud Technical Consultant to help us determine the specifics of a bug. Any help here is welcome!

To view a list of [Open Issues](https://github.com/SAP/easy-extension-framework/issues) that require analysis, see the list of open issues.

## Contributing Code
We welcome contributions to the Easy Extension Framework codebase. Before you start your first contribution, here are some things you should know:

1. You must be aware of the Apache License (which describes contributions), and you must agree to the [Contributors License Agreement](https://github.com/SAP/easy-extension-framework/blob/main/LICENSE). This is common practice for most open source projects.

    >**Note:** You do not need to sign the CLA until you submit your first pull request. If you have not signed the CLA before, a link to the CLA assistant is provided on the PR status page.

    - To make this process as simple as possible, we use the [CLA assistant](https://cla-assistant.io/) for individual contributions. CLA assistant is an open source tool that integrates with GitHub very well and enables a one-click-experience for accepting the CLA.
    - For company contributors, special rules apply. See the respective section below for details.
2. Contributions must be compliant with the project code style, quality, and standards. We also follow them :-)

    The [Contribution Content Guidelines]() section below gives more details on the coding guidelines.

3. Not all contributions will be accepted.

    - The code you are submitting must fit the overall vision and direction of Easy Extension Framework and really improve it. Bug fixes are simple cases, for example, but new features may work better as third-party extensions.
    - Major feature implementations should be discussed with the product owner [Yannick Robin](https://github.com/YannickRobin).

## Contributor License Agreement
When you contribute anything to Easy Extension Framework (code, documentation, analysis, anything), be aware that your contribution is covered by the same [Apache 2.0 License](http://www.apache.org/licenses/LICENSE-2.0) that is applied to Easy Extension Framework itself. In particular, you must agree to the [Individual Contributor License Agreement](https://gist.github.com/CLAassistant/bd1ea8ec8aa0357414e8).

This applies to all contributors, including those contributing on behalf of a company. If you agree to its content, click on the link posted by the CLA assistant as a comment to the pull request. Click it to check the CLA, then accept it on the following screen if you agree to it. CLA assistant will save this decision for upcoming contributions and will notify you if there is any changes to the CLA in the meantime.

### Company Contributors
If employees of a company contribute code, in addition to the individual agreement above, there needs to be one company agreement submitted. This is mainly for the protection of the contributing employees.

A company representative authorized to do so must fill out the following [Corporate Contributor License Agreement form]({{site.baseurl}}/assets/agreements/SAP-Corporate-Contributor-License-Agreement.pdf). The form contains a list of employees who are authorized to contribute on behalf of your company. When this list changes, please let us know.

Submit the form to us through one of the following methods:
- Email to [opensource@sap.com](mailto:opensource@sap.com)
- Fax to +49 6227 78-45813
- By post to:

    Industry Standards & Open Source Team Dietmar-Hopp-Allee 16 69190 Walldorf, Germany

## Contribution Content Guidelines
A contribution will be considered for inclusion in Easy Extension Framework if it meets the following criteria:

- The contribution fits the overall vision and direction of Easy Extension Framework
- The contribution truly improves the framework
- The contribution follows the applicable guidelines and standards.
The `guidelines and standards` requirement could fill entire books and still lack a 100% clear definition, but rest assured that you will receive feedback if something is not right. That being said, please consult the [Contributor’s Guide]({{site.baseurl}}/contributors-guide/).

## Contribution Process
1. Make sure the change would be welcome, as described above.

2. Create a fork of the Easy Extension Framework [repository](https://github.com/SAP/easy-extension-framework) from the `main` branch.

3. Build and run the development workspace. For more information see, see [Contributor Setup]({{site.baseurl}}/contributor-setup/).

4. Work on the change in your fork (create a feature branch from `main` branch).

5. Commit and push your changes using the [squash and merge](https://docs.github.com/en/pull-requests/collaborating-with-pull-requests/incorporating-changes-from-a-pull-request/about-pull-request-merges#squash-and-merge-your-commits) feature in GitHub.

    That you should also use the squash and merge feature when additional changes are required after code review.

6. In the commit message, please follow the conventions described in Committing [Code to Easy Extension Framework]({{site.baseurl}}/commit-guidelines/).
    
    By following the guidelines, your work will be accurately captured in the release changelog.

7. If your change fixes an issue reported in GitHub, add the following line to the commit message:

    `Fixes https://github.com/SAP/easy-extension-framework/issues/(issueNumber)`

    **Do not add** a colon after `Fixes`, as this prevents automatic closing.
    When your pull request number is known (for example, because you enhanced a pull request after a code review), you can also add the following line:

    `Closes https://github.com/SAP/easy-extension-framework/pull/(pullRequestNumber)`

8. Create a pull request so that we can review your change.
9. Follow the link posted by the CLA assistant to your pull request and accept it, as described above.
10. Wait for our code review and approval, possibly enhancing your change on request.

    >**Note:** This may take time, depending on the required effort for reviewing, testing, and clarification. Easy Extension Framework developers are also working their regular duties.
11. After the change has been approved, we will inform you in a comment.

12. Due to internal SAP processes, your pull request cannot be merged directly into the branch. It will be merged internally, and will also immediately appear in the public repository.
13. We will close the pull request. At that point, you can delete your branch.

We look forward to hearing from you!