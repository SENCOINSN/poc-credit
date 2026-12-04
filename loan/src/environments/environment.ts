export const environment = {
  production: false,
  apiUrl: 'http://localhost:9898/api/v1/loans',
  keycloak: {
    url: 'http://localhost:8080',
    realm: 'loan',
    clientId: 'loan-frontend',
  },
};
