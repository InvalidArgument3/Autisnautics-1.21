package com.murllo.beacon.client;

import com.murllo.beacon.MurlloSBeacon;
import com.murllo.beacon.compat.VoxyCompat;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL12C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.opengl.GL45C;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * GPU depth-occlusion bridge between Voxy LOD terrain and Murllo's Beacons.
 *
 * <p>Solves both causes of beacon beams rendering through Voxy terrain:
 * <ol>
 *   <li>With Iris shader packs such as Complementary ({@code excludeLodsFromVanillaDepth: true}),
 *       Voxy keeps LOD terrain out of Minecraft's {@code depthtex0} so deferred shading works.</li>
 *   <li>Distant beacons beyond vanilla's far plane use monotonic shell compression
 *       ({@link BeaconDepthProjection}), so vanilla's clamped depth buffer cannot order them
 *       against distant Voxy mountains.</li>
 * </ol>
 *
 * <p>Before emitting beacon passes, {@link #begin} backs up {@code depthtex0}, projects Voxy's
 * full-range opaque depth texture through the exact same {@link BeaconDepthProjection} curve into
 * {@code depthtex0} (preserving vanilla terrain pixels untouched), and snapshots that injected depth.
 * Immediately after beacon passes flush, {@link #end} restores the original {@code depthtex0} on
 * every pixel not overwritten by an opaque beacon beam/rift, leaving Iris/Complementary deferred
 * Voxy lighting, SSAO, clouds, and water 100% untouched.
 */
public final class VoxyDepthOcclusion {
    private static final String FULLSCREEN_VERT = """
        #version 330 core
        out vec2 vUv;
        void main() {
            vec2 pos = vec2((gl_VertexID & 1) << 2, (gl_VertexID & 2) << 1) - 1.0;
            vUv = pos * 0.5 + 0.5;
            gl_Position = vec4(pos, 0.0, 1.0);
        }
        """;

    private static final String INJECT_FRAG = """
        #version 330 core
        uniform sampler2D uVoxyDepth;
        uniform mat4 uInvVoxyProj;
        uniform mat4 uVanillaProj;
        uniform vec4 uShellParams; // x = dProj, y = dMax - dProj, z = shellK, w = maxLodBias

        in vec2 vUv;

        void main() {
            float vd = texture(uVoxyDepth, vUv).r;
            // Voxy stamps 0.0 on vanilla-chunk pixels and leaves 1.0 on open sky.
            if (vd <= 0.00001 || vd >= 0.999999) {
                discard;
            }
            vec4 clip = vec4(vUv * 2.0 - 1.0, vd * 2.0 - 1.0, 1.0);
            vec4 viewH = uInvVoxyProj * clip;
            if (abs(viewH.w) < 1e-7) {
                discard;
            }
            vec3 viewPos = viewH.xyz / viewH.w;
            float dist = length(viewPos);
            float excess = max(0.0, dist - uShellParams.x);
            // Tiny outward bias on coarse distant LOD voxels so a beacon standing on a Voxy
            // pyramid is not self-clipped by its own pyramid's coarse voxel face.
            float lodBias = min(uShellParams.w, excess * 0.004);
            float biasedDist = dist + lodBias;
            float bExcess = max(0.0, biasedDist - uShellParams.x);
            float mappedDist = biasedDist <= uShellParams.x
                ? biasedDist
                : uShellParams.x + uShellParams.y * (bExcess / (bExcess + uShellParams.z));
            vec3 scaledView = viewPos * (mappedDist / max(dist, 1e-4));
            vec4 outClip = uVanillaProj * vec4(scaledView, 1.0);
            if (outClip.w <= 0.0) {
                discard;
            }
            float ndcZ = clamp(outClip.z / outClip.w, -1.0, 0.999999);
            gl_FragDepth = gl_DepthRange.diff * (ndcZ * 0.5 + 0.5) + gl_DepthRange.near;
        }
        """;

    private static final String RESTORE_FRAG = """
        #version 330 core
        uniform sampler2D uBackupDepth;
        uniform sampler2D uInjectedDepth;
        uniform sampler2D uPostDepth;

        in vec2 vUv;

        void main() {
            float dBackup = texture(uBackupDepth, vUv).r;
            float dInjected = texture(uInjectedDepth, vUv).r;
            float dPost = texture(uPostDepth, vUv).r;
            // Keep opaque beacon/rift depth writes; restore original depth on all other pixels.
            gl_FragDepth = (dPost < dInjected) ? dPost : dBackup;
        }
        """;

    private static final VoxyCompat.VoxyDepthState VOXY_STATE = new VoxyCompat.VoxyDepthState();
    private static final Matrix4f INV_VOXY_PROJ = new Matrix4f();
    private static final FloatBuffer MAT_BUF = BufferUtils.createFloatBuffer(16);
    private static final IntBuffer VIEWPORT_SAVE = BufferUtils.createIntBuffer(4);
    private static final ByteBuffer COLORMASK_SAVE = BufferUtils.createByteBuffer(4);

    private static boolean glChecked = false;
    private static boolean glSupported = false;
    private static boolean loggedError = false;

    private static int emptyVao = 0;
    private static int depthSampler = 0;
    private static int injectProgram = 0;
    private static int locInvVoxyProj = -1;
    private static int locVanillaProj = -1;
    private static int locShellParams = -1;
    private static int restoreProgram = 0;

    private static int backupDepthTex = 0;
    private static int injectedDepthTex = 0;
    private static int postDepthTex = 0;
    private static int allocW = 0;
    private static int allocH = 0;
    private static int allocFormat = 0;

    private static boolean activePass = false;
    private static int activeFbo = 0;
    private static int activeTargetDepthTex = 0;
    private static int activeW = 0;
    private static int activeH = 0;

    private VoxyDepthOcclusion() {
    }

    /**
     * Prepares Voxy depth occlusion on the currently bound framebuffer's depth attachment.
     * Returns {@code true} if occlusion is active and {@link #end()} must be called after beacon rendering.
     */
    public static boolean begin(Matrix4f vanillaProjection, double shellStart, double shellMax) {
        activePass = false;
        if (vanillaProjection == null || !VoxyCompat.captureDepthState(VOXY_STATE)) {
            return false;
        }
        if (!ensureGlReady()) {
            return false;
        }
        try {
            if (!GL11C.glIsTexture(VOXY_STATE.depthTextureId)) {
                return false;
            }
            int drawFbo = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING);
            if (drawFbo <= 0) {
                return false;
            }
            int attType = GL45C.glGetNamedFramebufferAttachmentParameteri(
                drawFbo, GL30C.GL_DEPTH_ATTACHMENT, GL30C.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE
            );
            if (attType != GL11C.GL_TEXTURE) {
                return false;
            }
            int targetDepthTex = GL45C.glGetNamedFramebufferAttachmentParameteri(
                drawFbo, GL30C.GL_DEPTH_ATTACHMENT, GL30C.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME
            );
            if (targetDepthTex <= 0 || !GL11C.glIsTexture(targetDepthTex)) {
                return false;
            }
            int texW = GL45C.glGetTextureLevelParameteri(targetDepthTex, 0, GL11C.GL_TEXTURE_WIDTH);
            int texH = GL45C.glGetTextureLevelParameteri(targetDepthTex, 0, GL11C.GL_TEXTURE_HEIGHT);
            int rawFormat = GL45C.glGetTextureLevelParameteri(targetDepthTex, 0, GL11C.GL_TEXTURE_INTERNAL_FORMAT);
            int sizedFormat = normalizeDepthFormat(rawFormat);
            if (texW <= 0 || texH <= 0 || sizedFormat == 0) {
                return false;
            }

            ensureScratchTextures(texW, texH, sizedFormat);

            // 1) Snapshot the original depth buffer before touching it.
            GL43C.glCopyImageSubData(
                targetDepthTex, GL11C.GL_TEXTURE_2D, 0, 0, 0, 0,
                backupDepthTex, GL11C.GL_TEXTURE_2D, 0, 0, 0, 0,
                texW, texH, 1
            );

            // 2) Inject Voxy's compressed opaque depth into targetDepthTex where closer than existing depth.
            INV_VOXY_PROJ.set(VOXY_STATE.voxyProjection).invert();
            runInjectPass(texW, texH, VOXY_STATE.depthTextureId, INV_VOXY_PROJ, vanillaProjection, shellStart, shellMax);

            // 3) Snapshot the post-injection depth buffer so end() can distinguish beacon writes from Voxy pixels.
            GL43C.glCopyImageSubData(
                targetDepthTex, GL11C.GL_TEXTURE_2D, 0, 0, 0, 0,
                injectedDepthTex, GL11C.GL_TEXTURE_2D, 0, 0, 0, 0,
                texW, texH, 1
            );

            activeFbo = drawFbo;
            activeTargetDepthTex = targetDepthTex;
            activeW = texW;
            activeH = texH;
            activePass = true;
            return true;
        } catch (Throwable t) {
            logOnce("Voxy depth occlusion begin failed; falling back without Voxy depth mask", t);
            activePass = false;
            return false;
        }
    }

    /**
     * Restores original pre-beacon depth on all pixels that were not overwritten by opaque beacon geometry.
     */
    public static void end() {
        if (!activePass) {
            return;
        }
        activePass = false;
        try {
            int drawFbo = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING);
            if (drawFbo != activeFbo || activeTargetDepthTex <= 0 || !GL11C.glIsTexture(activeTargetDepthTex)) {
                return;
            }
            GL43C.glCopyImageSubData(
                activeTargetDepthTex, GL11C.GL_TEXTURE_2D, 0, 0, 0, 0,
                postDepthTex, GL11C.GL_TEXTURE_2D, 0, 0, 0, 0,
                activeW, activeH, 1
            );
            runRestorePass(activeW, activeH);
        } catch (Throwable t) {
            logOnce("Voxy depth occlusion end failed", t);
        }
    }

    private static void runInjectPass(
        int width, int height, int voxyDepthTex,
        Matrix4f invVoxyProj, Matrix4f vanillaProj,
        double shellStart, double shellMax
    ) {
        int prevProgram = GL11C.glGetInteger(GL20C.GL_CURRENT_PROGRAM);
        int prevVao = GL11C.glGetInteger(GL30C.GL_VERTEX_ARRAY_BINDING);
        int prevActiveTex = GL11C.glGetInteger(GL13C.GL_ACTIVE_TEXTURE);
        GL13C.glActiveTexture(GL13C.GL_TEXTURE0);
        int prevTex0 = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D);
        int prevSampler0 = GL11C.glGetInteger(GL33C.GL_SAMPLER_BINDING);

        boolean prevDepthTest = GL11C.glIsEnabled(GL11C.GL_DEPTH_TEST);
        boolean prevDepthMask = GL11C.glGetBoolean(GL11C.GL_DEPTH_WRITEMASK);
        int prevDepthFunc = GL11C.glGetInteger(GL11C.GL_DEPTH_FUNC);
        boolean prevCull = GL11C.glIsEnabled(GL11C.GL_CULL_FACE);
        boolean prevBlend = GL11C.glIsEnabled(GL11C.GL_BLEND);
        boolean prevScissor = GL11C.glIsEnabled(GL11C.GL_SCISSOR_TEST);
        boolean prevStencil = GL11C.glIsEnabled(GL11C.GL_STENCIL_TEST);
        GL11C.glGetBooleanv(GL11C.GL_COLOR_WRITEMASK, COLORMASK_SAVE);
        GL11C.glGetIntegerv(GL11C.GL_VIEWPORT, VIEWPORT_SAVE);

        try {
            GL11C.glViewport(0, 0, width, height);
            GL11C.glColorMask(false, false, false, false);
            GL11C.glEnable(GL11C.GL_DEPTH_TEST);
            GL11C.glDepthMask(true);
            GL11C.glDepthFunc(GL11C.GL_LESS);
            GL11C.glDisable(GL11C.GL_CULL_FACE);
            GL11C.glDisable(GL11C.GL_BLEND);
            GL11C.glDisable(GL11C.GL_SCISSOR_TEST);
            GL11C.glDisable(GL11C.GL_STENCIL_TEST);

            GL20C.glUseProgram(injectProgram);
            GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, voxyDepthTex);
            GL33C.glBindSampler(0, depthSampler);

            MAT_BUF.clear();
            invVoxyProj.get(MAT_BUF);
            GL20C.glUniformMatrix4fv(locInvVoxyProj, false, MAT_BUF);

            MAT_BUF.clear();
            vanillaProj.get(MAT_BUF);
            GL20C.glUniformMatrix4fv(locVanillaProj, false, MAT_BUF);

            GL20C.glUniform4f(
                locShellParams,
                (float) shellStart,
                (float) Math.max(1.0, shellMax - shellStart),
                (float) BeaconDepthProjection.SHELL_K,
                6.0f
            );

            GL30C.glBindVertexArray(emptyVao);
            GL11C.glDrawArrays(GL11C.GL_TRIANGLES, 0, 3);
        } finally {
            GL30C.glBindVertexArray(prevVao);
            GL20C.glUseProgram(prevProgram);
            GL13C.glActiveTexture(GL13C.GL_TEXTURE0);
            GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, prevTex0);
            GL33C.glBindSampler(0, prevSampler0);
            GL13C.glActiveTexture(prevActiveTex);

            GL11C.glColorMask(
                COLORMASK_SAVE.get(0) != 0,
                COLORMASK_SAVE.get(1) != 0,
                COLORMASK_SAVE.get(2) != 0,
                COLORMASK_SAVE.get(3) != 0
            );
            GL11C.glDepthMask(prevDepthMask);
            GL11C.glDepthFunc(prevDepthFunc);
            if (!prevDepthTest) GL11C.glDisable(GL11C.GL_DEPTH_TEST);
            if (prevCull) GL11C.glEnable(GL11C.GL_CULL_FACE);
            if (prevBlend) GL11C.glEnable(GL11C.GL_BLEND);
            if (prevScissor) GL11C.glEnable(GL11C.GL_SCISSOR_TEST);
            if (prevStencil) GL11C.glEnable(GL11C.GL_STENCIL_TEST);
            GL11C.glViewport(
                VIEWPORT_SAVE.get(0), VIEWPORT_SAVE.get(1),
                VIEWPORT_SAVE.get(2), VIEWPORT_SAVE.get(3)
            );
        }
    }

    private static void runRestorePass(int width, int height) {
        int prevProgram = GL11C.glGetInteger(GL20C.GL_CURRENT_PROGRAM);
        int prevVao = GL11C.glGetInteger(GL30C.GL_VERTEX_ARRAY_BINDING);
        int prevActiveTex = GL11C.glGetInteger(GL13C.GL_ACTIVE_TEXTURE);

        GL13C.glActiveTexture(GL13C.GL_TEXTURE0);
        int prevTex0 = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D);
        int prevSampler0 = GL11C.glGetInteger(GL33C.GL_SAMPLER_BINDING);
        GL13C.glActiveTexture(GL13C.GL_TEXTURE1);
        int prevTex1 = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D);
        int prevSampler1 = GL11C.glGetInteger(GL33C.GL_SAMPLER_BINDING);
        GL13C.glActiveTexture(GL13C.GL_TEXTURE2);
        int prevTex2 = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D);
        int prevSampler2 = GL11C.glGetInteger(GL33C.GL_SAMPLER_BINDING);

        boolean prevDepthTest = GL11C.glIsEnabled(GL11C.GL_DEPTH_TEST);
        boolean prevDepthMask = GL11C.glGetBoolean(GL11C.GL_DEPTH_WRITEMASK);
        int prevDepthFunc = GL11C.glGetInteger(GL11C.GL_DEPTH_FUNC);
        boolean prevCull = GL11C.glIsEnabled(GL11C.GL_CULL_FACE);
        boolean prevBlend = GL11C.glIsEnabled(GL11C.GL_BLEND);
        boolean prevScissor = GL11C.glIsEnabled(GL11C.GL_SCISSOR_TEST);
        boolean prevStencil = GL11C.glIsEnabled(GL11C.GL_STENCIL_TEST);
        GL11C.glGetBooleanv(GL11C.GL_COLOR_WRITEMASK, COLORMASK_SAVE);
        GL11C.glGetIntegerv(GL11C.GL_VIEWPORT, VIEWPORT_SAVE);

        try {
            GL11C.glViewport(0, 0, width, height);
            GL11C.glColorMask(false, false, false, false);
            GL11C.glEnable(GL11C.GL_DEPTH_TEST);
            GL11C.glDepthMask(true);
            GL11C.glDepthFunc(GL11C.GL_ALWAYS);
            GL11C.glDisable(GL11C.GL_CULL_FACE);
            GL11C.glDisable(GL11C.GL_BLEND);
            GL11C.glDisable(GL11C.GL_SCISSOR_TEST);
            GL11C.glDisable(GL11C.GL_STENCIL_TEST);

            GL20C.glUseProgram(restoreProgram);
            GL13C.glActiveTexture(GL13C.GL_TEXTURE0);
            GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, backupDepthTex);
            GL33C.glBindSampler(0, depthSampler);
            GL13C.glActiveTexture(GL13C.GL_TEXTURE1);
            GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, injectedDepthTex);
            GL33C.glBindSampler(1, depthSampler);
            GL13C.glActiveTexture(GL13C.GL_TEXTURE2);
            GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, postDepthTex);
            GL33C.glBindSampler(2, depthSampler);

            GL30C.glBindVertexArray(emptyVao);
            GL11C.glDrawArrays(GL11C.GL_TRIANGLES, 0, 3);
        } finally {
            GL30C.glBindVertexArray(prevVao);
            GL20C.glUseProgram(prevProgram);
            GL13C.glActiveTexture(GL13C.GL_TEXTURE0);
            GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, prevTex0);
            GL33C.glBindSampler(0, prevSampler0);
            GL13C.glActiveTexture(GL13C.GL_TEXTURE1);
            GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, prevTex1);
            GL33C.glBindSampler(1, prevSampler1);
            GL13C.glActiveTexture(GL13C.GL_TEXTURE2);
            GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, prevTex2);
            GL33C.glBindSampler(2, prevSampler2);
            GL13C.glActiveTexture(prevActiveTex);

            GL11C.glColorMask(
                COLORMASK_SAVE.get(0) != 0,
                COLORMASK_SAVE.get(1) != 0,
                COLORMASK_SAVE.get(2) != 0,
                COLORMASK_SAVE.get(3) != 0
            );
            GL11C.glDepthMask(prevDepthMask);
            GL11C.glDepthFunc(prevDepthFunc);
            if (!prevDepthTest) GL11C.glDisable(GL11C.GL_DEPTH_TEST);
            if (prevCull) GL11C.glEnable(GL11C.GL_CULL_FACE);
            if (prevBlend) GL11C.glEnable(GL11C.GL_BLEND);
            if (prevScissor) GL11C.glEnable(GL11C.GL_SCISSOR_TEST);
            if (prevStencil) GL11C.glEnable(GL11C.GL_STENCIL_TEST);
            GL11C.glViewport(
                VIEWPORT_SAVE.get(0), VIEWPORT_SAVE.get(1),
                VIEWPORT_SAVE.get(2), VIEWPORT_SAVE.get(3)
            );
        }
    }

    private static boolean ensureGlReady() {
        if (glChecked) {
            return glSupported;
        }
        glChecked = true;
        try {
            var caps = GL.getCapabilities();
            if (!caps.OpenGL45) {
                return false;
            }
            emptyVao = GL45C.glCreateVertexArrays();
            depthSampler = GL45C.glCreateSamplers();
            GL33C.glSamplerParameteri(depthSampler, GL11C.GL_TEXTURE_MIN_FILTER, GL11C.GL_NEAREST);
            GL33C.glSamplerParameteri(depthSampler, GL11C.GL_TEXTURE_MAG_FILTER, GL11C.GL_NEAREST);
            GL33C.glSamplerParameteri(depthSampler, GL11C.GL_TEXTURE_WRAP_S, GL12C.GL_CLAMP_TO_EDGE);
            GL33C.glSamplerParameteri(depthSampler, GL11C.GL_TEXTURE_WRAP_T, GL12C.GL_CLAMP_TO_EDGE);
            GL33C.glSamplerParameteri(depthSampler, GL14C.GL_TEXTURE_COMPARE_MODE, GL11C.GL_NONE);

            injectProgram = linkProgram(FULLSCREEN_VERT, INJECT_FRAG);
            restoreProgram = linkProgram(FULLSCREEN_VERT, RESTORE_FRAG);
            if (injectProgram == 0 || restoreProgram == 0) {
                return false;
            }

            int prevProgram = GL11C.glGetInteger(GL20C.GL_CURRENT_PROGRAM);
            try {
                GL20C.glUseProgram(injectProgram);
                GL20C.glUniform1i(GL20C.glGetUniformLocation(injectProgram, "uVoxyDepth"), 0);
                locInvVoxyProj = GL20C.glGetUniformLocation(injectProgram, "uInvVoxyProj");
                locVanillaProj = GL20C.glGetUniformLocation(injectProgram, "uVanillaProj");
                locShellParams = GL20C.glGetUniformLocation(injectProgram, "uShellParams");

                GL20C.glUseProgram(restoreProgram);
                GL20C.glUniform1i(GL20C.glGetUniformLocation(restoreProgram, "uBackupDepth"), 0);
                GL20C.glUniform1i(GL20C.glGetUniformLocation(restoreProgram, "uInjectedDepth"), 1);
                GL20C.glUniform1i(GL20C.glGetUniformLocation(restoreProgram, "uPostDepth"), 2);
            } finally {
                GL20C.glUseProgram(prevProgram);
            }

            glSupported = true;
            return true;
        } catch (Throwable t) {
            logOnce("Failed to initialize Voxy depth occlusion GL resources", t);
            return false;
        }
    }

    private static void ensureScratchTextures(int w, int h, int format) {
        if (allocW == w && allocH == h && allocFormat == format
            && backupDepthTex > 0 && injectedDepthTex > 0 && postDepthTex > 0) {
            return;
        }
        if (backupDepthTex > 0) GL11C.glDeleteTextures(backupDepthTex);
        if (injectedDepthTex > 0) GL11C.glDeleteTextures(injectedDepthTex);
        if (postDepthTex > 0) GL11C.glDeleteTextures(postDepthTex);

        backupDepthTex = createDepthTexture(w, h, format);
        injectedDepthTex = createDepthTexture(w, h, format);
        postDepthTex = createDepthTexture(w, h, format);
        allocW = w;
        allocH = h;
        allocFormat = format;
    }

    private static int createDepthTexture(int w, int h, int format) {
        int tex = GL45C.glCreateTextures(GL11C.GL_TEXTURE_2D);
        GL45C.glTextureStorage2D(tex, 1, format, w, h);
        GL45C.glTextureParameteri(tex, GL11C.GL_TEXTURE_MIN_FILTER, GL11C.GL_NEAREST);
        GL45C.glTextureParameteri(tex, GL11C.GL_TEXTURE_MAG_FILTER, GL11C.GL_NEAREST);
        GL45C.glTextureParameteri(tex, GL11C.GL_TEXTURE_WRAP_S, GL12C.GL_CLAMP_TO_EDGE);
        GL45C.glTextureParameteri(tex, GL11C.GL_TEXTURE_WRAP_T, GL12C.GL_CLAMP_TO_EDGE);
        GL45C.glTextureParameteri(tex, GL43C.GL_DEPTH_STENCIL_TEXTURE_MODE, GL11C.GL_DEPTH_COMPONENT);
        return tex;
    }

    private static int normalizeDepthFormat(int raw) {
        return switch (raw) {
            case GL11C.GL_DEPTH_COMPONENT -> GL14C.GL_DEPTH_COMPONENT24;
            case GL30C.GL_DEPTH_STENCIL -> GL30C.GL_DEPTH24_STENCIL8;
            default -> raw;
        };
    }

    private static int linkProgram(String vertSrc, String fragSrc) {
        int vs = compileShader(GL20C.GL_VERTEX_SHADER, vertSrc);
        if (vs == 0) return 0;
        int fs = compileShader(GL20C.GL_FRAGMENT_SHADER, fragSrc);
        if (fs == 0) {
            GL20C.glDeleteShader(vs);
            return 0;
        }
        int prog = GL20C.glCreateProgram();
        GL20C.glAttachShader(prog, vs);
        GL20C.glAttachShader(prog, fs);
        GL20C.glLinkProgram(prog);
        GL20C.glDeleteShader(vs);
        GL20C.glDeleteShader(fs);
        if (GL20C.glGetProgrami(prog, GL20C.GL_LINK_STATUS) == GL11C.GL_FALSE) {
            String log = GL20C.glGetProgramInfoLog(prog);
            GL20C.glDeleteProgram(prog);
            logOnce("Voxy depth occlusion shader link failed: " + log, null);
            return 0;
        }
        return prog;
    }

    private static int compileShader(int type, String src) {
        int shader = GL20C.glCreateShader(type);
        GL20C.glShaderSource(shader, src);
        GL20C.glCompileShader(shader);
        if (GL20C.glGetShaderi(shader, GL20C.GL_COMPILE_STATUS) == GL11C.GL_FALSE) {
            String log = GL20C.glGetShaderInfoLog(shader);
            GL20C.glDeleteShader(shader);
            logOnce("Voxy depth occlusion shader compile failed: " + log, null);
            return 0;
        }
        return shader;
    }

    private static void logOnce(String msg, Throwable t) {
        if (loggedError) return;
        loggedError = true;
        if (t != null) {
            MurlloSBeacon.LOGGER.warn("[murllos-beacon] {}", msg, t);
        } else {
            MurlloSBeacon.LOGGER.warn("[murllos-beacon] {}", msg);
        }
    }
}
