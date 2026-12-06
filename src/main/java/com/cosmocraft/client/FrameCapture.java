package com.cosmocraft.client;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import com.cosmocraft.Cosmocraft;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * Development only (Lancamento 1 showcase, docs/LANCAMENTO_1_SPEC.md section 13): records the real frames of the game
 * into an H.264 video by piping the main framebuffer to an external FFmpeg. Inert unless the system property
 * cosmocraft.capture.dir is set (the clientAutotest run sets it from CAPTURE_DIR); FFmpeg is never needed by the mod.
 * Frames are stamped with the wall clock when FFmpeg reads them and the output is constant 60 fps: when the game is
 * slower, FFmpeg repeats the last real frame (no interpolation); the real frame count is logged.
 */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class FrameCapture {
    public static final String DIR = System.getProperty("cosmocraft.capture.dir", "");
    private static final String FFMPEG = System.getProperty("cosmocraft.capture.ffmpeg", "ffmpeg");
    /** The game audio (OpenAL Soft wave writer, set up by build.gradle when CAPTURE_AUDIO=1); clips keep byte offsets into it. */
    public static final String AUDIO = System.getProperty("cosmocraft.capture.audio", "");
    private static final int QUEUE = 24;
    private static long audioStart;

    private static Process process;
    private static Thread writer;
    private static BlockingQueue<ByteBuffer> queue;
    private static final List<ByteBuffer> pool = new ArrayList<>();
    private static int width, height;
    private static String current;
    private static long startNanos;
    private static final AtomicInteger written = new AtomicInteger(), dropped = new AtomicInteger();
    private static int captured;

    private FrameCapture() {}

    public static boolean enabled() {
        return !DIR.isEmpty();
    }

    public static boolean recording() {
        return current != null;
    }

    /** Starts a clip at DIR/relativePath (e.g. raw/pegasus/pegasus_t01_1p.mp4); false when disabled or busy. */
    public static boolean start(String relativePath) {
        if (!enabled() || current != null) {
            return false;
        }
        RenderTarget t = Minecraft.getInstance().getMainRenderTarget();
        width = t.width;
        height = t.height;
        File out = new File(DIR, relativePath);
        out.getParentFile().mkdirs();
        List<String> cmd = List.of(FFMPEG, "-loglevel", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", width + "x" + height,
                "-use_wallclock_as_timestamps", "1", "-i", "-", "-vf", filter(width, height), "-fps_mode", "cfr", "-r", "60", "-c:v", "libx264", "-preset",
                "veryfast", "-crf", "18", "-pix_fmt", "yuv420p", "-movflags", "+faststart", out.getAbsolutePath());
        try {
            process = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(new File(DIR, "ffmpeg.log")).start();
        } catch (IOException e) {
            Cosmocraft.LOGGER.error("[Capture] could not start FFmpeg ({})", FFMPEG, e);
            return false;
        }
        queue = new ArrayBlockingQueue<>(QUEUE);
        pool.clear();
        written.set(0);
        dropped.set(0);
        captured = 0;
        OutputStream os = process.getOutputStream();
        BlockingQueue<ByteBuffer> q = queue;
        writer = new Thread(() -> {
            byte[] chunk = new byte[width * height * 4];
            try {
                while (true) {
                    ByteBuffer b = q.poll(200, TimeUnit.MILLISECONDS);
                    if (b == null) {
                        if (current == null) {
                            break;
                        }
                        continue;
                    }
                    if (b.capacity() == 0) {
                        break; // end marker
                    }
                    b.rewind();
                    b.get(chunk, 0, Math.min(chunk.length, b.remaining()));
                    os.write(chunk);
                    written.incrementAndGet();
                    synchronized (pool) {
                        pool.add(b);
                    }
                }
                os.close();
            } catch (Exception e) {
                Cosmocraft.LOGGER.error("[Capture] writer stopped", e);
            }
        }, "Cosmocraft frame capture");
        writer.setDaemon(true);
        // a dead FFmpeg must not block the game: frames are only offered, never waited for
        writer.start();
        current = relativePath;
        startNanos = System.nanoTime();
        audioStart = audioBytes();
        Cosmocraft.LOGGER.info("[Capture] START {} {}x{}", relativePath, width, height);
        return true;
    }

    /**
     * Flipped upright; a window a little smaller than 1920x1080 (the title bar takes some rows) is centred on black to
     * exactly 1920x1080 without scaling; other sizes are cropped to even dimensions (needed by yuv420p).
     */
    private static String filter(int w, int h) {
        if (w <= 1920 && h <= 1080 && w >= 1800 && h >= 1000) {
            return "vflip,pad=1920:1080:(ow-iw)/2:(oh-ih)/2:black";
        }
        return "vflip,crop=trunc(iw/2)*2:trunc(ih/2)*2";
    }

    /** Stops the clip and waits for FFmpeg; returns the measured real frame rate (frames read from the game per second). */
    public static double stop() {
        if (current == null) {
            return 0;
        }
        double seconds = (System.nanoTime() - startNanos) / 1.0e9;
        long audioEnd = audioBytes();
        String name = current;
        current = null;
        try {
            if (!queue.offer(ByteBuffer.allocate(0), 5, TimeUnit.SECONDS)) {
                Cosmocraft.LOGGER.error("[Capture] writer not answering, killing FFmpeg");
                process.destroyForcibly();
            }
            writer.join(30000);
            if (!process.waitFor(60, TimeUnit.SECONDS)) {
                process.destroyForcibly();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        synchronized (pool) {
            pool.forEach(MemoryUtil::memFree);
            pool.clear();
        }
        double fps = captured / Math.max(0.001, seconds);
        Cosmocraft.LOGGER.info("[Capture] STOP {} seconds={} frames={} written={} dropped={} realFps={} exit={}", name, String.format("%.2f", seconds), captured,
                written.get(), dropped.get(), String.format("%.1f", fps), process.isAlive() ? -1 : process.exitValue());
        log(String.join(",", name, String.format(java.util.Locale.ROOT, "%.3f", seconds), String.valueOf(captured), String.valueOf(written.get()),
                String.valueOf(dropped.get()), String.format(java.util.Locale.ROOT, "%.2f", fps), String.valueOf(process.isAlive() ? -1 : process.exitValue()), AUDIO,
                String.valueOf(audioStart), String.valueOf(audioEnd)));
        return fps;
    }

    /** Seconds since the current clip started (0 when not recording): event times inside the video. */
    public static double elapsed() {
        return current == null ? 0 : (System.nanoTime() - startNanos) / 1.0e9;
    }

    private static long audioBytes() {
        return AUDIO.isEmpty() ? -1 : new File(AUDIO).length();
    }

    /** One line per clip in DIR/capture_log.csv (clip, seconds, frames, written, dropped, real fps, exit, audio file, audio byte range). */
    private static void log(String line) {
        try {
            java.nio.file.Path file = new File(DIR, "capture_log.csv").toPath();
            if (!java.nio.file.Files.exists(file)) {
                java.nio.file.Files.writeString(file, "clip,seconds,frames,written,dropped,real_fps,exit,audio,audio_start,audio_end\n");
            }
            java.nio.file.Files.writeString(file, line + "\n", java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException e) {
            Cosmocraft.LOGGER.error("[Capture] could not write the capture log", e);
        }
    }

    @SubscribeEvent
    static void onFrame(RenderFrameEvent.Post event) {
        if (current == null) {
            return;
        }
        RenderTarget t = Minecraft.getInstance().getMainRenderTarget();
        if (t.width != width || t.height != height) {
            return; // the window was resized: keep the clip consistent
        }
        ByteBuffer b;
        synchronized (pool) {
            b = pool.isEmpty() ? null : pool.remove(pool.size() - 1);
        }
        if (b == null) {
            b = MemoryUtil.memAlloc(width * height * 4);
        }
        b.clear();
        RenderSystem.bindTexture(t.getColorTextureId());
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
        // the colour target keeps alpha from the world; the video is opaque
        for (int i = 3; i < width * height * 4; i += 4) {
            b.put(i, (byte) 255);
        }
        captured++;
        if (!queue.offer(b)) {
            dropped.incrementAndGet();
            synchronized (pool) {
                pool.add(b);
            }
        }
    }
}
