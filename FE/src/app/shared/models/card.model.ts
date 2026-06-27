export interface Card {
  id: string;
  name: string;
  supertype: string;
  subtypes: string[] | null;
  hp: string | null;
  types: string[] | null;
  rarity: string | null;
  imageUrl: string | null;
  largeImageUrl: string | null;
  evolvesFrom: string | null;
  quantity?: number;
}

export const MOCK_CARDS: Card[] = [
  {
    id: 'mock-1',
    name: 'Charizard',
    supertype: 'Pokémon',
    subtypes: ['Stage 2'],
    hp: '150',
    types: ['Fire'],
    rarity: 'Rare Holo',
    imageUrl: null,
    largeImageUrl: null,
    evolvesFrom: 'Charmeleon'
  },
  {
    id: 'mock-2',
    name: 'Blastoise',
    supertype: 'Pokémon',
    subtypes: ['Stage 2'],
    hp: '140',
    types: ['Water'],
    rarity: 'Rare Holo',
    imageUrl: null,
    largeImageUrl: null,
    evolvesFrom: 'Wartortle'
  },
  {
    id: 'mock-3',
    name: 'Fire Energy',
    supertype: 'Energy',
    subtypes: ['Basic'],
    hp: null,
    types: ['Fire'],
    rarity: 'Common',
    imageUrl: null,
    largeImageUrl: null,
    evolvesFrom: null
  },
  {
    id: 'mock-4',
    name: 'Professor Oak',
    supertype: 'Trainer',
    subtypes: ['Supporter'],
    hp: null,
    types: null,
    rarity: 'Common',
    imageUrl: null,
    largeImageUrl: null,
    evolvesFrom: null
  }
];
