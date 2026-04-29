package com.vr.forestfire;

import android.view.MotionEvent;

public class InputHandler {
    
    public enum ToolType { WATER, FIREBREAK }
    private ToolType currentTool = ToolType.WATER;
    private FireSimulationEngine.Tree focusedTree = null;

    public void updateGaze(float[] headMatrix, java.util.List<FireSimulationEngine.Tree> trees) {
        focusedTree = null;
        
        // The forward vector in head space is typically index 8, 9, 10
        float lookX = -headMatrix[8]; 
        float lookY = -headMatrix[9];
        float lookZ = -headMatrix[10];

        float minAngleCos = 0.98f; // Narrow cone for focus

        for (FireSimulationEngine.Tree tree : trees) {
            float dx = tree.x;
            float dy = 0f; // Height roughly at eye level for base
            float dz = tree.z;
            
            float mag = (float) Math.sqrt(dx*dx + dy*dy + dz*dz);
            float dot = (dx*lookX + dy*lookY + dz*lookZ) / mag;

            if (dot > minAngleCos) {
                focusedTree = tree;
                break; // Found one
            }
        }
    }

    public void onTrigger() {
        if (focusedTree != null) {
            if (currentTool == ToolType.WATER && focusedTree.state == FireSimulationEngine.TreeState.BURNING) {
                focusedTree.health += 40f; 
                if (focusedTree.health >= 100f) {
                    focusedTree.health = 100f;
                    focusedTree.state = FireSimulationEngine.TreeState.NORMAL;
                }
            } else if (currentTool == ToolType.FIREBREAK && focusedTree.state == FireSimulationEngine.TreeState.NORMAL) {
                focusedTree.state = FireSimulationEngine.TreeState.FIREBREAK;
            }
        }
    }

    public void switchTool() {
        currentTool = (currentTool == ToolType.WATER) ? ToolType.FIREBREAK : ToolType.WATER;
    }

    public ToolType getCurrentTool() {
        return currentTool;
    }

    public FireSimulationEngine.Tree getFocusedTree() {
        return focusedTree;
    }
}
