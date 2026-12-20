package dev.wyseman.ipsablecompat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.*;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs the actual mixin handlers in an invisible real OpenGL context. */
public final class GlCopyTest {
    static final class Target extends RenderTarget {
        Target(int depth, int color) {
            super(true); width=height=viewWidth=viewHeight=8;
            frameBufferId=GL30.glGenFramebuffers(); GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER,frameBufferId);
            colorTextureId=GL11.glGenTextures(); GL11.glBindTexture(GL11.GL_TEXTURE_2D,colorTextureId);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,color,8,8,0,GL11.GL_RGBA,GL11.GL_FLOAT,(ByteBuffer)null);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER,GL30.GL_COLOR_ATTACHMENT0,GL11.GL_TEXTURE_2D,colorTextureId,0);
            depthBufferId=GL11.glGenTextures(); GL11.glBindTexture(GL11.GL_TEXTURE_2D,depthBufferId);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_NEAREST);
            boolean packed=depth==GL30.GL_DEPTH24_STENCIL8 || depth==GL30.GL_DEPTH32F_STENCIL8;
            int type=packed?(depth==GL30.GL_DEPTH32F_STENCIL8?GL30.GL_FLOAT_32_UNSIGNED_INT_24_8_REV:GL30.GL_UNSIGNED_INT_24_8):GL11.GL_FLOAT;
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,depth,8,8,0,packed?GL30.GL_DEPTH_STENCIL:GL11.GL_DEPTH_COMPONENT,type,(ByteBuffer)null);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER,packed?GL30.GL_DEPTH_STENCIL_ATTACHMENT:GL30.GL_DEPTH_ATTACHMENT,GL11.GL_TEXTURE_2D,depthBufferId,0);
            require(GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER)==GL30.GL_FRAMEBUFFER_COMPLETE,"fixture framebuffer");
        }
        void dispose() { GL30.glDeleteFramebuffers(frameBufferId); GL11.glDeleteTextures(colorTextureId); GL11.glDeleteTextures(depthBufferId); }
    }
    static void require(boolean ok,String message) { if (!ok) throw new AssertionError(message); }
    static Method handler(String name) throws Exception {
        Method m=Class.forName("dev.wyseman.ipsablecompat.mixin.IrisFramebufferCopyMixin").getDeclaredMethod(name,RenderTarget.class,RenderTarget.class,CallbackInfo.class);
        m.setAccessible(true); return m;
    }
    public static void main(String[] args) throws Exception {
        require(GLFW.glfwInit(),"GLFW init"); GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR,4); GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR,3);
        long window=GLFW.glfwCreateWindow(32,32,"IP copy regression",0,0); require(window!=0,"hidden window");
        GLFW.glfwMakeContextCurrent(window); GL.createCapabilities();
        Method depth=handler("ipsablecompat$matchDepth"),color=handler("ipsablecompat$blitColor");
        int count=0;
        for (int format : new int[]{GL30.GL_DEPTH_COMPONENT32F,GL30.GL_DEPTH24_STENCIL8,GL30.GL_DEPTH32F_STENCIL8}) {
            Target from=new Target(format,GL30.GL_RGBA16F),to=new Target(GL30.GL_DEPTH24_STENCIL8,GL11.GL_RGBA8);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER,from.frameBufferId);
            GL11.glClearColor(0.125f,0.75f,0.25f,1); GL11.glClearDepth(0.375);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT|GL11.GL_DEPTH_BUFFER_BIT);
            require(GL11.glGetError()==GL11.GL_NO_ERROR,"fixture initialization");
            if (format!=GL30.GL_DEPTH24_STENCIL8) {
                GL43.glCopyImageSubData(from.getDepthTextureId(),GL11.GL_TEXTURE_2D,0,0,0,0,to.getDepthTextureId(),GL11.GL_TEXTURE_2D,0,0,0,0,8,8,1);
                require(GL11.glGetError()==GL11.GL_INVALID_OPERATION,"unpatched depth copy reproduces format mismatch");
            }
            GL43.glCopyImageSubData(from.getColorTextureId(),GL11.GL_TEXTURE_2D,0,0,0,0,to.getColorTextureId(),GL11.GL_TEXTURE_2D,0,0,0,0,8,8,1);
            require(GL11.glGetError()==GL11.GL_INVALID_OPERATION,"unpatched color copy reproduces format mismatch");
            // Deliberately leave hostile bindings/scissor: the handlers must restore them.
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,from.frameBufferId);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,to.frameBufferId);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,from.getColorTextureId());
            int unpack=GL15.glGenBuffers(); GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER,unpack);
            GL11.glEnable(GL11.GL_SCISSOR_TEST); GL11.glScissor(0,0,1,1);
            depth.invoke(null,from,to,new CallbackInfo("test",true));
            require(GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D)==from.getColorTextureId(),"texture binding restored");
            require(GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING)==unpack,"unpack binding restored");
            GL43.glCopyImageSubData(from.getDepthTextureId(),GL11.GL_TEXTURE_2D,0,0,0,0,to.getDepthTextureId(),GL11.GL_TEXTURE_2D,0,0,0,0,8,8,1);
            color.invoke(null,from,to,new CallbackInfo("test",true));
            require(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST),"scissor restored");
            require(GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING)==from.frameBufferId,"read framebuffer restored");
            require(GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)==to.frameBufferId,"draw framebuffer restored");
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,to.frameBufferId);
            try (var stack=MemoryStack.stackPush()) {
                var pixel=stack.mallocFloat(4); GL11.glReadPixels(4,4,1,1,GL11.GL_RGBA,GL11.GL_FLOAT,pixel);
                require(Math.abs(pixel.get(1)-0.75)<0.01,"HDR color copied across formats outside scissor");
                var value=stack.mallocFloat(1); GL11.glReadPixels(4,4,1,1,GL11.GL_DEPTH_COMPONENT,GL11.GL_FLOAT,value);
                require(Math.abs(value.get(0)-0.375)<0.001,"depth preserved: format="+Integer.toHexString(format)+", actual="+value.get(0));
            }
            require(GL11.glGetError()==GL11.GL_NO_ERROR,"no OpenGL errors");
            GL11.glDisable(GL11.GL_SCISSOR_TEST); GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER,0);GL15.glDeleteBuffers(unpack);
            from.dispose();to.dispose();count++;
        }
        GLFW.glfwDestroyWindow(window);GLFW.glfwTerminate();
        System.out.println("GL_COPY PASS: "+count+" depth formats, HDR color conversion, pixels and bindings; Java "+System.getProperty("java.version"));
    }
}
