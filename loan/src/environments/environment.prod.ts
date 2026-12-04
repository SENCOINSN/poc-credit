export const environment = {
  production: true,
  apiUrl: 'http://localhost:9898/api/v1/loans',
  keycloak: {
    url: 'http://localhost:8080',
    realm: 'loan',
    clientId: 'loan-frontend',
  },
};
