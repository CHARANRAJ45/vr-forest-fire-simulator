package com.vr.forestfire;

import java.util.ArrayList;
import java.util.List;

public class FireSimulationEngine {
    
    public enum TreeState { NORMAL, BURNING, BURNT, FIREBREAK }

    public static class Tree {
        public float x, z;
        public TreeState state = TreeState.NORMAL;
        public float health = 100f;
        
        public Tree(float x, float z) {
            this.x = x;
            this.z = z;
        }
    }

    private List<Tree> trees = new ArrayList<>();
    private float windX = 0.5f;
    private float windZ = 0.2f;
    private final float SPREAD_RADIUS = 3.5f;
    private final float DRYNESS = 1.2f;

    public float missionTime = 120f; // 2 minutes
    public int score = 0;
    public int burningCount = 0;

    public void init(int level) {
        trees.clear();
        int count = 25;
        missionTime = 120f;
        score = 0;

        switch (level) {
            case 1: // Easy
                windX = 0.1f; windZ = 0.1f; count = 15;
                break;
            case 2: // Medium (Wind)
                windX = 0.6f; windZ = 0.3f; count = 25;
                break;
            case 3: // Hard (Extreme wind + multiple fires)
                windX = 1.2f; windZ = 0.8f; count = 35;
                break;
        }

        for (int i = 0; i < count; i++) {
            trees.add(new Tree((float)(Math.random() * 30 - 15), (float)(Math.random() * 30 - 15)));
        }
        
        // Hard mode starts with 3 fires
        trees.get(0).state = TreeState.BURNING;
        if (level == 3) {
            trees.get(count/2).state = TreeState.BURNING;
            trees.get(count-1).state = TreeState.BURNING;
        }
    }

    public void update(float deltaTime) {
        missionTime -= deltaTime;
        List<Tree> toIgnite = new ArrayList<>();
        
        int burningCount = 0;

        for (Tree source : trees) {
            if (source.state == TreeState.BURNING) {
                burningCount++;
                source.health -= 10f * deltaTime;
                if (source.health <= 0) {
                    source.state = TreeState.BURNT;
                    continue;
                }

                // Check neighbors
                for (Tree target : trees) {
                    if (target.state == TreeState.NORMAL) {
                        float dx = target.x - source.x;
                        float dz = target.z - source.z;
                        float distSq = dx*dx + dz*dz;
                        
                        // Factor in wind: fire spreads better in wind direction
                        float windEffect = (dx * windX + dz * windZ) * 0.8f;
                        float dynamicRadius = SPREAD_RADIUS + windEffect;
                        
                        // Fire cannot jump to or from a FIREBREAK
                        if (distSq < (dynamicRadius * dynamicRadius)) {
                            // Random chance to ignite based on dryness
                            if (Math.random() < 0.005 * DRYNESS) {
                                toIgnite.add(target);
                            }
                        }
                    }
                }
            }
        }

        for (Tree t : toIgnite) {
            t.state = TreeState.BURNING;
        }
        this.burningCount = burningCount;
        this.score = (int)Math.max(0, missionTime); // Very simple score
    }

    public List<Tree> getTrees() {
        return trees;
    }
}
