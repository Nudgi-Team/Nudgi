package io.github.Nudgi.entities.enemy;

import java.util.Iterator;
import java.util.Optional;

import com.badlogic.gdx.utils.IntMap;

public final class EnemyManager implements Iterable<Enemy> {
    public static final int STARTING_ENEMIES = 4;
    
    private final IntMap<Enemy> enemies = new IntMap<>();
    private int autoInc = 0;

    public EnemyManager() {}

    /**
     * Creates a new {@link Enemy} of the specified type.
     * The Enemy will be created with an ID determined by 
     * an auto-incrementing integer, beginning at 0.
     * @param type the type of enemy to create.
     * @return the newly created Enemy.
     */
    public Enemy create(EnemyType type) {
        Enemy e = new Enemy(type, autoInc);
        enemies.put(autoInc++, e);
        return e;
    }

    public Optional<Enemy> fetch(int id) {
        return Optional.ofNullable(enemies.get(id));
    }

    @Override 
    public Iterator<Enemy> iterator() {
        return enemies.values().iterator();
    }
}
