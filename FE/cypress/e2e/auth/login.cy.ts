describe('Login', () => {
  beforeEach(() => {
    cy.visit('/login');
  });

  it('muestra el título LOGIN', () => {
    cy.contains('h1', 'LOGIN').should('be.visible');
  });

  it('tiene campos de usuario y contraseña', () => {
    cy.get('input').should('have.length.at.least', 2);
    cy.get('input').eq(0).should('have.attr', 'placeholder', 'ash_ketchum');
    cy.get('input').eq(1).should('have.attr', 'type', 'password');
  });

  it('muestra error con credenciales incorrectas', () => {
    cy.intercept('POST', '**/api/auth/login', {
      statusCode: 401,
      body: { message: 'Credenciales inválidas' },
    }).as('loginRequest');

    cy.get('input').eq(0).type('usuario_inexistente');
    cy.get('input').eq(1).type('contraseña_mal');
    cy.contains('button', 'INGRESAR').click();

    cy.wait('@loginRequest');
    cy.get('p.text-red-500').should('be.visible');
    cy.url().should('include', '/login');
  });

  it('redirige al lobby y renderiza la página con credenciales correctas', () => {
    cy.intercept('POST', '**/api/auth/login', {
      statusCode: 200,
      body: {
        data: {
          token: buildFakeToken(),
          username: 'ash',
          email: 'ash@test.com',
          avatarUrl: null,
          firstLogin: false,
          elo: 1000,
          rankName: 'Gold',
          credits: 500,
        },
      },
    }).as('loginRequest');

    cy.intercept('GET', '**/api/players/me', {
      statusCode: 200,
      body: { data: { id: '1', username: 'ash', email: 'ash@test.com', elo: 1000, rankName: 'Gold', credits: 500 } },
    });
    cy.intercept('GET', '**/api/players/me/progress', {
      statusCode: 200,
      body: { data: { level: 5, experience: 200, experienceToNext: 500 } },
    });
    cy.intercept('GET', '**/api/players/me/cards', { statusCode: 200, body: { data: [] } });
    cy.intercept('GET', '**/api/decks**', { statusCode: 200, body: { data: [] } });
    cy.intercept('GET', '**/api/packs/pending**', { statusCode: 200, body: { data: [] } });
    cy.intercept('GET', '**/api/missions/me**', { statusCode: 200, body: { data: [] } });

    cy.get('input').eq(0).type('ash');
    cy.get('input').eq(1).type('pikachu123');
    cy.contains('button', 'INGRESAR').click();

    cy.wait('@loginRequest');
    cy.url().should('include', '/lobby');
    cy.get('.welcome-title').should('be.visible').and('contain.text', 'WELCOME');
    cy.get('.level-card').should('be.visible');
    cy.get('.quick-actions').should('be.visible');
  });

  it('navega a /register al hacer clic en Registrate', () => {
    cy.contains('button', 'Registrate').click();
    cy.url().should('include', '/register');
    cy.contains('h1', 'REGISTRO').should('be.visible');
  });
});

function buildFakeToken(): string {
  const header = btoa(JSON.stringify({ alg: 'HS256', typ: 'JWT' }));
  const payload = btoa(
    JSON.stringify({ sub: 'ash', exp: Math.floor(Date.now() / 1000) + 3600 })
  );
  return `${header}.${payload}.fakesignature`;
}
