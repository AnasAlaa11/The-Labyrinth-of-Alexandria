package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.events.EventPublisher;
import com.alexu.cse223.labyrinth.domain.events.GameEnded;
import com.alexu.cse223.labyrinth.domain.events.GameStarted;
import com.alexu.cse223.labyrinth.domain.events.GemCollected;
import com.alexu.cse223.labyrinth.domain.events.HeroMoved;
import com.alexu.cse223.labyrinth.domain.model.Direction;
import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.IllegalMoveException;
import com.alexu.cse223.labyrinth.domain.model.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * The single owner of the turn rules. It needs no Spring, no HTTP and no controller: it is a plain object whose
 * collaborators are injected, so JUnit tests drive it directly. One call of {@link #play} runs these steps:
 * <ol>
 *   <li>Validate: the session and direction are not {@code null}, the game is not finished, and the target cell
 *       is on the grid and not a WALL. A rejected move throws before anything changes: no turn is counted, no
 *       enemy is asked to move, no random number is drawn and no event is published.</li>
 *   <li>The hero moves one cell and {@code HeroMoved} is recorded; the turn counter advances.</li>
 *   <li>The effect of the entered cell is applied through the {@link CellEffectRegistry} (well: lose a life;
 *       loophole: teleport; exit: win). Contact is resolved here too, which covers a hero that walked onto an
 *       enemy. Only without contact does the hero pick up a gem on its cell (a contact cancels the pick-up and
 *       the gem stays).</li>
 *   <li>If the game is WON or LOST the turn ends: no enemy moves and no gem spawn is tried (decision D-14).</li>
 *   <li>Otherwise every enemy moves one cell in ascending id order, each seeing the cells of the others as they
 *       are at that moment, and contact is checked again. If that contact costs the last life the turn ends
 *       without a spawn trial.</li>
 *   <li>If the game is still running the gem spawner is asked once. It never exceeds G gems and only uses a
 *       FLOOR cell free of the hero, of enemies and of other gems, chosen in row-major order.</li>
 *   <li>If the game ended, {@code GameEnded} is appended as the last event.</li>
 *   <li>The events are published once each, in the order they happened, and returned in a {@link TurnResult}.</li>
 * </ol>
 * Adopted decisions: arriving through a loophole never triggers the partner, because effects run once per hero
 * move on the cell the hero stepped on (D-16); enemies may never stand on WALL, WELL, LOOPHOLE, ENTRANCE or EXIT
 * (D-21), so the respawn can never cause a second contact; a gem is consumed even at five lives (D-23); events
 * are published after the whole turn has been resolved and a failing observer cannot abort it (D-31).
 * <p>
 * The engine only knows the {@link EventPublisher} interface; it has no idea who displays the events. It also
 * never publishes {@code GameDeleted}: removing a game is a session-management concern, not a turn.
 * All randomness comes from the session's injected {@code RandomSource}; the engine itself draws nothing.
 */
public final class GameEngine {

    private final CellEffectRegistry effects;
    private final GemSpawner spawner;
    private final CollisionResolver collisions;
    private final EventPublisher publisher;
    private final Clock clock;

    /**
     * Creates an engine from its collaborators (all injected, so tests can replace any of them).
     *
     * @param effects    effect of each cell type
     * @param spawner    gem spawning rule
     * @param collisions hero-enemy contact rule
     * @param publisher  where events are published
     * @param clock      time source for the end time and the elapsed time of the score
     */
    public GameEngine(CellEffectRegistry effects, GemSpawner spawner, CollisionResolver collisions,
                      EventPublisher publisher, Clock clock) {
        this.effects = Objects.requireNonNull(effects, "effects");
        this.spawner = Objects.requireNonNull(spawner, "spawner");
        this.collisions = Objects.requireNonNull(collisions, "collisions");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Announces a new game by publishing {@link GameStarted}, so observers (the HUD) get their initial values.
     * Call it once, right after the session is created.
     *
     * @param session the new game
     */
    public void start(GameSession session) {
        Objects.requireNonNull(session, "session");
        publisher.publish(new GameStarted(session.id(), 0, session.setup().playerName(),
                session.setup().mazeId(), session.setup().levelId(), session.setup().seed(),
                session.hero().position(), session.hero().lives(), session.maze().exits()));
    }

    /**
     * Plays one turn.
     *
     * @param session   the game
     * @param direction where the hero tries to go
     * @return the events of the turn and the status after it
     * @throws NullPointerException  if {@code session} or {@code direction} is {@code null}
     * @throws GameFinishedException if the game is already WON or LOST
     * @throws IllegalMoveException  if the target cell is off the grid or a wall; in that case nothing changes,
     *                               no turn is counted and no random number is drawn
     */
    public TurnResult play(GameSession session, Direction direction) {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(direction, "direction");
        if (session.isFinished()) {
            throw new GameFinishedException(session.id(), session.status());
        }
        Position from = session.hero().position();
        Position to = from.translate(direction);
        if (!session.maze().inBounds(to)) {
            throw new IllegalMoveException("cannot move " + direction + " from " + from + ": edge of the maze");
        }
        if (!session.maze().typeAt(to).isHeroWalkable()) {
            throw new IllegalMoveException("cannot move " + direction + " from " + from + ": wall");
        }

        List<DomainEvent> events = new ArrayList<>();
        int turn = session.incrementTurn();
        session.hero().moveTo(to);
        events.add(new HeroMoved(session.id(), turn, from, to));

        applyHeroEffects(session, to, events);
        if (!session.isFinished()) {
            moveEnemies(session);
            collisions.resolveContact(session, events);
        }
        if (!session.isFinished()) {
            spawner.trySpawn(session, events);
        }
        if (session.isFinished()) {
            session.markEnded(clock.instant());
            events.add(new GameEnded(session.id(), turn, session.status(), session.score(clock.instant())));
        }
        events.forEach(publisher::publish);
        return new TurnResult(events, session.status());
    }

    private void applyHeroEffects(GameSession s, Position stepped, List<DomainEvent> events) {
        effects.effectFor(s.maze().typeAt(stepped)).ifPresent(e -> e.apply(s, events));
        if (s.isFinished()) {
            return;
        }
        if (collisions.resolveContact(s, events)) {
            return;
        }
        Position now = s.hero().position();
        s.gemAt(now).ifPresent(g -> {
            s.removeGemAt(now);
            s.hero().collectGem();
            events.add(new GemCollected(s.id(), s.turn(), now, s.hero().lives(), s.hero().gemsCollected()));
        });
    }

    private void moveEnemies(GameSession s) {
        List<Enemy> ordered = new ArrayList<>(s.enemies());
        ordered.sort(Comparator.comparingInt(Enemy::id));
        for (Enemy enemy : ordered) {
            Set<Position> occupied = new HashSet<>();
            for (Enemy other : ordered) {
                if (other != enemy) {
                    occupied.add(other.position());
                }
            }
            MovementContext ctx = new MovementContext(enemy.position(), s.hero().position(),
                    s.maze(), occupied, s.random());
            Position next = enemy.chooseNext(ctx);
            if (next != null && !next.equals(enemy.position()) && ctx.legalMoves().contains(next)) {
                enemy.moveTo(next);
            }
        }
    }
}
