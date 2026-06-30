package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.engine.model.card.*;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerGameStateTest {

    private UUID playerId;
    private PlayerGameState state;
    private PokemonCard pikachu;
    private PokemonCard raichu;
    private PokemonCard bulbasaur;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        pikachu = makePokemon("p1", "Pikachu", PokemonStage.BASIC);
        raichu = makePokemon("p2", "Raichu", PokemonStage.STAGE_1);
        bulbasaur = makePokemon("p3", "Bulbasaur", PokemonStage.BASIC);
        state = new PlayerGameState(playerId, new ArrayList<>(List.of(pikachu, raichu)));
    }

    private PokemonCard makePokemon(String id, String name, PokemonStage stage) {
        return new PokemonCard(id, name, CardTypeEnum.LIGHTNING, List.of(), false,
                60, List.of(), null, null, stage);
    }

    private EnergyCard makeEnergy(String id) {
        return new EnergyCard(id, "Energy", List.of(), false,
                EnergyTypeEnum.LIGHTNING, List.of(EnergyTypeEnum.LIGHTNING), true);
    }

    // ── drawOneCard ────────────────────────────────────────────────────────────

    @Test
    void drawOneCard_ShouldMoveFromDeckToHand() {
        Card drawn = state.drawOneCard();
        assertNotNull(drawn);
        assertEquals(1, state.getDeckSize());
        assertEquals(1, state.getHand().size());
    }

    @Test
    void drawOneCard_EmptyDeck_ShouldReturnNull() {
        state.drawOneCard();
        state.drawOneCard();
        Card result = state.drawOneCard();
        assertNull(result);
    }

    // ── drawCards ─────────────────────────────────────────────────────────────

    @Test
    void drawCards_ShouldDrawUpToCount() {
        List<Card> drawn = state.drawCards(1);
        assertEquals(1, drawn.size());
        assertEquals(1, state.getDeckSize());
    }

    @Test
    void drawCards_MoreThanDeck_ShouldDrawAll() {
        List<Card> drawn = state.drawCards(100);
        assertEquals(2, drawn.size());
        assertEquals(0, state.getDeckSize());
    }

    // ── setActivePokemon ──────────────────────────────────────────────────────

    @Test
    void setActivePokemon_WhenEmpty_ShouldSucceed() {
        state.addToHand(pikachu);
        boolean result = state.setActivePokemon(pikachu);
        assertTrue(result);
        assertEquals(pikachu, state.getActivePokemon());
        assertFalse(state.getHand().contains(pikachu));
    }

    @Test
    void setActivePokemon_WhenAlreadySet_ShouldReturnFalse() {
        state.addToHand(pikachu);
        state.setActivePokemon(pikachu);
        boolean result = state.setActivePokemon(bulbasaur);
        assertFalse(result);
    }

    // ── addToBench ────────────────────────────────────────────────────────────

    @Test
    void addToBench_ShouldSucceedUpTo5() {
        for (int i = 0; i < 5; i++) {
            PokemonCard p = makePokemon("bench" + i, "Mon" + i, PokemonStage.BASIC);
            state.addToHand(p);
            assertTrue(state.addToBench(p));
        }
        assertEquals(5, state.getBench().size());
    }

    @Test
    void addToBench_WhenFull_ShouldReturnFalse() {
        for (int i = 0; i < 5; i++) {
            PokemonCard p = makePokemon("bench" + i, "Mon" + i, PokemonStage.BASIC);
            state.addToHand(p);
            state.addToBench(p);
        }
        state.addToHand(bulbasaur);
        assertFalse(state.addToBench(bulbasaur));
    }

    // ── hasPokemonInPlay ──────────────────────────────────────────────────────

    @Test
    void hasPokemonInPlay_WhenActive_ShouldReturnTrue() {
        state.addToHand(pikachu);
        state.setActivePokemon(pikachu);
        assertTrue(state.hasPokemonInPlay());
    }

    @Test
    void hasPokemonInPlay_WhenOnlyBench_ShouldReturnTrue() {
        state.addToHand(pikachu);
        state.addToBench(pikachu);
        assertTrue(state.hasPokemonInPlay());
    }

    @Test
    void hasPokemonInPlay_WhenNone_ShouldReturnFalse() {
        assertFalse(state.hasPokemonInPlay());
    }

    // ── findInHandById ────────────────────────────────────────────────────────

    @Test
    void findInHandById_ExistingCard_ShouldReturn() {
        state.addToHand(pikachu);
        Optional<Card> found = state.findInHandById("p1");
        assertTrue(found.isPresent());
    }

    @Test
    void findInHandById_NullId_ShouldReturnEmpty() {
        assertTrue(state.findInHandById(null).isEmpty());
    }

    @Test
    void findInHandById_NotFound_ShouldReturnEmpty() {
        assertTrue(state.findInHandById("nonexistent").isEmpty());
    }

    // ── findInPlayById ────────────────────────────────────────────────────────

    @Test
    void findInPlayById_ActivePokemon_ShouldReturn() {
        state.addToHand(pikachu);
        state.setActivePokemon(pikachu);
        Optional<PokemonCard> found = state.findInPlayById("p1");
        assertTrue(found.isPresent());
    }

    @Test
    void findInPlayById_BenchPokemon_ShouldReturn() {
        state.addToHand(pikachu);
        state.addToBench(pikachu);
        Optional<PokemonCard> found = state.findInPlayById("p1");
        assertTrue(found.isPresent());
    }

    @Test
    void findInPlayById_NullId_ShouldReturnEmpty() {
        assertTrue(state.findInPlayById(null).isEmpty());
    }

    // ── retreatActive ─────────────────────────────────────────────────────────

    @Test
    void retreatActive_Success_ShouldSwapPokemon() {
        state.addToHand(pikachu);
        state.addToHand(bulbasaur);
        state.setActivePokemon(pikachu);
        state.addToBench(bulbasaur);

        boolean result = state.retreatActive(bulbasaur, 0);

        assertTrue(result);
        assertEquals(bulbasaur, state.getActivePokemon());
        assertTrue(state.getBench().contains(pikachu));
    }

    @Test
    void retreatActive_WithEnergyCost_ShouldDiscardEnergies() {
        state.addToHand(pikachu);
        state.addToHand(bulbasaur);
        state.setActivePokemon(pikachu);
        state.addToBench(bulbasaur);
        EnergyCard e1 = makeEnergy("e1");
        EnergyCard e2 = makeEnergy("e2");
        pikachu.attachEnergy(e1);
        pikachu.attachEnergy(e2);

        boolean result = state.retreatActive(bulbasaur, 2);

        assertTrue(result);
        assertTrue(state.getDiscardPile().contains(e1));
        assertTrue(state.getDiscardPile().contains(e2));
    }

    @Test
    void retreatActive_NoActivePokemon_ShouldReturnFalse() {
        assertFalse(state.retreatActive(bulbasaur, 0));
    }

    @Test
    void retreatActive_ReplacementNotOnBench_ShouldReturnFalse() {
        state.addToHand(pikachu);
        state.setActivePokemon(pikachu);
        assertFalse(state.retreatActive(bulbasaur, 0));
    }

    @Test
    void retreatActive_NotEnoughEnergy_ShouldReturnFalse() {
        state.addToHand(pikachu);
        state.addToHand(bulbasaur);
        state.setActivePokemon(pikachu);
        state.addToBench(bulbasaur);
        // pikachu has 0 energies, cost is 2
        assertFalse(state.retreatActive(bulbasaur, 2));
    }

    // ── evolve ────────────────────────────────────────────────────────────────

    @Test
    void evolve_ActivePokemon_ShouldWork() {
        state.addToHand(pikachu);
        state.setActivePokemon(pikachu);
        state.addToHand(raichu);

        boolean result = state.evolve(pikachu, raichu);

        assertTrue(result);
        assertEquals(raichu, state.getActivePokemon());
    }

    @Test
    void evolve_BenchPokemon_ShouldWork() {
        state.addToHand(pikachu);
        state.addToBench(pikachu);
        state.addToHand(raichu);

        boolean result = state.evolve(pikachu, raichu);

        assertTrue(result);
        assertTrue(state.getBench().contains(raichu));
    }

    @Test
    void evolve_NullTarget_ShouldReturnFalse() {
        assertFalse(state.evolve(null, raichu));
    }

    @Test
    void evolve_EvolutionNotInHand_ShouldReturnFalse() {
        state.addToHand(pikachu);
        state.setActivePokemon(pikachu);
        // raichu not in hand
        assertFalse(state.evolve(pikachu, raichu));
    }

    // ── knockOutActive / knockOutActiveAndPromote ─────────────────────────────

    @Test
    void knockOutActive_ShouldDiscardActivePokemon() {
        state.addToHand(pikachu);
        state.setActivePokemon(pikachu);
        state.knockOutActive();
        assertNull(state.getActivePokemon());
        assertTrue(state.getDiscardPile().contains(pikachu));
    }

    @Test
    void knockOutActive_NoActivePokemon_ShouldNotThrow() {
        assertDoesNotThrow(() -> state.knockOutActive());
    }

    @Test
    void knockOutActiveAndPromote_WithBench_ShouldPromoteBenchPokemon() {
        state.addToHand(pikachu);
        state.addToHand(bulbasaur);
        state.setActivePokemon(pikachu);
        state.addToBench(bulbasaur);

        PokemonCard promoted = state.knockOutActiveAndPromote();

        assertEquals(bulbasaur, promoted);
        assertEquals(bulbasaur, state.getActivePokemon());
    }

    @Test
    void knockOutActiveAndPromote_EmptyBench_ShouldReturnNull() {
        state.addToHand(pikachu);
        state.setActivePokemon(pikachu);

        PokemonCard promoted = state.knockOutActiveAndPromote();

        assertNull(promoted);
    }

    // ── promoteFromBench ──────────────────────────────────────────────────────

    @Test
    void promoteFromBench_WhenActiveIsNull_ShouldSucceed() {
        state.addToHand(pikachu);
        state.addToBench(pikachu);
        assertTrue(state.promoteFromBench(pikachu));
        assertEquals(pikachu, state.getActivePokemon());
    }

    @Test
    void promoteFromBench_WhenActiveAlreadyExists_ShouldFail() {
        state.addToHand(pikachu);
        state.addToHand(bulbasaur);
        state.setActivePokemon(pikachu);
        state.addToBench(bulbasaur);
        assertFalse(state.promoteFromBench(bulbasaur));
    }

    @Test
    void promoteFromBench_NullPokemon_ShouldFail() {
        assertFalse(state.promoteFromBench(null));
    }

    @Test
    void promoteFromBench_NotOnBench_ShouldFail() {
        assertFalse(state.promoteFromBench(pikachu));
    }

    // ── setupPrizeCards / takePrizeCard ───────────────────────────────────────

    @Test
    void setupPrizeCards_ShouldMoveCardsFromDeck() {
        state.setupPrizeCards(2);
        assertEquals(0, state.getDeckSize());
        assertEquals(2, state.getPrizeCards().size());
    }

    @Test
    void takePrizeCard_ShouldMoveToHand() {
        state.setupPrizeCards(1);
        Card taken = state.takePrizeCard();
        assertNotNull(taken);
        assertEquals(1, state.getHand().size());
        assertEquals(0, state.getPrizeCards().size());
    }

    @Test
    void takePrizeCard_EmptyPrizes_ShouldThrow() {
        assertThrows(IllegalStateException.class, () -> state.takePrizeCard());
    }

    // ── addToTopOfDeck / returnCardToDeck / removeFromDiscard ─────────────────

    @Test
    void addToTopOfDeck_ShouldAddAtIndex0() {
        state.addToTopOfDeck(bulbasaur);
        assertEquals(bulbasaur, state.getDeck().get(0));
    }

    @Test
    void addToTopOfDeck_NullCard_ShouldNotAdd() {
        int before = state.getDeckSize();
        state.addToTopOfDeck(null);
        assertEquals(before, state.getDeckSize());
    }

    @Test
    void returnCardToDeck_ShouldAddAtBottom() {
        int before = state.getDeckSize();
        state.returnCardToDeck(bulbasaur);
        assertEquals(before + 1, state.getDeckSize());
    }

    @Test
    void removeFromDiscard_ExistingCard_ShouldReturnTrue() {
        state.addToDiscard(pikachu);
        assertTrue(state.removeFromDiscard(pikachu));
        assertFalse(state.getDiscardPile().contains(pikachu));
    }

    @Test
    void removeFromDiscard_NotPresent_ShouldReturnFalse() {
        assertFalse(state.removeFromDiscard(pikachu));
    }

    // ── peekTopCards / removeTopCards ─────────────────────────────────────────

    @Test
    void peekTopCards_ShouldNotRemoveCards() {
        List<Card> peeked = state.peekTopCards(1);
        assertEquals(1, peeked.size());
        assertEquals(2, state.getDeckSize());
    }

    @Test
    void removeTopCards_ShouldRemoveFromDeck() {
        List<Card> removed = state.removeTopCards(1);
        assertEquals(1, removed.size());
        assertEquals(1, state.getDeckSize());
    }

    @Test
    void removeTopCards_MoreThanDeck_ShouldRemoveAll() {
        List<Card> removed = state.removeTopCards(100);
        assertEquals(2, removed.size());
        assertEquals(0, state.getDeckSize());
    }

    // ── moveEnergyToHand ──────────────────────────────────────────────────────

    @Test
    void moveEnergyToHand_ShouldMoveOnlyEnergyCards() {
        EnergyCard energy = makeEnergy("e1");
        PlayerGameState s = new PlayerGameState(UUID.randomUUID(),
                new ArrayList<>(List.of(pikachu, energy)));
        int moved = s.moveEnergyToHand(5);
        assertEquals(1, moved);
        assertTrue(s.getHand().contains(energy));
    }

    @Test
    void moveEnergyToHand_ZeroCount_ShouldMoveNothing() {
        int moved = state.moveEnergyToHand(0);
        assertEquals(0, moved);
    }

    // ── getAllPokemon ─────────────────────────────────────────────────────────

    @Test
    void getAllPokemon_ShouldReturnActiveAndBench() {
        state.addToHand(pikachu);
        state.addToHand(bulbasaur);
        state.setActivePokemon(pikachu);
        state.addToBench(bulbasaur);
        List<PokemonCard> all = state.getAllPokemon();
        assertEquals(2, all.size());
        assertTrue(all.contains(pikachu));
        assertTrue(all.contains(bulbasaur));
    }

    @Test
    void getAllPokemon_WithNoActive_ShouldReturnOnlyBench() {
        state.addToHand(bulbasaur);
        state.addToBench(bulbasaur);
        assertEquals(1, state.getAllPokemon().size());
    }

    // ── removeActivePokemon / removeFromBench ─────────────────────────────────

    @Test
    void removeActivePokemon_ShouldReturnAndClearActive() {
        state.addToHand(pikachu);
        state.setActivePokemon(pikachu);
        PokemonCard removed = state.removeActivePokemon();
        assertEquals(pikachu, removed);
        assertNull(state.getActivePokemon());
    }

    @Test
    void removeFromBench_ShouldReturnTrueIfFound() {
        state.addToHand(pikachu);
        state.addToBench(pikachu);
        assertTrue(state.removeFromBench(pikachu));
        assertEquals(0, state.getBench().size());
    }

    @Test
    void removeFromBench_NotFound_ShouldReturnFalse() {
        assertFalse(state.removeFromBench(pikachu));
    }

    // ── misc ──────────────────────────────────────────────────────────────────

    @Test
    void addPoints_ShouldAccumulate() {
        state.addPoints(2);
        state.addPoints(1);
        assertEquals(3, state.getPoints());
    }

    @Test
    void incrementMulliganCount_ShouldIncrease() {
        state.incrementMulliganCount();
        assertEquals(1, state.getMulliganCount());
    }

    @Test
    void shuffle_ShouldNotThrow() {
        assertDoesNotThrow(() -> state.shuffle());
    }

    @Test
    void returnHandToDeck_ShouldReturnAllHandCardsToDeck() {
        state.drawOneCard();
        state.returnHandToDeck();
        assertEquals(0, state.getHand().size());
        assertEquals(2, state.getDeckSize());
    }

    @Test
    void setFirstTurnDrawSkipped_ShouldUpdateFlag() {
        state.setFirstTurnDrawSkipped(true);
        assertTrue(state.isFirstTurnDrawSkipped());
    }

    // ── Additional branch coverage tests ──────────────────────────────────────────

    @Test
    void constructor_NullParameters_ShouldThrow() {
        assertThrows(NullPointerException.class, () -> new PlayerGameState(null, new ArrayList<>()));
        assertThrows(NullPointerException.class, () -> new PlayerGameState(UUID.randomUUID(), null));
    }

    @Test
    void addToDiscard_NullCard_ShouldThrow() {
        assertThrows(NullPointerException.class, () -> state.addToDiscard(null));
    }

    @Test
    void addToHand_NullCard_ShouldThrow() {
        assertThrows(NullPointerException.class, () -> state.addToHand(null));
    }

    @Test
    void returnCardToDeck_NullCard_ShouldNotAdd() {
        int before = state.getDeckSize();
        state.returnCardToDeck(null);
        assertEquals(before, state.getDeckSize());
    }

    @Test
    void moveBasicEnergyToHand_ShouldMoveOnlyBasicEnergy() {
        EnergyCard basicEnergy = makeEnergy("e-basic"); // isBasic = true
        EnergyCard specialEnergy = new EnergyCard("e-special", "Special Energy", List.of(), false,
                EnergyTypeEnum.COLORLESS, List.of(EnergyTypeEnum.COLORLESS), false); // isBasic = false
        PokemonCard pokemon = makePokemon("p-temp", "Pikachu", PokemonStage.BASIC);

        PlayerGameState s = new PlayerGameState(UUID.randomUUID(),
                new ArrayList<>(List.of(pokemon, specialEnergy, basicEnergy)));

        // count <= 0
        assertEquals(0, s.moveBasicEnergyToHand(0));

        // count = 1
        int moved = s.moveBasicEnergyToHand(1);
        assertEquals(1, moved);
        assertTrue(s.getHand().contains(basicEnergy));
        assertFalse(s.getHand().contains(specialEnergy));
        assertEquals(2, s.getDeckSize());

        // Call again to try to get special energy, should not move since it's not basic
        int movedAgain = s.moveBasicEnergyToHand(1);
        assertEquals(0, movedAgain);
        assertFalse(s.getHand().contains(specialEnergy));
    }

    @Test
    void evolve_NullEvolutionOrTargetNotInPlay_ShouldReturnFalse() {
        // null target
        assertFalse(state.evolve(null, raichu));
        // null evolution
        assertFalse(state.evolve(pikachu, null));
        // target not in play
        state.addToHand(pikachu);
        state.addToHand(raichu);
        // Pikachu in hand, not in play
        assertFalse(state.evolve(pikachu, raichu));
    }

    @Test
    void evolve_WithToolAttached_ShouldCopyToolToEvolution() {
        TrainerCard tool = new TrainerCard("t1", "Tool", List.of(), false, TrainerTypeEnum.TOOL, "Effect", false);
        pikachu.equipTool(tool);

        state.addToHand(pikachu);
        state.setActivePokemon(pikachu);
        state.addToHand(raichu);

        boolean result = state.evolve(pikachu, raichu);
        assertTrue(result);
        assertEquals(tool, raichu.getEquippedTool());
    }

    @Test
    void evolveFromDeck_ActivePokemon_ShouldWork() {
        PlayerGameState s = new PlayerGameState(playerId, new ArrayList<>(List.of(raichu)));
        s.addToHand(pikachu);
        s.setActivePokemon(pikachu);

        boolean result = s.evolveFromDeck(pikachu, raichu);

        assertTrue(result);
        assertEquals(raichu, s.getActivePokemon());
        assertFalse(s.getDeck().contains(raichu));
    }

    @Test
    void evolveFromDeck_BenchPokemon_ShouldWork() {
        PlayerGameState s = new PlayerGameState(playerId, new ArrayList<>(List.of(raichu)));
        s.addToHand(pikachu);
        s.addToBench(pikachu);

        boolean result = s.evolveFromDeck(pikachu, raichu);

        assertTrue(result);
        assertTrue(s.getBench().contains(raichu));
        assertFalse(s.getDeck().contains(raichu));
    }

    @Test
    void evolveFromDeck_NullTargetOrNotInPlay_ShouldReturnFalse() {
        assertFalse(state.evolveFromDeck(null, raichu));
        assertFalse(state.evolveFromDeck(pikachu, null));

        state.addToHand(pikachu);
        // pikachu in hand, not in play
        assertFalse(state.evolveFromDeck(pikachu, raichu));
    }

    @Test
    void evolveFromDeck_WithToolAttached_ShouldCopyToolToEvolution() {
        TrainerCard tool = new TrainerCard("t1", "Tool", List.of(), false, TrainerTypeEnum.TOOL, "Effect", false);
        pikachu.equipTool(tool);

        PlayerGameState s = new PlayerGameState(playerId, new ArrayList<>(List.of(raichu)));
        s.addToHand(pikachu);
        s.setActivePokemon(pikachu);

        boolean result = s.evolveFromDeck(pikachu, raichu);
        assertTrue(result);
        assertEquals(tool, raichu.getEquippedTool());
    }

    @Test
    void knockOutActive_WithToolAttached_ShouldDiscardTool() {
        TrainerCard tool = new TrainerCard("t1", "Tool", List.of(), false, TrainerTypeEnum.TOOL, "Effect", false);
        pikachu.equipTool(tool);

        state.addToHand(pikachu);
        state.setActivePokemon(pikachu);

        state.knockOutActive();

        assertNull(state.getActivePokemon());
        assertTrue(state.getDiscardPile().contains(pikachu));
        assertTrue(state.getDiscardPile().contains(tool));
    }

    @Test
    void knockOutActiveAndPromote_WithToolAttached_ShouldDiscardTool() {
        TrainerCard tool = new TrainerCard("t1", "Tool", List.of(), false, TrainerTypeEnum.TOOL, "Effect", false);
        pikachu.equipTool(tool);

        state.addToHand(pikachu);
        state.addToHand(bulbasaur);
        state.setActivePokemon(pikachu);
        state.addToBench(bulbasaur);

        PokemonCard promoted = state.knockOutActiveAndPromote();

        assertEquals(bulbasaur, promoted);
        assertTrue(state.getDiscardPile().contains(pikachu));
        assertTrue(state.getDiscardPile().contains(tool));
    }
}

