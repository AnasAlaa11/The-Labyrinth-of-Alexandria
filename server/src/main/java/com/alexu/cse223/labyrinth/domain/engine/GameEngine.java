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
 * The single owner of the turn rules. One accepted move runs, in this order:
 * (1) hero moves, (2) effects of the new cell, (3) contact check, gem pick-up, (4) every enemy moves one cell
 * (in id order), (5) contact re-check, (6) gem spawn trial, (7) events are published.
 * If the game ends in step 2 or 3 the turn stops there: no enemy moves and no gem spawns (decision D-14).
 * The engine only knows the {@link EventPublisher} interface; it has no idea who displays the events.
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

        boolean contactResolved = applyHeroEffects(session, to, events);

        if (!session.isFinished()) {
            moveEnemies(session);

            if (!contactResolved) {
                collisions.resolveContact(session, events);
            }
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

    private boolean applyHeroEffects(
            GameSession s,
            Position stepped,
            List<DomainEvent> events) {

        effects.effectFor(s.maze().typeAt(stepped))
                .ifPresent(e -> e.apply(s, events));

        if (s.isFinished()) {
            return false;
        }

        if (collisions.resolveContact(s, events)) {
            return true;
        }

        Position now = s.hero().position();

        s.gemAt(now).ifPresent(g -> {
            s.removeGemAt(now);
            s.hero().collectGem();

            events.add(new GemCollected(
                    s.id(),
                    s.turn(),
                    now,
                    s.hero().lives(),
                    s.hero().gemsCollected()
            ));
        });
        return false;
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
