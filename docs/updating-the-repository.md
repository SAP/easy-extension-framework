# Updating the Repository

The **Update Repository** action retrieves the latest repository content and refreshes the Easy extension metadata stored in SAP Commerce Cloud. Run it before installing or updating an extension so HAC displays the versions, revisions, configuration schemas, and availability from the latest repository state.

## Repository Update Process

An update is submitted as an `UPDATE_REPOSITORY` event and processed for the selected repository. The operation does not install, reload, or uninstall extensions; it only refreshes the repository and the extension records available for later operations.

```mermaid
%%{init: {'themeVariables': {'fontSize': '18px'}, 'flowchart': {'nodeSpacing': 55, 'rankSpacing': 75}}}%%
flowchart TD
	START(( )) --> REQUEST[Submit Update Repository Request]
	REQUEST --> EVENT[Create UPDATE_REPOSITORY Event]
	EVENT --> VALIDATE{Repository Valid?}
	VALIDATE -- No --> ERROR[Log Validation Error]
	ERROR --> FAILED(( ))
	VALIDATE -- Yes --> FETCH[Fetch Latest Repository Content]
	FETCH --> PARSE[Parse Easy Extensions]
	PARSE --> METADATA[Refresh Extension Metadata]
	METADATA --> SCHEMA[Update Configuration Schemas]
	SCHEMA --> CLEANUP[Remove Deleted Extensions]
	CLEANUP --> SAVE[Persist Repository and Extension State]
	SAVE --> SUCCESS[Log Successful Repository Update]
	SUCCESS --> END(( ))

	style START fill:#000,color:#000,stroke:#000
	style END fill:#000,color:#000,stroke:#000,stroke-width:4px
	style FAILED fill:#000,color:#000,stroke:#000,stroke-width:4px
	style VALIDATE fill:#fff,stroke:#000,font-size:18px
	style REQUEST fill:#ddeeff,stroke:#336699,font-size:18px
	style EVENT fill:#ddeeff,stroke:#336699,font-size:18px
	style FETCH fill:#ddeeff,stroke:#336699,font-size:18px
	style PARSE fill:#ddeeff,stroke:#336699,font-size:18px
	style METADATA fill:#ddeeff,stroke:#336699,font-size:18px
	style SCHEMA fill:#ddeeff,stroke:#336699,font-size:18px
	style CLEANUP fill:#ddeeff,stroke:#336699,font-size:18px
	style SAVE fill:#ddeeff,stroke:#336699,font-size:18px
	style SUCCESS fill:#ddeeff,stroke:#336699,font-size:18px
	style ERROR fill:#fbe4e4,stroke:#993333,font-size:18px
```
<p align="center"><u>Figure 1 — Repository update process.</u></p>

### 1. Submit the Update Request

When the update action is triggered, the installer creates an `UPDATE_REPOSITORY` event for the selected repository. The event can be processed asynchronously, or synchronously when requested through the installer API.

### 2. Validate the Repository

The event validation chain checks the repository event before processing begins. For a remote repository, the repository must be configured correctly and its state must be valid. Local repositories are already available on disk and do not require a remote checkout.

### 3. Fetch the Latest Content

The repository provider retrieves the latest content from the configured source. For a Git repository, the local checkout takes the state of the configured branch, also if the history of the branch was rewritten. Changes made in the checkout itself are lost. The update must complete successfully before extension metadata is refreshed.

### 4. Parse Easy Extensions

The framework scans the updated repository and parses the Easy extension descriptors it finds. Each detected extension is associated with the selected repository and receives the current repository version as its available revision.

### 5. Refresh Extension Metadata

The framework creates new extension records or updates existing records with the latest extension details, including version, revision, dependencies, and other descriptor metadata. If an extension defines a configuration schema, the schema is refreshed as part of this step.

### 6. Remove Deleted Extensions

Extension records that are no longer present in the updated repository are cleaned up. This prevents HAC from showing extensions that were removed from the repository source.

### 7. Persist and Report the Result

The refreshed extension models are saved to the database. On success, the event log records that the repository was updated successfully. If fetching, parsing, or persistence fails, the event gets the status `FAILED` with the error, for example the extension whose `easy.json` is not valid. No extension of the repository is updated then. Correct the repository and run the update again.

## Updating a Repository from HAC

Navigate to **Easy > Repositories** in the SAP Commerce Cloud Administration Console (HAC). Select the configured repository and click **Update** to retrieve its latest content. After the operation completes, refresh the extension list to see the latest available extensions and revisions.

<figure markdown="1" style="text-align:center">

![Update repository button](assets/images/update-repository-button.png)

<figcaption><u>Figure 2 — Update repository button in HAC.</u></figcaption>
</figure>

If the update fails, the page shows the reason, for example that the branch does not exist or that the Git server refused the access. Logins and secrets are left out. As long as the last update has failed, the page says so above the extensions of the repository, with the time and a button for the event logs. A script that calls `/easyhac/installer/process` gets the HTTP status `500` with the reason in `message` and the event in `eventId`.

The update runs as an event, so you can inspect its status and task log from the repository or event log view. Install or update an extension only after the repository update has completed successfully. To install or update all of them at once, see [Actions for All Extensions of a Repository](actions-for-all-extensions-of-a-repository.md).

## Status in a Cluster

Every node has its own checkout of the repository. The master node updates it first, then the other nodes. The event has the status `RUNNING` until all nodes that were in the cluster at its start are done, and it is `FAILED` if the update fails on one of them. While it is running, further updates of the repository and installations from it are refused with the message *An existing repository event is already running*. This also holds after a synchronous call, which returns when the calling node is done.

If a node stops before it has started its part, the event ends with the status `WARNING`, `easy.event.node.start.timeout.seconds` (default `60`) after the last node has ended. The repository can be used again then. Compare the nodes in the event log with those of the cluster, and update the repository again when the missing node is back.

The answer in HAC, and of a synchronous update through the installer API, only tells how the update ended on the node that received the request. In a cluster, read the status of the event to know the result of all nodes.

During an initialization the event does not wait for other nodes.