# Admin API

Everything that the **Easy** page of the SAP Commerce Administration Console (HAC) does is also possible over HTTP, for example from a pipeline: list repositories and extensions, update a repository, install, reload and uninstall extensions, and read the logs.

The API is a part of the [Admin API](https://help.sap.com/docs/SAP_COMMERCE_CLOUD_PUBLIC_CLOUD/aa417173fe4a4ba5a473c93eb730a417/a6d06c62d43b4d368ca43f7816c8414e.html?locale=en-US) of SAP Commerce, the web application `adminapi`. Its addresses start with `/adminapi/easy`. HAC and the API use the same services, so the same rules are valid for both.

!!! warning
    An easy extension runs its own code in SAP Commerce. Who can install one can do everything in the shop. Therefore the API is closed until you open it, and its access tokens need a right of their own.

## Setup

No system update is needed.

### 1. Add the extension `adminapi`

Add it to `localextensions.xml`, together with the authorization server, which makes the access tokens:

```xml
<extension name="adminapi"/>
<extension name="authorizationserver"/>
```

- **Local installation:** build and restart the server. The API is at `https://localhost:9002/adminapi/easy`.
- **SAP Commerce Cloud:** the web applications must also be in an aspect of the `manifest.json`. Use the aspect `backoffice`, and not one that customers reach. Then build and deploy.

    ```json
    {
      "name": "backoffice",
      "webapps": [
        {"name": "adminapi", "contextPath": "/adminapi"},
        {"name": "authorizationserver", "contextPath": "/authorizationserver"}
      ]
    }
    ```

    These are only the two entries that the API needs. Keep the others. Restrict the endpoint to the addresses of your pipeline with an IP filter set.

### 2. Switch on the API

```properties
easy.adminapi.enabled=true
```

Without this property every call is answered with `403`.

### 3. Create an OAuth client

The framework brings no client. Create one for each program that uses the API, in Backoffice under **System > OAuth > OAuth Clients** or with ImpEx. Keep the secret out of files that you commit.

```impex
INSERT OAuthClientDetails; clientId[unique = true]; resourceIds; scope      ; authorizedGrantTypes; authorities   ; clientSecret
                         ; my-pipeline            ; hybris     ; easy_admin ; client_credentials  ; ROLE_ADMINGROUP ; <your secret>
```

A token needs both of these:

| What | Value | Checked by |
|---|---|---|
| The role of an administrator | `ROLE_ADMINGROUP` | SAP Commerce, for all of `/adminapi` |
| A scope | `easy_viewer` to read, or `easy_admin` to read and change | The framework |

Clients that you use for other Admin APIs do not have these scopes, so they can't change extensions.

!!! note
    `ROLE_ADMINGROUP` also opens the other addresses of `/adminapi`, for example those for searches. Only the scopes are for easy extensions alone.

## First Steps

These examples read the client and its secret from the environment, so that they are not in the history of your shell.

Get an access token:

```bash
SHOP=https://localhost:9002
TOKEN=$(curl -s "$SHOP/authorizationserver/oauth/token" \
  --data-urlencode grant_type=client_credentials --data-urlencode scope=easy_admin \
  --data-urlencode "client_id=$CLIENT_ID" --data-urlencode "client_secret=$CLIENT_SECRET" | jq -r .access_token)
```

Name the scope in the request, because a token without it is refused. A token is valid for 5 minutes by default. Get a new one when it has ended, also while you wait for a long action.

List the repositories and the extensions of one:

```bash
curl -s -H "Authorization: Bearer $TOKEN" "$SHOP/adminapi/easy/repositories"
curl -s -H "Authorization: Bearer $TOKEN" "$SHOP/adminapi/easy/repositories/my-repository/extensions?page=0&pageSize=20"
```

Update the repository and install an extension:

```bash
curl -s -X POST -H "Authorization: Bearer $TOKEN" "$SHOP/adminapi/easy/repositories/my-repository/update"

curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"configuration": {"site": "electronics"}}' \
  "$SHOP/adminapi/easy/repositories/my-repository/extensions/demo/install"
```

Wait for the end of an action, here the event `00000123`:

```bash
curl -s -H "Authorization: Bearer $TOKEN" "$SHOP/adminapi/easy/events/00000123" | jq '{status, progressPercentage}'
```

A local server has a certificate that nobody signed. Add `-k` to `curl` there, and only there.

## Operations

All addresses are below `/adminapi/easy`. `{repository}` is the code of a repository, `{extension}` the id of an extension.

### Reading, with the scope `easy_viewer` or `easy_admin`

| Address | Answer |
|---|---|
| `GET /repositories` | All repositories |
| `GET /repositories/{repository}` | One repository |
| `GET /repositories/{repository}/releases` | The releases of a system repository. The Git server is asked for them |
| `GET /repositories/{repository}/plan?action=install` | What `install`, `reload` or `uninstall` would do with all extensions, and the problems. `exclude=demo,demobase` leaves extensions out |
| `GET /repositories/{repository}/extensions` | All extensions of a repository |
| `GET /repositories/{repository}/extensions/{extension}` | One extension: its versions, its state, what it requires, and its settings with their schema |
| `GET /repositories/{repository}/extensions/{extension}/events/latest` | Its last event with the logs |
| `GET /repositories/{repository}/extensions/{extension}/nodes` | The state of its last event on each node |
| `GET /events/{event}` | An event with its state, progress, nodes, tasks and logs |

### Changing, with the scope `easy_admin`

| Address | Action | Body, optional |
|---|---|---|
| `POST /repositories/{repository}/update` | Get the latest state from the source. Installed extensions stay as they are | `{"release": "v2612.0.0.2"}` changes the release of a system repository |
| `POST /repositories/{repository}/extensions/{extension}/install` | Install an extension, upgrade it to the available version, or change its settings | `{"configuration": {"site": "electronics"}}` |
| `POST /repositories/{repository}/extensions/{extension}/reload` | Load the installed version again | |
| `POST /repositories/{repository}/extensions/{extension}/uninstall` | Uninstall an extension | |
| `POST /repositories/{repository}/install` | Install all extensions that are new or changed | `{"exclude": ["demo"], "configurations": {"shop": {"site": "electronics"}}}` |
| `POST /repositories/{repository}/reload` | Reload all installed extensions | |
| `POST /repositories/{repository}/uninstall` | Uninstall all installed extensions | |

The last three must be allowed in the repository, see [Actions for All Extensions of a Repository](actions-for-all-extensions-of-a-repository.md#allowing-the-actions).

Repositories are created, changed and deleted in [Backoffice](building-blocks/easy-core/easy-repository/configuring-an-easy-repository-in-backoffice.md) or with [ImpEx](building-blocks/easy-core/easy-repository/configuring-an-easy-repository-using-impex-import.md), as HAC has no such operation either.

### OpenAPI

The description of all operations is at `/adminapi/api-docs`, and a page to try them at `/adminapi/swagger-ui.html`. SAP Commerce shows both without a sign-in. They name the operations, and nothing of your shop.

## Actions Take Time

An action is answered at once with `202 Accepted`. The header `Location` has the address of its event:

```json
{"eventId": "00000123", "status": "RUNNING"}
```

Read the event every few seconds until `status` is no longer `RUNNING`. It ends with `SUCCESS`, `WARNING` or `FAILED`, when all nodes of the cluster are done. `202` only says that the action has started.

Most reasons against an action are found before it starts. Then the answer is an [error](#errors), and there is no event. One is found later, as in HAC: if other installed extensions require an extension, its uninstallation starts, and its event ends with `FAILED` and the reason in its log.

Any node with the web application `adminapi` can answer. The master node starts with the action, as for HAC.

If several nodes have the authorization server, give all of them the same keystore, with the properties `authserver.keystore.*` of SAP Commerce. By default, each node generates its own key, and then a node refuses the tokens of another one with `401`.

A client that signs in as itself has no user in SAP Commerce, so its events show the user `anonymous`. The log of the server names the client and the event.

## Lists

Lists are sorted by code or id. `page` starts at 0, and `pageSize` is 1 to 100, by default 100.

```json
{
  "extensions": [{"id": "demo", "installed": true, "installedVersion": "1.0.0", "availableVersion": "1.1.0"}],
  "pagination": {"page": 0, "pageSize": 20, "totalResults": 1, "totalPages": 1}
}
```

## Secrets

The API accepts secrets, but it never shows them:

- The login and the secret of a repository are in no answer, and its URL has no login and no parameters.
- A secret setting of an extension is only named, in `hiddenSettings`. A setting is secret if its schema has `"format": "password"` or `"writeOnly": true`, or if its name has a part such as `password`, `secret`, `token` or `apiKey`.
- The values of both are replaced with `***` in the logs of events.

!!! warning
    A setting with another name and no mark in its schema is shown, for example `pin`. Add `"format": "password"` to it in the [easy-installer-wizard.json](building-blocks/easy-core/easy-installer/easy-installation-wizard.md) of your extension.

A `configuration` replaces all settings. So if you change one of them, send the secret ones as well. Without a `configuration`, all settings of the last installation are used again.

## Errors

The errors of this API have one format:

```json
{"errors": [{"type": "ConflictError", "message": "The reason"}]}
```

| Status | Type | Reason |
|---|---|---|
| `400` | `BadRequestError` | A parameter or the body is wrong, or the settings do not fit the schema |
| `401` | none | There is no valid access token. SAP Commerce answers in its own format |
| `403` | `ForbiddenError` | The API is switched off, or the token does not have the scope. Without the role, SAP Commerce answers in its own format |
| `404` | `NotFoundError` | The repository, the extension or the event does not exist |
| `409` | `ConflictError` | Another event of the repository or the extension is running. Try again when it has ended |
| `415` | `UnsupportedMediaTypeError` | The body is not `application/json` |
| `422` | `ValidationError` | The action is refused, for example because a requirement is missing or the action is not allowed |
| `500` | `SystemError` | Any other error. The reason is in the log of the server |

For an address or a method that does not exist, SAP Commerce answers with `404` or `400` in its own format.
