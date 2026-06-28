declare global {
  namespace Cypress {
    interface Chainable {
      loginAs(): void;
    }
  }
}

Cypress.Commands.add('loginAs', () => {
  const header = btoa(JSON.stringify({ alg: 'HS256', typ: 'JWT' }));
  const payload = btoa(
    JSON.stringify({ sub: 'test-user', exp: Math.floor(Date.now() / 1000) + 3600 })
  );
  const token = `${header}.${payload}.fakesignature`;
  localStorage.setItem('cc_token', token);
});

export {};
