package com.vr.forestfire;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.Matrix;
import com.google.vr.sdk.base.Eye;
import com.google.vr.sdk.base.GvrView;
import com.google.vr.sdk.base.HeadTransform;
import com.google.vr.sdk.base.Viewport;
import javax.microedition.khronos.egl.EGLConfig;

public class VRRenderer implements GvrView.StereoRenderer {

    private final Context context;
    private int program;
    private Object3D ground;
    private Object3D treeModel;
    
    private FireSimulationEngine simulation;
    private InputHandler inputHandler;
    private Object3D cursor;
    private Object3D smoke;
    private Object3D toolMenu;
    private long lastTime;
    
    private float[] cameraMatrix = new float[16];
    private float[] headViewMatrix = new float[16];
    
    public VRRenderer(Context context) {
        this.context = context;
    }

    @Override
    public void onSurfaceCreated(EGLConfig eglConfig) {
        GLES20.glClearColor(0.5f, 0.7f, 0.9f, 1.0f); // Sky blue
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        
        program = createProgram();
        
        ground = Object3D.createPlane(program, 50f);
        ground.setPosition(0, -1f, 0);
        
        treeModel = Object3D.createTree(program);
        
        simulation = new FireSimulationEngine();
        simulation.init(2); // Medium Mode
        
        inputHandler = new InputHandler();
        
        // Smoke Quad (small grey-ish)
        float[] smokeVerts = { -0.2f, 0f, 0f, 0.2f, 0f, 0f, 0f, 0.4f, 0f };
        float[] smokeColors = { 0.4f,0.4f,0.4f,0.6f, 0.4f,0.4f,0.4f,0.6f, 0.4f,0.4f,0.4f,0.6f };
        smoke = new Object3D(smokeVerts, smokeColors, program);
        
        // Tool Menu (Blue/Yellow box to the left)
        float[] menuVerts = { -0.5f, -0.5f, 0f, 0.5f, -0.5f, 0f, 0f, 0.5f, 0f };
        float[] menuColors = { 0f,0.4f,0.8f,1f, 0f,0.4f,0.8f,1f, 0f,0.4f,0.8f,1f };
        toolMenu = new Object3D(menuVerts, menuColors, program);
        
        // Create simple 2D cursor (square for pointer)
        float[] cursorVerts = {
            -0.02f, -0.02f, -1f,  0.02f, -0.02f, -1f, -0.02f, 0.02f, -1f,
             0.02f, -0.02f, -1f,  0.02f,  0.02f, -1f, -0.02f, 0.02f, -1f
        };
        float[] cursorColors = new float[24];
        for(int i=0; i<24; i+=4){ cursorColors[i]=1; cursorColors[i+1]=1; cursorColors[i+2]=1; cursorColors[i+3]=1; }
        cursor = new Object3D(cursorVerts, cursorColors, program);
        
        lastTime = System.currentTimeMillis();
    }

    @Override
    public void onSurfaceChanged(int width, int height) {}

    @Override
    public void onNewFrame(HeadTransform headTransform) {
        long now = System.currentTimeMillis();
        float deltaTime = (now - lastTime) / 1000f;
        lastTime = now;

        simulation.update(deltaTime);

        // Build camera view matrix
        Matrix.setLookAtM(cameraMatrix, 0, 0, 1.6f, 0, 0, 1.6f, -1, 0, 1, 0);
        
        // Get head rotation
        float[] headRotation = new float[16];
        headTransform.getHeadView(headRotation, 0);
        
        // Gaze Tool Switching logic
        // If looking far left (-0.7 to -1.0 X vector), toggle tool
        if (headRotation[8] < -0.7f) {
            // Simple timer-based toggle to prevent flickering
            if (System.currentTimeMillis() % 2000 < 50) inputHandler.switchTool();
        }

        // Update Gaze
        inputHandler.updateGaze(headRotation, simulation.getTrees());
        
        // Combine camera and head rotation
        Matrix.multiplyMM(headViewMatrix, 0, headRotation, 0, cameraMatrix, 0);
    }

    @Override
    public void onDrawEye(Eye eye) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);

        float[] viewMatrix = new float[16];
        Matrix.multiplyMM(viewMatrix, 0, eye.getEyeView(), 0, headViewMatrix, 0);
        float[] projectionMatrix = eye.getPerspective(0.1f, 100.0f);

        // Draw ground
        ground.draw(viewMatrix, projectionMatrix);

        // Draw trees based on simulation state
        for (FireSimulationEngine.Tree tree : simulation.getTrees()) {
            treeModel.setPosition(tree.x, -1f, tree.z);
            
            // Set color based on state
            float[] color = {0.1f, 0.6f, 0.1f, 1.0f}; // NORMAL: Green
            if (tree.state == FireSimulationEngine.TreeState.BURNING) {
                color = new float[]{1.0f, 0.3f, 0.0f, 1.0f}; // BURNING: Orange/Red
            } else if (tree.state == FireSimulationEngine.TreeState.BURNT) {
                color = new float[]{0.2f, 0.2f, 0.2f, 1.0f}; // BURNT: Charcoal
            } else if (tree.state == FireSimulationEngine.TreeState.FIREBREAK) {
                color = new float[]{0.8f, 0.6f, 0.2f, 1.0f}; // FIREBREAK: Sandy Brown
            }
            
            treeModel.updateColors(expandColor(color, 12));
            treeModel.draw(viewMatrix, projectionMatrix);

            if (tree.state == FireSimulationEngine.TreeState.BURNING) {
                // Animate smoke
                float smokeOffset = (float)(Math.sin(System.currentTimeMillis() * 0.005) * 0.2);
                smoke.setPosition(tree.x + smokeOffset, 1.5f, tree.z);
                smoke.draw(viewMatrix, projectionMatrix);
            }
        }

        // Draw cursor (always in center of screen)
        // Reset matrix to draw in screen-space (relative to head)
        float[] identity = new float[16];
        Matrix.setIdentityM(identity, 0);
        
        // Use identity for view if we want it "stuck" to head
        cursor.draw(identity, projectionMatrix);

        // Draw tool indicator
        toolMenu.setPosition(-1f, 0f, -2f);
        float[] menuColor = (inputHandler.getCurrentTool() == InputHandler.ToolType.WATER) ? 
            new float[]{0f,0.5f,1f,1f} : new float[]{1f,0.8f,0f,1f};
        toolMenu.updateColors(expandColor(menuColor, 3));
        toolMenu.draw(identity, projectionMatrix);
    }

    public void onTrigger() {
        if (inputHandler != null) inputHandler.onTrigger();
    }

    private float[] expandColor(float[] color, int count) {
        float[] expanded = new float[count * 4];
        for (int i = 0; i < expanded.length; i += 4) {
            System.arraycopy(color, 0, expanded, i, 4);
        }
        return expanded;
    }

    @Override
    public void onFinishFrame(Viewport viewport) {}

    @Override
    public void onRendererShutdown() {}

    private int createProgram() {
        String vertexShader = 
            "uniform mat4 u_MVP;" +
            "attribute vec4 a_Position;" +
            "attribute vec4 a_Color;" +
            "varying vec4 v_Color;" +
            "void main() {" +
            "  v_Color = a_Color;" +
            "  gl_Position = u_MVP * a_Position;" +
            "}";
        
        String fragmentShader = 
            "precision mediump float;" +
            "varying vec4 v_Color;" +
            "void main() {" +
            "  gl_FragColor = v_Color;" +
            "}";

        int vs = loadShader(GLES20.GL_VERTEX_SHADER, vertexShader);
        int fs = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentShader);

        int prog = GLES20.glCreateProgram();
        GLES20.glAttachShader(prog, vs);
        GLES20.glAttachShader(prog, fs);
        GLES20.glLinkProgram(prog);
        return prog;
    }

    private int loadShader(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        return shader;
    }
}
