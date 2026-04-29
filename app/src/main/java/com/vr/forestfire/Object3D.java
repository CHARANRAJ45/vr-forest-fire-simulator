package com.vr.forestfire;

import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

public class Object3D {
    private FloatBuffer vertexBuffer;
    private FloatBuffer colorBuffer;
    private int program;

    private float[] modelMatrix = new float[16];

    public Object3D(float[] vertices, float[] colors, int program) {
        this.program = program;
        
        ByteBuffer bb = ByteBuffer.allocateDirect(vertices.length * 4);
        bb.order(ByteOrder.nativeOrder());
        vertexBuffer = bb.asFloatBuffer();
        vertexBuffer.put(vertices);
        vertexBuffer.position(0);

        ByteBuffer cb = ByteBuffer.allocateDirect(colors.length * 4);
        cb.order(ByteOrder.nativeOrder());
        colorBuffer = cb.asFloatBuffer();
        colorBuffer.put(colors);
        colorBuffer.position(0);
        
        android.opengl.Matrix.setIdentityM(modelMatrix, 0);
    }

    public void draw(float[] viewMatrix, float[] projectionMatrix) {
        GLES20.glUseProgram(program);

        int posHandle = GLES20.glGetAttribLocation(program, "a_Position");
        GLES20.glEnableVertexAttribArray(posHandle);
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 0, vertexBuffer);

        int colorHandle = GLES20.glGetAttribLocation(program, "a_Color");
        GLES20.glEnableVertexAttribArray(colorHandle);
        GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, 0, colorBuffer);

        int mvpHandle = GLES20.glGetUniformLocation(program, "u_MVP");
        float[] mvpMatrix = new float[16];
        float[] mvMatrix = new float[16];
        
        android.opengl.Matrix.multiplyMM(mvMatrix, 0, viewMatrix, 0, modelMatrix, 0);
        android.opengl.Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, mvMatrix, 0);

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0);

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexBuffer.capacity() / 3);

        GLES20.glDisableVertexAttribArray(posHandle);
        GLES20.glDisableVertexAttribArray(colorHandle);
    }

    public void setPosition(float x, float y, float z) {
        android.opengl.Matrix.setIdentityM(modelMatrix, 0);
        android.opengl.Matrix.translateM(modelMatrix, 0, x, y, z);
    }

    public void setScale(float s) {
        android.opengl.Matrix.scaleM(modelMatrix, 0, s, s, s);
    }

    public void updateColors(float[] colors) {
        colorBuffer.clear();
        colorBuffer.put(colors);
        colorBuffer.position(0);
    }

    public static Object3D createTree(int program) {
        // Low-poly cone-shaped tree
        float[] vertices = {
            // Base triangle
            -0.5f, 0f, -0.5f,  0.5f, 0f, -0.5f,  0f, 1.5f, 0f,
            -0.5f, 0f,  0.5f, -0.5f, 0f, -0.5f,  0f, 1.5f, 0f,
             0.5f, 0f,  0.5f, -0.5f, 0f,  0.5f,  0f, 1.5f, 0f,
             0.5f, 0f, -0.5f,  0.5f, 0f,  0.5f,  0f, 1.5f, 0f
        };
        float[] colors = new float[vertices.length / 3 * 4];
        for(int i=0; i<colors.length; i+=4) {
            colors[i] = 0.1f; colors[i+1] = 0.6f; colors[i+2] = 0.1f; colors[i+3] = 1.0f;
        }
        return new Object3D(vertices, colors, program);
    }

    public static Object3D createPlane(int program, float size) {
        float[] vertices = {
            -size, 0f, -size,  size, 0f, -size,  -size, 0f, size,
             size, 0f, -size,  size, 0f,  size,  -size, 0f, size
        };
        float[] colors = new float[vertices.length / 3 * 4];
        for(int i=0; i<colors.length; i+=4) {
            colors[i] = 0.2f; colors[i+1] = 0.4f; colors[i+2] = 0.2f; colors[i+3] = 1.0f;
        }
        return new Object3D(vertices, colors, program);
    }
}
