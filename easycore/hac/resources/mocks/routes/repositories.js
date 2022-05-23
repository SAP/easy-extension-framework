// Use this file only as a guide for first steps. Delete it when you have added your own routes files.
// For a detailed explanation regarding each routes property, visit:
// https://mocks-server.org/docs/get-started-routes

const REPOS = [
  {
    code: 'aa',
    name: 'fsd',
    branch: 'main',
    login: 'pwolanski.sap',
    validated: true,
    location: null,
    extensions: [],
    url: 'https://gitlab.com/pwolanski.sap/easy_extensions_demo.git',
  },
  {
    code: 'abc',
    name: 'ddf',
    branch: 'main',
    login: null,
    validated: true,
    location: null,
    extensions: [],
    url: 'https://github.tools.sap/I303764/easy-beans.git',
  },
];

module.exports = [
  {
    id: 'repositories', // id of the route
    url: '/easyhac/repositories', // url in express format
    method: 'GET', // HTTP method
    variants: [
      {
        id: 'success', // id of the variant
        response: {
          status: 200, // status to send
          body: REPOS, // body to send
        },
      },
    ],
  },
  {
    id: 'repo-code-update',
    url: '/easyhac/repository/aa/update', // url in express format
    method: 'POST', // HTTP method
    delay: 500,
    variants: [
      {
        id: 'success', // id of the variant
        response: {
          status: 200, // status to send
        },
      },
    ],
  },
  {
    id: 'repo-code-redeploy',
    url: '/easyhac/repository/aa/redeploy', // url in express format
    method: 'POST', // HTTP method
    delay: 500,
    variants: [
      {
        id: 'success', // id of the variant
        response: {
          status: 200, // status to send
        },
      },
    ],
  },
];
