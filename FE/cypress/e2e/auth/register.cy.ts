describe('Registro', () => {
  beforeEach(() => {
    cy.visit('/register');
  });

  it('muestra el título REGISTRO', () => {
    cy.contains('h1', 'REGISTRO').should('be.visible');
  });

  it('tiene campos de usuario, email y contraseña', () => {
    cy.get('input').should('have.length.at.least', 3);
    cy.get('input').eq(0).should('have.attr', 'placeholder', 'ash_ketchum');
    cy.get('input').eq(1).should('have.attr', 'placeholder', 'ash@pokemon.com');
    cy.get('input').eq(2).should('have.attr', 'type', 'password');
  });

  it('verifica disponibilidad del usuario al tipear', () => {
    cy.intercept('GET', '**/api/auth/check-username*', {
      statusCode: 200,
      body: { data: { available: true } },
    }).as('checkUsername');

    cy.get('input').eq(0).type('ash_nuevo');
    cy.wait('@checkUsername');
    cy.contains('Usuario disponible').should('be.visible');
  });

  it('muestra error si el usuario no está disponible', () => {
    cy.intercept('GET', '**/api/auth/check-username*', {
      statusCode: 200,
      body: { data: { available: false } },
    }).as('checkUsername');

    cy.get('input').eq(0).type('ash_existente');
    cy.wait('@checkUsername');
    cy.contains('Nombre de usuario no disponible').should('be.visible');
  });

  it('registra exitosamente, redirige al lobby y renderiza la página', () => {
    cy.intercept('GET', '**/api/auth/check-username*', {
      statusCode: 200,
      body: { data: { available: true } },
    });

    cy.intercept('POST', '**/api/auth/register', {
      statusCode: 200,
      body: {
        data: {
          token: buildFakeToken(),
          username: 'ash_nuevo',
          email: 'ash_nuevo@test.com',
          avatarUrl: null,
          firstLogin: true,
          elo: 0,
          rankName: 'Bronze',
          credits: 100,
        },
      },
    }).as('registerRequest');

    cy.intercept('GET', '**/api/players/me', {
      statusCode: 200,
      body: { data: { id: '1', username: 'ash_nuevo', email: 'ash_nuevo@test.com', elo: 0, rankName: 'Bronze', credits: 100 } },
    });
    cy.intercept('GET', '**/api/players/me/progress', {
      statusCode: 200,
      body: { data: { level: 1, experience: 0, experienceToNext: 100 } },
    });
    cy.intercept('GET', '**/api/players/me/cards', { statusCode: 200, body: { data: [] } });
    cy.intercept('GET', '**/api/decks**', { statusCode: 200, body: { data: [] } });
    cy.intercept('GET', '**/api/packs/pending**', { statusCode: 200, body: { data: [] } });
    cy.intercept('GET', '**/api/missions/me**', { statusCode: 200, body: { data: [] } });

    cy.get('input').eq(0).type('ash_nuevo');
    cy.get('input').eq(1).type('ash_nuevo@test.com');
    cy.get('input').eq(2).type('password123');
    cy.contains('button', 'REGISTRARSE').click();

    cy.wait('@registerRequest');
    cy.url().should('include', '/lobby');
    cy.get('.welcome-title').should('be.visible').and('contain.text', 'WELCOME');
    cy.get('.level-card').should('be.visible');
    cy.get('.quick-actions').should('be.visible');
  });

  it('navega a /login al hacer clic en Iniciá sesión', () => {
    cy.contains('button', 'Iniciá sesión').click();
    cy.url().should('include', '/login');
    cy.contains('h1', 'LOGIN').should('be.visible');
  });
});

function buildFakeToken(): string {
  const header = btoa(JSON.stringify({ alg: 'HS256', typ: 'JWT' }));
  const payload = btoa(
    JSON.stringify({ sub: 'ash_nuevo', exp: Math.floor(Date.now() / 1000) + 3600 })
  );
  return `${header}.${payload}.fakesignature`;
}
