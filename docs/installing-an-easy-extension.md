# Installing an Easy Extension

The term ***Install*** refers to the onboarding of the code and configurations from the easy extension to your SAP Commerce Cloud runtime.

The installation of an easy extension executes the following chain of tasks:
- Copy Extension
- Load Properties
- Load Type Models
- Load Easy Types
- Load Beans
- ImpEx Import
- Load Init Script
- Synchronize with Blob Storage
- Version Update
- Update Backoffice Configuration



The applicability of the tasks may vary based on the circumstances like:
- Clustered vs non-clustered environment
- Type of the aspect (Node Group)
- Type of the Easy Repository (Local vs Git)

## Prerequisites of Easy Extension Installation

### Installing an Easy Extensions from HAC

The management of the deployment of extensions is done from `SAP Commerce Cloud Administration Console (hAC)`. You can find dedicated tab for it as: `Easy > Extensions`

- You need to first update the latest revision of your Easy Repository
- Then you can select an extension to install


<!-- TODO: hac_easy_tabs.png is missing from the source images directory -->
