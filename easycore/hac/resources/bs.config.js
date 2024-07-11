/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
const bodyParser = require('body-parser');

const jsonParser = bodyParser.json();

const A_DEMO_EXTENSION = {
    id: 'demo',
    name: 'Demo',
    version: {
        available: '0.0.1'
    },
    revision: {
        available: 'n5jin4nini'
    },
    repoCode: 'a',
    localRepo: true,
    installed: false,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'FAILED',
    progressPercentage: '100',
    tags: ['super', 'demo'],
    authors: ['John Doe', 'Jane Doe'],
    configurationSchema: {
        'type': 'object',
        'title': 'Options',
        'properties': {
            'storeUid': {
                'type': 'string',
                'default': 'electronics',
                'description': 'This is your store unique identifier',
            },
            'storeName': {
                'type': 'string',
                'default': 'Electronics',
                'description': 'This is your store name in default language (English)',
            },
        },
    },
};

const A_EASY_REST_EXTENSION = {
    id: 'easyrest',
    name: 'Easy Rest',
    version: {
        available: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
    },
    repoCode: 'a',
    localRepo: true,
    installed: false,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};

const A_FLEXIBLE_SEARCH_EXTENSION = {
    id: 'flexiblesearch',
    name: 'Flexible Search',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'WARNING',
    progressPercentage: '100',
};

const A_HELLOWORLD_EXTENSION = {
    id: 'helloworld',
    name: 'Hello World',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
};

const A_Test1_EXTENSION = {
    id: 'test1',
    name: 'Test 1',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'CREATED',
    progressPercentage: '0',
};

const A_Test2_EXTENSION = {
    id: 'test2',
    name: 'Test 2',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
};

const A_Test3_EXTENSION = {
    id: 'test3',
    name: 'Test 3',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
};

const A_Test4_EXTENSION = {
    id: 'test4',
    name: 'Test 4',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
};

const A_Test5_EXTENSION = {
    id: 'test5',
    name: 'Test 5',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
};

const A_Test6_EXTENSION = {
    id: 'test6',
    name: 'Test 6',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
};

const A_Test7_EXTENSION = {
    id: 'test7',
    name: 'Test 7',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
};

const A_Test8_EXTENSION = {
    id: 'test8',
    name: 'Test 8',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
};

const A_Test9_EXTENSION = {
    id: 'test9',
    name: 'Test 9',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
};

const A_Test10_EXTENSION = {
    id: 'test10',
    name: 'Test 10',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
};

const A_Test11_EXTENSION = {
    id: 'test11',
    name: 'Test 11',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'SUCCESS',
    progressPercentage: '100',
};

const A_HELLOWORLD_EXTENSION_RUNNING = {
    id: 'helloworld',
    name: 'Hello World',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'a',
    localRepo: true,
    installed: true,
    orphaned: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    lastEventStatus: 'RUNNING',
    progressPercentage: '25',
};

const REPO_A_EXTENSIONS = [
    A_DEMO_EXTENSION,
    A_EASY_REST_EXTENSION,
    A_FLEXIBLE_SEARCH_EXTENSION,
    A_HELLOWORLD_EXTENSION,
    A_Test1_EXTENSION,
    A_Test2_EXTENSION,
    A_Test3_EXTENSION,
    A_Test4_EXTENSION,
    A_Test5_EXTENSION,
    A_Test6_EXTENSION,
    A_Test7_EXTENSION,
    A_Test8_EXTENSION,
    A_Test9_EXTENSION,
    A_Test10_EXTENSION,
    A_Test11_EXTENSION,
];

const REPO_A_EXTENSIONS_RUNNING = [
    A_DEMO_EXTENSION,
    A_EASY_REST_EXTENSION,
    A_FLEXIBLE_SEARCH_EXTENSION,
    A_HELLOWORLD_EXTENSION_RUNNING,
];

const B_DEMO_EXTENSION = {
    id: 'demo',
    name: 'demo',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'b',
    installed: true,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};

const B_EASYREST_EXTENSION = {
    id: 'easyrest',
    name: 'easyrest',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'b',
    installed: true,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};

const B_FLEXIBLE_SEARCH_EXTENSION = {
    id: 'flexiblesearch',
    name: 'flexiblesearch',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'b',
    installed: true,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};

const REPO_B_EXTENSIONS = [
    B_DEMO_EXTENSION,
    B_EASYREST_EXTENSION,
    B_FLEXIBLE_SEARCH_EXTENSION,
];

const REPO_C_EXTENSIONS = [];

const DF_COIN_EXCHANGE_RATE_EXTENSION = {
    id: 'coin-exchange-rate',
    name: 'Coin Exchange Rate',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'df',
    installed: true,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};

const DF_DEMO_EXTENSION = {
    id: 'demo',
    name: 'Demo',
    version: {
        available: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
    },
    repoCode: 'df',
    installed: false,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};

const DF_EASYREST_EXTENSION = {
    id: 'easyrest',
    name: 'Easy REST',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'df',
    installed: true,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};

const DF_HELLO_WORLD_EXTENSION = {
    id: 'helloworld',
    name: 'Hello World',
    version: {
        available: '0.0.1',
        installed: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
        installed: 'j89hne3h78',
    },
    repoCode: 'df',
    installed: true,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};
const DF_RECENTLY_VIEWED_PRODUCTS_EXTENSION = {
    id: 'recently-viewed-products',
    name: 'Recently Viewed Products',
    version: {
        available: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
    },
    repoCode: 'df',
    installed: false,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
    installConfiguration: {
        configOne: 123,
        configTwo: false,
        configThree: 'value',
        configFour: [1, 2, 3],
    },
    tags: ['Marketing', 'Upsell', 'Crosssell'],
    authors: ['John Doe', 'Jayne Doe'],
};

const REPO_DF_EXTENSIONS = [
    DF_COIN_EXCHANGE_RATE_EXTENSION,
    DF_DEMO_EXTENSION,
    DF_EASYREST_EXTENSION,
    DF_HELLO_WORLD_EXTENSION,
    DF_RECENTLY_VIEWED_PRODUCTS_EXTENSION,
];

const SS_COIN_EXCHANGE_RATE_EXTENSION = {
    name: 'Coin Exchange Rate',
    version: {
        available: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
    },
    repoCode: 'ss',
    installed: false,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};

const SS_DEMO_EXTENSION = {
    name: 'Demo',
    version: {
        available: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
    },
    repoCode: 'ss',
    installed: false,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};

const SS_EASYREST_EXTENSION = {
    name: 'Easy REST',
    version: {
        available: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
    },
    repoCode: 'ss',
    installed: false,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};

const SS_HELLO_WORLD_EXTENSION = {
    name: 'Hello World',
    version: {
        available: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
    },
    repoCode: 'ss',
    installed: false,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};
const SS_RECENTLY_VIEWED_PRODUCTS_EXTENSION = {
    name: 'Recently Viewed Products',
    version: {
        available: '0.0.1',
    },
    revision: {
        available: 'n5jin4nini',
    },
    repoCode: 'ss',
    installed: false,
    orphaned: false,
    thumbnail: 'https://picsum.photos/200',
    description: 'Neque porro quisquam est qui dolorem ipsum quia dolor sit amet, consectetur, adipisci velit..',
};
const REPO_SS_EXTENSIONS = [
    SS_COIN_EXCHANGE_RATE_EXTENSION,
    SS_DEMO_EXTENSION,
    SS_EASYREST_EXTENSION,
    SS_HELLO_WORLD_EXTENSION,
    SS_RECENTLY_VIEWED_PRODUCTS_EXTENSION,
];

const REPO_A = {
    code: 'a',
    name: 'Repo A',
    url: 'https://github1.com/a-beans.git',
    branch: 'main',
    login: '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',
    validated: true,
    location: '/opt/temp/easy_extensions/a',
    extensions: REPO_A_EXTENSIONS,
};

const REPO_B = {
    code: 'b',
    name: 'gitlab-one',
    url: 'https://gitlab.com/pwolanski.sap/easy_extensions_demo.git',
    branch: 'main',
    login: 'pwolanski.sap',
    validated: true,
    location: '/opt/temp/easy_extensions/b',
    extensions: REPO_B_EXTENSIONS,
};
const REPO_C = {
    code: 'c',
    name: 'gitlab-blank-one',
    url: 'https://gitlab.com/pwolanski.sap/my-blank-repo.git',
    branch: 'main',
    login: 'pwolanski.sap',
    validated: true,
    location: '/opt/temp/easy_extensions/c',
    extensions: REPO_C_EXTENSIONS,
};
const REPO_DF = {
    code: 'df',
    name: 'yannicks-repo',
    url: 'https://github.com/YannickRobin/easy_extensions_demo.git',
    branch: 'main',
    login: null,
    validated: true,
    location: '/opt/temp/easy_extensions/df',
    extensions: REPO_DF_EXTENSIONS,
};
const REPO_SS = {
    code: 'ss',
    name: 'dfsdf',
    url: 'https://github.com/YannickRobin/easy_extensions_demo.git',
    branch: 'main',
    login: null,
    validated: true,
    location: '/opt/temp/easy_extensions/ss',
    extensions: REPO_SS_EXTENSIONS,
};
const REPOS = [
    REPO_A,
    REPO_B,
    REPO_C,
    REPO_DF,
    REPO_SS,
];

const EXTLOGS = [
    {
        eventId: '00000RS6',
        type: 'REINSTALL_EXTENSION',
        extensionId: 'helloworld',
        extensionVersion: null,
        repository: 'cx-boosters-easy-extensions',
        repositoryRevision: null,
        status: 'SUCCESS',
        startedAt: '2023-07-03T09:23:54Z',
        finishedAt: '2023-07-03T09:23:57Z',
        userId: 'anonymous',
        masterNodeId: '1',
        masterNodeType: 'api',
        clusterLogData: {
            api: [
                {
                    localEventId: '00000RS6-1',
                    status: 'SUCCESS',
                    nodeId: '1',
                    nodeType: 'api',
                    nodeName: 'api-1',
                    startedAt: '2023-07-03T09:23:54Z',
                    finishedAt: '2023-07-03T09:23:56Z',
                    taskLogs: {
                        LOADPROPERTIES: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:55Z',
                            finishedAt: '2023-07-03T09:23:55.161Z',
                            duration: '161 ms',
                            logs: [
                                '2023-07-03T09:23:55.073Z - [INFO] - Starting to process task \'LOADPROPERTIES\' for event \'00000RS6-1\' at cluster node \'1\' ',
                                '2023-07-03T09:23:55.096Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:55.136Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:55.161Z - [INFO] - Processed task \'LOADPROPERTIES\' for event \'00000RS6-1\' at cluster node \'1\' ',
                            ],
                        },
                        LOADMODELCLASSES: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:55Z',
                            finishedAt: '2023-07-03T09:23:55.304Z',
                            duration: '304 ms',
                            logs: [
                                '2023-07-03T09:23:55.186Z - [INFO] - Starting to process task \'LOADMODELCLASSES\' for event \'00000RS6-1\' at cluster node \'1\' ',
                                '2023-07-03T09:23:55.208Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:55.239Z - [INFO] - No model classes directory found. Ignoring loading of model classes for extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:55.279Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:55.304Z - [INFO] - Processed task \'LOADMODELCLASSES\' for event \'00000RS6-1\' at cluster node \'1\' ',
                            ],
                        },
                        EASYTYPE: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:55Z',
                            finishedAt: '2023-07-03T09:23:55.449Z',
                            duration: '449 ms',
                            logs: [
                                '2023-07-03T09:23:55.329Z - [INFO] - Starting to process task \'EASYTYPE\' for event \'00000RS6-1\' at cluster node \'1\' ',
                                '2023-07-03T09:23:55.351Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:55.393Z - [INFO] - No easy type configured for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:55.424Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:55.449Z - [INFO] - Processed task \'EASYTYPE\' for event \'00000RS6-1\' at cluster node \'1\' ',
                            ],
                        },
                        LOADBEANS: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:55Z',
                            finishedAt: '2023-07-03T09:23:55.933Z',
                            duration: '933 ms',
                            logs: [
                                '2023-07-03T09:23:55.474Z - [INFO] - Starting to process task \'LOADBEANS\' for event \'00000RS6-1\' at cluster node \'1\' ',
                                '2023-07-03T09:23:55.497Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:55.529Z - [INFO] - Loading beans for application \'/occ\' ',
                                '2023-07-03T09:23:55.689Z - [INFO] - Loaded beans for application \'/occ\' ',
                                '2023-07-03T09:23:55.712Z - [INFO] - Loading beans for application \'/easyrest\' ',
                                '2023-07-03T09:23:55.863Z - [INFO] - Loaded beans for application \'/easyrest\' ',
                                '2023-07-03T09:23:55.908Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:55.933Z - [INFO] - Processed task \'LOADBEANS\' for event \'00000RS6-1\' at cluster node \'1\' ',
                            ],
                        },
                        INITSCRIPT: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:55Z',
                            finishedAt: '2023-07-03T09:23:56.079Z',
                            duration: '1079 ms',
                            logs: [
                                '2023-07-03T09:23:55.959Z - [INFO] - Starting to process task \'INITSCRIPT\' for event \'00000RS6-1\' at cluster node \'1\' ',
                                '2023-07-03T09:23:55.980Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.021Z - [INFO] - Init script is not available in extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:56.054Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.079Z - [INFO] - Processed task \'INITSCRIPT\' for event \'00000RS6-1\' at cluster node \'1\' ',
                            ],
                        },
                        BACKOFFICECONFIGUPDATE: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:56.247Z',
                            duration: '247 ms',
                            logs: [
                                '2023-07-03T09:23:56.106Z - [INFO] - Starting to process task \'BACKOFFICECONFIGUPDATE\' for event \'00000RS6-1\' at cluster node \'1\' ',
                                '2023-07-03T09:23:56.129Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.163Z - [INFO] - Initializing backoffice configuration update for extension \'Hello World\' ',
                                '2023-07-03T09:23:56.187Z - [INFO] - No backoffice directory exists in the easy extension to update backoffice configuration. Skipping... ',
                                '2023-07-03T09:23:56.211Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.247Z - [INFO] - Processed task \'BACKOFFICECONFIGUPDATE\' for event \'00000RS6-1\' at cluster node \'1\' ',
                            ],
                        },
                    },
                },
            ],
            backoffice: [
                {
                    localEventId: '00000RS6-2',
                    status: 'SUCCESS',
                    nodeId: '2',
                    nodeType: 'backoffice',
                    nodeName: 'backoffice-2',
                    startedAt: '2023-07-03T09:23:56Z',
                    finishedAt: '2023-07-03T09:23:57Z',
                    taskLogs: {
                        LOADPROPERTIES: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:56.428Z',
                            duration: '428 ms',
                            logs: [
                                '2023-07-03T09:23:56.339Z - [INFO] - Starting to process task \'LOADPROPERTIES\' for event \'00000RS6-2\' at cluster node \'2\' ',
                                '2023-07-03T09:23:56.363Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.403Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.428Z - [INFO] - Processed task \'LOADPROPERTIES\' for event \'00000RS6-2\' at cluster node \'2\' ',
                            ],
                        },
                        LOADMODELCLASSES: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:56.575Z',
                            duration: '575 ms',
                            logs: [
                                '2023-07-03T09:23:56.454Z - [INFO] - Starting to process task \'LOADMODELCLASSES\' for event \'00000RS6-2\' at cluster node \'2\' ',
                                '2023-07-03T09:23:56.476Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.508Z - [INFO] - No model classes directory found. Ignoring loading of model classes for extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:56.551Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.575Z - [INFO] - Processed task \'LOADMODELCLASSES\' for event \'00000RS6-2\' at cluster node \'2\' ',
                            ],
                        },
                        EASYTYPE: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:56.722Z',
                            duration: '722 ms',
                            logs: [
                                '2023-07-03T09:23:56.601Z - [INFO] - Starting to process task \'EASYTYPE\' for event \'00000RS6-2\' at cluster node \'2\' ',
                                '2023-07-03T09:23:56.623Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.665Z - [INFO] - No easy type configured for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:56.697Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.722Z - [INFO] - Processed task \'EASYTYPE\' for event \'00000RS6-2\' at cluster node \'2\' ',
                            ],
                        },
                        LOADBEANS: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:57.032Z',
                            duration: '1032 ms',
                            logs: [
                                '2023-07-03T09:23:56.748Z - [INFO] - Starting to process task \'LOADBEANS\' for event \'00000RS6-2\' at cluster node \'2\' ',
                                '2023-07-03T09:23:56.770Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.803Z - [INFO] - Loading beans for application \'/backoffice\' ',
                                '2023-07-03T09:23:56.962Z - [INFO] - Loaded beans for application \'/backoffice\' ',
                                '2023-07-03T09:23:56.994Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.032Z - [INFO] - Processed task \'LOADBEANS\' for event \'00000RS6-2\' at cluster node \'2\' ',
                            ],
                        },
                        INITSCRIPT: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:57Z',
                            finishedAt: '2023-07-03T09:23:57.201Z',
                            duration: '201 ms',
                            logs: [
                                '2023-07-03T09:23:57.058Z - [INFO] - Starting to process task \'INITSCRIPT\' for event \'00000RS6-2\' at cluster node \'2\' ',
                                '2023-07-03T09:23:57.085Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.135Z - [INFO] - Init script is not available in extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:57.174Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.201Z - [INFO] - Processed task \'INITSCRIPT\' for event \'00000RS6-2\' at cluster node \'2\' ',
                            ],
                        },
                        BACKOFFICECONFIGUPDATE: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:57Z',
                            finishedAt: '2023-07-03T09:23:57.373Z',
                            duration: '373 ms',
                            logs: [
                                '2023-07-03T09:23:57.226Z - [INFO] - Starting to process task \'BACKOFFICECONFIGUPDATE\' for event \'00000RS6-2\' at cluster node \'2\' ',
                                '2023-07-03T09:23:57.261Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.293Z - [INFO] - Initializing backoffice configuration update for extension \'Hello World\' ',
                                '2023-07-03T09:23:57.317Z - [INFO] - No backoffice directory exists in the easy extension to update backoffice configuration. Skipping... ',
                                '2023-07-03T09:23:57.340Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.373Z - [INFO] - Processed task \'BACKOFFICECONFIGUPDATE\' for event \'00000RS6-2\' at cluster node \'2\' ',
                            ],
                        },
                    },
                },
            ],
            accstorefront: [
                {
                    localEventId: '00000RS6-0',
                    status: 'SUCCESS',
                    nodeId: '0',
                    nodeType: 'accstorefront',
                    nodeName: 'accstorefront-0',
                    startedAt: '2023-07-03T09:23:56Z',
                    finishedAt: '2023-07-03T09:23:57Z',
                    taskLogs: {
                        LOADPROPERTIES: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:56.431Z',
                            duration: '431 ms',
                            logs: [
                                '2023-07-03T09:23:56.340Z - [INFO] - Starting to process task \'LOADPROPERTIES\' for event \'00000RS6-0\' at cluster node \'0\' ',
                                '2023-07-03T09:23:56.364Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.406Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.431Z - [INFO] - Processed task \'LOADPROPERTIES\' for event \'00000RS6-0\' at cluster node \'0\' ',
                            ],
                        },
                        LOADMODELCLASSES: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:56.586Z',
                            duration: '586 ms',
                            logs: [
                                '2023-07-03T09:23:56.459Z - [INFO] - Starting to process task \'LOADMODELCLASSES\' for event \'00000RS6-0\' at cluster node \'0\' ',
                                '2023-07-03T09:23:56.487Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.517Z - [INFO] - No model classes directory found. Ignoring loading of model classes for extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:56.556Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.586Z - [INFO] - Processed task \'LOADMODELCLASSES\' for event \'00000RS6-0\' at cluster node \'0\' ',
                            ],
                        },
                        EASYTYPE: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:56.734Z',
                            duration: '734 ms',
                            logs: [
                                '2023-07-03T09:23:56.612Z - [INFO] - Starting to process task \'EASYTYPE\' for event \'00000RS6-0\' at cluster node \'0\' ',
                                '2023-07-03T09:23:56.634Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.675Z - [INFO] - No easy type configured for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:56.709Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.734Z - [INFO] - Processed task \'EASYTYPE\' for event \'00000RS6-0\' at cluster node \'0\' ',
                            ],
                        },
                        LOADBEANS: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:56.866Z',
                            duration: '866 ms',
                            logs: [
                                '2023-07-03T09:23:56.760Z - [INFO] - Starting to process task \'LOADBEANS\' for event \'00000RS6-0\' at cluster node \'0\' ',
                                '2023-07-03T09:23:56.784Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.834Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.866Z - [INFO] - Processed task \'LOADBEANS\' for event \'00000RS6-0\' at cluster node \'0\' ',
                            ],
                        },
                        INITSCRIPT: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:57.020Z',
                            duration: '1020 ms',
                            logs: [
                                '2023-07-03T09:23:56.892Z - [INFO] - Starting to process task \'INITSCRIPT\' for event \'00000RS6-0\' at cluster node \'0\' ',
                                '2023-07-03T09:23:56.923Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.963Z - [INFO] - Init script is not available in extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:56.995Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.020Z - [INFO] - Processed task \'INITSCRIPT\' for event \'00000RS6-0\' at cluster node \'0\' ',
                            ],
                        },
                        BACKOFFICECONFIGUPDATE: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:57Z',
                            finishedAt: '2023-07-03T09:23:57.196Z',
                            duration: '196 ms',
                            logs: [
                                '2023-07-03T09:23:57.046Z - [INFO] - Starting to process task \'BACKOFFICECONFIGUPDATE\' for event \'00000RS6-0\' at cluster node \'0\' ',
                                '2023-07-03T09:23:57.079Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.118Z - [INFO] - Initializing backoffice configuration update for extension \'Hello World\' ',
                                '2023-07-03T09:23:57.141Z - [INFO] - No backoffice directory exists in the easy extension to update backoffice configuration. Skipping... ',
                                '2023-07-03T09:23:57.169Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.196Z - [INFO] - Processed task \'BACKOFFICECONFIGUPDATE\' for event \'00000RS6-0\' at cluster node \'0\' ',
                            ],
                        },
                    },
                },
            ],
            'integration': [
                {
                    localEventId: '00000RS6-3',
                    status: 'SUCCESS',
                    nodeId: '3',
                    nodeType: 'integration',
                    nodeName: 'integration-3',
                    startedAt: '2023-07-03T09:23:56Z',
                    finishedAt: '2023-07-03T09:23:57Z',
                    taskLogs: {
                        LOADPROPERTIES: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:56.448Z',
                            duration: '448 ms',
                            logs: [
                                '2023-07-03T09:23:56.357Z - [INFO] - Starting to process task \'LOADPROPERTIES\' for event \'00000RS6-3\' at cluster node \'3\' ',
                                '2023-07-03T09:23:56.380Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.420Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.448Z - [INFO] - Processed task \'LOADPROPERTIES\' for event \'00000RS6-3\' at cluster node \'3\' ',
                            ],
                        },
                        LOADMODELCLASSES: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:56.600Z',
                            duration: '600 ms',
                            logs: [
                                '2023-07-03T09:23:56.474Z - [INFO] - Starting to process task \'LOADMODELCLASSES\' for event \'00000RS6-3\' at cluster node \'3\' ',
                                '2023-07-03T09:23:56.497Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.529Z - [INFO] - No model classes directory found. Ignoring loading of model classes for extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:56.572Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.600Z - [INFO] - Processed task \'LOADMODELCLASSES\' for event \'00000RS6-3\' at cluster node \'3\' ',
                            ],
                        },
                        EASYTYPE: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:56.749Z',
                            duration: '749 ms',
                            logs: [
                                '2023-07-03T09:23:56.627Z - [INFO] - Starting to process task \'EASYTYPE\' for event \'00000RS6-3\' at cluster node \'3\' ',
                                '2023-07-03T09:23:56.650Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.690Z - [INFO] - No easy type configured for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:56.723Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.749Z - [INFO] - Processed task \'EASYTYPE\' for event \'00000RS6-3\' at cluster node \'3\' ',
                            ],
                        },
                        LOADBEANS: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:56Z',
                            finishedAt: '2023-07-03T09:23:57.088Z',
                            duration: '1088 ms',
                            logs: [
                                '2023-07-03T09:23:56.776Z - [INFO] - Starting to process task \'LOADBEANS\' for event \'00000RS6-3\' at cluster node \'3\' ',
                                '2023-07-03T09:23:56.800Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:56.833Z - [INFO] - Loading beans for application \'/backoffice\' ',
                                '2023-07-03T09:23:57.012Z - [INFO] - Loaded beans for application \'/backoffice\' ',
                                '2023-07-03T09:23:57.049Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.088Z - [INFO] - Processed task \'LOADBEANS\' for event \'00000RS6-3\' at cluster node \'3\' ',
                            ],
                        },
                        INITSCRIPT: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:57Z',
                            finishedAt: '2023-07-03T09:23:57.269Z',
                            duration: '269 ms',
                            logs: [
                                '2023-07-03T09:23:57.121Z - [INFO] - Starting to process task \'INITSCRIPT\' for event \'00000RS6-3\' at cluster node \'3\' ',
                                '2023-07-03T09:23:57.152Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.199Z - [INFO] - Init script is not available in extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. Skipping ... ',
                                '2023-07-03T09:23:57.243Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.269Z - [INFO] - Processed task \'INITSCRIPT\' for event \'00000RS6-3\' at cluster node \'3\' ',
                            ],
                        },
                        BACKOFFICECONFIGUPDATE: {
                            status: 'SUCCESS',
                            startedAt: '2023-07-03T09:23:57Z',
                            finishedAt: '2023-07-03T09:23:57.427Z',
                            duration: '427 ms',
                            logs: [
                                '2023-07-03T09:23:57.295Z - [INFO] - Starting to process task \'BACKOFFICECONFIGUPDATE\' for event \'00000RS6-3\' at cluster node \'3\' ',
                                '2023-07-03T09:23:57.319Z - [INFO] - Starting task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.351Z - [INFO] - Initializing backoffice configuration update for extension \'Hello World\' ',
                                '2023-07-03T09:23:57.377Z - [INFO] - No backoffice directory exists in the easy extension to update backoffice configuration. Skipping... ',
                                '2023-07-03T09:23:57.401Z - [INFO] - Completed task for easy extension \'helloworld\' of repository \'cx-boosters-easy-extensions\'. ',
                                '2023-07-03T09:23:57.427Z - [INFO] - Processed task \'BACKOFFICECONFIGUPDATE\' for event \'00000RS6-3\' at cluster node \'3\' ',
                            ],
                        },
                    },
                },
            ],
        },
    },
];

module.exports = {
    files: ['index.html', 'static/js/*.js', 'static/*.js', 'static/css'],
    serve: {
        baseDir: 'static',
        index: 'index.html',
    },
    port: 3000,
    logLevel: 'debug',
    logPrefix: 'Browsersync',
    logConnections: false,
    logFileChanges: true,
    logSnippet: true,
    browser: ['google chrome'],
    watchEvents: ['change'],
    middleware: [
        {
            route: '/hac/easyhac/repositories/list',
            handle: function (req, res, next) {
                res.write(JSON.stringify(REPOS));
                res.end();
                next();
            },
        },
        {
            route: '/hac/easyhac/repositories/a/extensions',
            handle: function (req, res, next) {
                res.write(JSON.stringify(REPO_A_EXTENSIONS_RUNNING));
                res.end();
                next();
            },
        },
        {
            route: '/hac/easyhac/repositories/b/extensions',
            handle: function (req, res, next) {
                res.write(JSON.stringify(REPO_B_EXTENSIONS));
                res.end();
                next();
            },
        },
        {
            route: '/hac/easyhac/repositories/c/extensions',
            handle: function (req, res, next) {
                res.write(JSON.stringify(REPO_C_EXTENSIONS));
                res.end();
                next();
            },
        },
        {
            route: '/hac/easyhac/repositories/df/extensions',
            handle: function (req, res, next) {
                res.write(JSON.stringify(REPO_DF_EXTENSIONS));
                res.end();
                next();
            },
        },
        {
            route: '/hac/easyhac/repositories/ss/extensions',
            handle: function (req, res, next) {
                res.write(JSON.stringify(REPO_SS_EXTENSIONS));
                res.end();
                next();
            },
        },
        {
            route: '/hac/easyhac/event/latest/extension/helloworld/repository/a',
            handle: function (req, res) {
                res.write(JSON.stringify(EXTLOGS[0]));
                res.end();
            },
        },
        {
            route: '/hac/easyhac/extensions/flexiblesearch/repository/a',
            handle: function (req, res) {
                res.write(JSON.stringify(A_FLEXIBLE_SEARCH_EXTENSION));
                res.end();
            },
        },
        {
            route: '/hac/easyhac/extensions/easyrest/repository/a',
            handle: function (req, res) {
                res.write(JSON.stringify(A_EASY_REST_EXTENSION));
                res.end();
            },
        },
        {
            route: '/hac/easyhac/extensions/demo/repository/a',
            handle: function (req, res) {
                res.write(JSON.stringify(A_DEMO_EXTENSION));
                res.end();
            },
        },
        {
            route: '/hac/easyhac/installer/process',
            handle: function (req, res, next) {
                if (req.method === 'POST') {
                    jsonParser(req, res, () => {
                        res.write(JSON.stringify({
                            eventId: '0000012',
                            message: `Event '${req.body.eventType}' processed successfully.`,
                        }));
                        res.end();
                    });
                } else {
                    next();
                }
            },
        },
        {
            route: '/hac/easyhac/extensions/helloworld/repository/a',
            handle: function (req, res) {
                res.write(JSON.stringify(A_HELLOWORLD_EXTENSION));
                res.end();
            },
        },
    ],
};
