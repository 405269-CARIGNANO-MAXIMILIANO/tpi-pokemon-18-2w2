describe('Rutas protegidas', () => {
  context('sin autenticación', () => {
    beforeEach(() => {
      localStorage.removeItem('cc_token');
    });

    it('redirige /decks a /login y muestra el formulario', () => {
      cy.visit('/decks');
      cy.url().should('include', '/login');
      cy.contains('h1', 'LOGIN').should('be.visible');
    });

    it('redirige /pokedex a /login y muestra el formulario', () => {
      cy.visit('/pokedex');
      cy.url().should('include', '/login');
      cy.contains('h1', 'LOGIN').should('be.visible');
    });

    it('redirige /lobby a /login y muestra el formulario', () => {
      cy.visit('/lobby');
      cy.url().should('include', '/login');
      cy.contains('h1', 'LOGIN').should('be.visible');
    });

    it('redirige /packs a /login y muestra el formulario', () => {
      cy.visit('/packs');
      cy.url().should('include', '/login');
      cy.contains('h1', 'LOGIN').should('be.visible');
    });

    it('redirige /missions a /login y muestra el formulario', () => {
      cy.visit('/missions');
      cy.url().should('include', '/login');
      cy.contains('h1', 'LOGIN').should('be.visible');
    });
  });

  context('con autenticación', () => {
    beforeEach(() => {
      cy.loginAs();
    });

    it('permite acceder a /lobby y renderiza el header de bienvenida', () => {
      cy.intercept('GET', '**/api/players/me', { statusCode: 200, body: { data: mockPlayer() } });
      cy.intercept('GET', '**/api/players/me/progress', {
        statusCode: 200,
        body: { data: { level: 5, experience: 200, experienceToNext: 500 } },
      });
      cy.intercept('GET', '**/api/players/me/cards', { statusCode: 200, body: { data: [] } });
      cy.intercept('GET', '**/api/decks**', { statusCode: 200, body: { data: [] } });
      cy.intercept('GET', '**/api/packs/pending**', { statusCode: 200, body: { data: [] } });
      cy.intercept('GET', '**/api/missions/me**', { statusCode: 200, body: { data: [] } });

      cy.visit('/lobby');
      cy.url().should('include', '/lobby');
      cy.get('.welcome-title').should('be.visible').and('contain.text', 'WELCOME');
      cy.get('.level-card').should('be.visible');
      cy.get('.quick-actions').should('be.visible');
    });

    it('permite acceder a /decks y renderiza el encabezado MY DECKS', () => {
      cy.intercept('GET', '**/api/players/me', { statusCode: 200, body: { data: mockPlayer() } });
      cy.intercept('GET', '**/api/decks**', { statusCode: 200, body: { data: [] } });

      cy.visit('/decks');
      cy.url().should('include', '/decks');
      cy.contains('MY DECKS').should('be.visible');
      cy.contains('+ NEW DECK').should('be.visible');
    });

    it('permite acceder a /missions y renderiza el encabezado MISSIONS', () => {
      cy.intercept('GET', '**/api/players/me', { statusCode: 200, body: { data: mockPlayer() } });
      cy.intercept('GET', '**/api/missions/me**', { statusCode: 200, body: { data: { daily: [], weekly: [], bonuses: [] } } });

      cy.visit('/missions');
      cy.url().should('include', '/missions');
      cy.contains('h1', 'MISSIONS').should('be.visible');
    });
  });
});

function mockPlayer() {
  return {
    id: 'abc-123',
    username: 'ash',
    email: 'ash@test.com',
    avatarUrl: null,
    elo: 1000,
    rankName: 'Gold',
    credits: 500,
  };
}
