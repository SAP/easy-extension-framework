# Dynamic side navigation

__Goal__: the side navigation should be dynamic with the content fetched from the backoffice, through Easy REST.

Thankfully, the template used for Easy Backoffice SAP (sb admin) supports dynamic side navigation ootb. So all that's left to do is to create the Easy REST endpoint to serve the navigation entries and then fetch those from the frontend.

## Step 1: Create the Easy REST endpoint

This can be done via impex (or manually through the backoffice):

```
INSERT_UPDATE EasyRest  ;Name[unique=true];easyRestGroup(name);Path[unique=true];SSL;CSRF;Method(code);AuthenticationMethod(code);Format(code);ContentType(code);CacheControl(code);CacheControlMaxAge;CacheTTL;Script;SwaggerSummary;SwaggerDescription;SwaggerParameters[allownull=true];SwaggerRequestSchema[allownull=true];SwaggerResponses[allownull=true]
                        ;easybackofficesidenav;Default;easybackofficesidenav;true;false;GET;JWT;NONE;JSON;;;;"
                        response.""responseCode"" = 200;
                        response.""body"" = """"""
                        {
                            ""sideNavSections"": [
                                {
                                    ""text"": ""CORE"",
                                    ""items"": [""dashboard""]
                                },
                                {
                                    ""text"": ""INTERFACE"",
                                    ""items"": [""layouts"", ""pages""]
                                },
                                {
                                    ""text"": ""ADDONS"",
                                    ""items"": [""charts"", ""tables""]
                                }
                            ],
                            ""sideNavItems"": {
                                ""dashboard"": {
                                    ""icon"": ""tachometer-alt"",
                                    ""text"": ""Dashboard"",
                                    ""link"": ""/dashboard""
                                },
                                ""layouts"": {
                                    ""icon"": ""columns"",
                                    ""text"": ""Layouts"",
                                    ""submenu"": [
                                        {
                                            ""text"": ""Static Navigation"",
                                            ""link"": ""/dashboard/static""
                                        },
                                        {
                                            ""text"": ""Light Sidenav"",
                                            ""link"": ""/dashboard/light""
                                        }
                                    ]
                                },
                                ""pages"": {
                                    ""icon"": ""book-open"",
                                    ""text"": ""Pages"",
                                    ""submenu"": [
                                        {
                                            ""text"": ""Authentication"",
                                            ""submenu"": [
                                                {
                                                    ""text"": ""Login"",
                                                    ""link"": ""/auth/login""
                                                },
                                                {
                                                    ""text"": ""Register"",
                                                    ""link"": ""/auth/register""
                                                },
                                                {
                                                    ""text"": ""Forgot Password"",
                                                    ""link"": ""/auth/forgot-password""
                                                }
                                            ]
                                        },
                                        {
                                            ""text"": ""Error"",
                                            ""submenu"": [
                                                {
                                                    ""text"": ""401 Page"",
                                                    ""link"": ""/error/401""
                                                },
                                                {
                                                    ""text"": ""404 Page"",
                                                    ""link"": ""/error/404""
                                                },
                                                {
                                                    ""text"": ""500 Page"",
                                                    ""link"": ""/error/500""
                                                }
                                            ]
                                        }
                                    ]
                                },
                                ""charts"": {
                                    ""icon"": ""chart-area"",
                                    ""text"": ""Charts"",
                                    ""link"": ""/charts""
                                },
                                ""tables"": {
                                    ""icon"": ""table"",
                                    ""text"": ""Tables"",
                                    ""link"": ""/tables""
                                }
                            }
                        }
                        """""";
                        return response
                        ";
```

## Step 2: Consume the endpoint from the frontend

Relevant component: `LayoutDashboardComponent`.

First, create a type to represent the side navigation entries:

```typescript
type SideNav = {
    sideNavSections: SideNavSection[];
    sideNavItems: SideNavItems;
}
```

Then, simply fetch the content during initialization:

```typescript
constructor(
    public navigationService: NavigationService,
    private changeDetectorRef: ChangeDetectorRef,
    private http: HttpClient // use this for http calls
) {}

ngOnInit() {
    // ...
    this.http.get<SideNav>(`${environment.easySideNav}`).subscribe(({sideNavSections, sideNavItems}) => {
        this.sideNavSections = sideNavSections;
        this.sideNavItems = sideNavItems;
        this.changeDetectorRef.markForCheck();
    });
}
```

We'll also need to set the url in `environment.ts`:

```typescript
export const environment = {
    // ...
    easySideNav: '/easybackofficesidenav'
};
```

That's all! Once the Easy Backoffice SPA is fully loaded, you should see the side navigation with the content you set in the impex script. Note that until the http call is finished, the side navigation will use the data defined in `side-nav.data.ts`.
